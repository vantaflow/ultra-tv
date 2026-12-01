package com.ultratv.tv.nativeapp.data.versions

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.db.CategoryEntity
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import com.ultratv.tv.nativeapp.data.profile.InMemoryProfileStateStore
import com.ultratv.tv.nativeapp.data.profile.ProfileEntity
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.repo.VersionQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Versions d'un titre sur une vraie base Room : étiquettes, présélection (choix retenu, progression, représentant), choix persistant. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TitleVersionsTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UltraDb::class.java).allowMainThreadQueries().build()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val profiles = ProfileRepository(db.profileDao(), InMemoryProfileStateStore(), scope)
    private val choices = VersionChoiceStore(ctx.getSharedPreferences("vc-test", Context.MODE_PRIVATE)) { profiles.currentIdNow }
    private val versions = TitleVersions(db.movieDao(), db.seriesDao(), db.categoryDao(), db.watchHistoryDao(), profiles, choices)

    @After fun close() { scope.cancel(); db.close(); ctx.getSharedPreferences("vc-test", Context.MODE_PRIVATE).edit().clear().commit() }

    private fun mv(id: Long, name: String, cat: String, poster: String? = "p", lang: String = "fr") =
        MovieEntity(id = id, providerId = 1, remoteId = "r$id", name = name, poster = poster, categoryId = cat, streamUrl = "u", container = null, year = 2021, rating = null, plot = null, duration = "01:58:00", lang = lang)

    private fun seed() = runBlocking {
        db.profileDao().insert(ProfileEntity(name = "Principal", color = 1, initial = "P"))
        db.categoryDao().upsertAll(listOf(
            CategoryEntity(providerId = 1, kind = "MOVIE", remoteId = "uhd", name = "Français 5.1 · 4K Apple TV+"),
            CategoryEntity(providerId = 1, kind = "MOVIE", remoteId = "vf", name = "Films VF"),
        ))
        db.movieDao().upsertAll(listOf(mv(1, "Nocturne HD", "vf"), mv(2, "Nocturne", "uhd"), mv(3, "AMZ: Nocturne", "vf", lang = "")))
    }

    @Test fun etiquettes_qualiteLangueCategorie_rienDInvente() = runBlocking {
        seed()
        val set = versions.forMovie(db.movieDao().byId(1)!!)!!
        assertEquals(3, set.options.size)
        val byId = set.options.associateBy { it.entityId }
        assertEquals(VersionQuality.HD, byId.getValue(1).quality)
        assertEquals(VersionQuality.UHD4K, byId.getValue(2).quality)         // lue dans le nom de la catégorie
        assertEquals("5.1", byId.getValue(2).audio)
        assertEquals("Français 5.1 · 4K Apple TV+", byId.getValue(2).categoryName)
        assertEquals(VersionQuality.UNKNOWN, byId.getValue(3).quality)         // jamais inventée
        assertEquals("", byId.getValue(3).lang)
        assertEquals(118, byId.getValue(1).runtimeMin)
    }

    @Test fun ouvertureDepuisNImporteQuelleCopie_memeGroupe() = runBlocking {
        seed()
        val a = versions.forMovie(db.movieDao().byId(1)!!)!!
        val b = versions.forMovie(db.movieDao().byId(3)!!)!!
        assertEquals(a.groupKey, b.groupKey)
        assertEquals(a.options.map { it.entityId }.toSet(), b.options.map { it.entityId }.toSet())
        assertEquals(a.selected.entityId, b.selected.entityId)
    }

    @Test fun preselection_representant_puisProgression_puisChoixRetenu() = runBlocking {
        seed()
        val opened = db.movieDao().byId(1)!!
        // 1) rien : le représentant (affiche, puis meilleure qualité : la 4K lue dans le nom de la catégorie « 4K »).
        val first = versions.forMovie(opened)!!
        assertEquals("r2", first.selected.remoteId)
        // 2) progression sur la copie 3 : elle est présélectionnée.
        db.watchHistoryDao().upsert(WatchHistoryEntity(1, "MOVIE", "r3", "Nocturne", null, "u", positionMs = 40 * 60_000L, durationMs = 118 * 60_000L, watchedAt = 5, profileId = profiles.currentIdNow))
        val second = versions.forMovie(opened)!!
        assertEquals("r3", second.selected.remoteId)
        assertEquals(33, second.selected.seenPercent)
        // 3) choix retenu : prioritaire sur la progression, et valable depuis n'importe quelle copie.
        versions.choose("MOVIE", 1, second.groupKey, "r2")
        assertEquals("r2", versions.forMovie(opened)!!.selected.remoteId)
        assertEquals("r2", versions.forMovie(db.movieDao().byId(3)!!)!!.selected.remoteId)
    }

    @Test fun choixParProfil() = runBlocking {
        seed()
        val key = versions.forMovie(db.movieDao().byId(1)!!)!!.groupKey
        versions.choose("MOVIE", 1, key, "r2")
        assertEquals("r2", choices.get("MOVIE", 1, key))
        val other = VersionChoiceStore(ctx.getSharedPreferences("vc-test", Context.MODE_PRIVATE)) { 99L }
        assertNull(other.get("MOVIE", 1, key))
    }

    @Test fun categorieNonAutorisee_exclue_sauCopieOuverte() = runBlocking {
        seed()
        val opened = db.movieDao().byId(1)!!
        val set = versions.forMovie(opened) { cat -> cat != "uhd" }!!
        assertEquals(setOf(1L, 3L), set.options.map { it.entityId }.toSet())
        // La copie ouverte reste même si sa catégorie est refusée (c'est sa propre fiche qui la contrôle).
        val set2 = versions.forMovie(db.movieDao().byId(2)!!) { cat -> cat != "uhd" }!!
        assertTrue(set2.options.any { it.entityId == 2L })
    }

    @Test fun uneSeuleCopie_estUnSetSimple() = runBlocking {
        db.profileDao().insert(ProfileEntity(name = "Principal", color = 1, initial = "P"))
        db.movieDao().upsertAll(listOf(mv(1, "Solo", "vf")))
        val set = versions.forMovie(db.movieDao().byId(1)!!)!!
        assertTrue(set.isSingle)
        assertNotNull(set.selected)
    }

    @Test fun serie_progressionDeLaCopie() = runBlocking {
        db.profileDao().insert(ProfileEntity(name = "Principal", color = 1, initial = "P"))
        db.categoryDao().upsertAll(listOf(CategoryEntity(providerId = 1, kind = "SERIES", remoteId = "s1", name = "Séries"), CategoryEntity(providerId = 1, kind = "SERIES", remoteId = "s2", name = "Séries 4K")))
        db.seriesDao().upsertAll(listOf(
            SeriesEntity(id = 1, providerId = 1, remoteId = "s1", name = "AMZ: Serie X", poster = "p", categoryId = "s1", year = 2020, rating = null, plot = null),
            SeriesEntity(id = 2, providerId = 1, remoteId = "s2", name = "Serie X", poster = "p", categoryId = "s2", year = 2020, rating = null, plot = null),
        ))
        db.watchHistoryDao().upsert(WatchHistoryEntity(1, "EPISODE", "e9", "Serie X · S01E01", null, "u", positionMs = 1_000, durationMs = 60_000, watchedAt = 7, parentRemoteId = "s2", profileId = profiles.currentIdNow))
        val set = versions.forSeries(db.seriesDao().byId(1)!!)!!
        assertEquals(2, set.options.size)
        assertEquals("s2", set.selected.remoteId)                      // la copie commencée
        assertNotEquals("s1", set.selected.remoteId)
    }
}

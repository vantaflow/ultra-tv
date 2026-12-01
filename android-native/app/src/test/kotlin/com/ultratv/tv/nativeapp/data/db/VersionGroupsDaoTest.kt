package com.ultratv.tv.nativeapp.data.db

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.repo.GroupKeyBackfill
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Une seule carte par groupe de copies : représentant (affiche, qualité, plus petit id), dédoublonnage global (« Tous », accueil)
 * ou par catégorie, compteurs, reprise après suppression du représentant, et remplissage différé des clés.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VersionGroupsDaoTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UltraDb::class.java).allowMainThreadQueries().build()
    private val movies get() = db.movieDao()
    private val series get() = db.seriesDao()

    @After fun close() = db.close()

    private fun mv(id: Long, name: String, cat: String, poster: String? = "p", year: Int? = 2021, rating: Double? = 7.0) =
        MovieEntity(id = id, providerId = 1, remoteId = "r$id", name = name, poster = poster, categoryId = cat, streamUrl = "u", container = null, year = year, rating = rating, plot = null)

    private fun sr(id: Long, name: String, cat: String, poster: String? = "p", year: Int? = 2021) =
        SeriesEntity(id = id, providerId = 1, remoteId = "s$id", name = name, poster = poster, categoryId = cat, year = year, rating = null, plot = null)

    private suspend fun allPage(): List<MovieEntity> {
        val page = movies.pagedAll(1, 0, listOf("")).load(PagingSource.LoadParams.Refresh(null, 100, false)) as PagingSource.LoadResult.Page
        return page.data
    }

    private suspend fun catPage(cat: String): List<MovieEntity> {
        val page = movies.pagedForCategory(1, cat, 0, listOf("")).load(PagingSource.LoadParams.Refresh(null, 100, false)) as PagingSource.LoadResult.Page
        return page.data
    }

    private suspend fun seed() {
        movies.upsertAll(listOf(
            mv(1, "Nocturne HD", "hd"),
            mv(2, "Nocturne 4K", "uhd"),
            mv(3, "AMZ: Nocturne", "hd", poster = null),
            mv(4, "Autre film", "hd", year = 2019),
            mv(5, "Nocturne", "hd", year = 1999),     // homonyme d'une autre année : jamais fusionné
        ))
        movies.refreshGroupReps(1)
    }

    @Test fun toutNeMontreQuUneCartePourLeGroupe_laMeilleureQualite() = runBlocking {
        seed()
        val ids = allPage().map { it.id }
        assertEquals(listOf(2L, 4L, 5L), ids)             // 4K (affiche + meilleure qualité), puis les titres distincts, ordre du fournisseur
    }

    @Test fun uneCategorieNAfficheQueSesCopies_dedoublonneesDansLaCategorie() = runBlocking {
        seed()
        assertEquals(listOf(1L, 4L, 5L), catPage("hd").map { it.id })   // dans « hd » : « Nocturne HD » (affiche) l'emporte sur la copie sans affiche
        assertEquals(listOf(2L), catPage("uhd").map { it.id })
    }

    @Test fun compteursParCategorie_etTotalDistinct() = runBlocking {
        seed()
        val counts = movies.observeCategoryCounts(1).first().associate { it.categoryId to it.n }
        assertEquals(mapOf<String?, Int>("hd" to 3, "uhd" to 1), counts)
        assertEquals(3, movies.observeDistinctCount(1).first())
        assertEquals(5, movies.observeCount(1).first())        // la garde de synchro garde les lignes réelles
    }

    @Test fun rangeesAccueil_sansDoublon() = runBlocking {
        seed()
        assertEquals(1, movies.observeLatest(1, 10).first().count { it.title == "Nocturne" && it.year == 2021 })
        assertEquals(1, movies.observeRecent(1, 10).first().count { it.title == "Nocturne" && it.year == 2021 })
        assertEquals(1, movies.observeTopRated(1, 10).first().count { it.year == 2021 })
    }

    @Test fun representantEgalite_plusPetitId() = runBlocking {
        movies.upsertAll(listOf(mv(10, "Zoe", "a"), mv(11, "Zoe", "a"), mv(12, "Zoe", "b")))
        movies.refreshGroupReps(1)
        assertEquals(listOf(10L), allPage().map { it.id })
        assertEquals(listOf(10L), catPage("a").map { it.id })
        assertEquals(listOf(12L), catPage("b").map { it.id })
    }

    @Test fun representantSupprime_uneAutreCopieReprend() = runBlocking {
        seed()
        movies.deleteForCategory(1, "uhd")              // la copie 4K disparaît (catégorie désactivée)
        movies.refreshGroupReps(1)
        assertEquals(listOf(1L, 4L, 5L), allPage().map { it.id })
    }

    @Test fun rafraichissementIdempotent_etNEcritQueLesChangements() = runBlocking {
        seed()
        val before = allPage().map { it.id }
        movies.refreshGroupReps(1); movies.refreshGroupReps(1)
        assertEquals(before, allPage().map { it.id })
    }

    @Test fun ligneSansCle_resteVisible_neSEffacePas() = runBlocking {
        movies.upsertAll(listOf(mv(1, "Foo", "a").copy(groupKey = ""), mv(2, "Foo", "a").copy(groupKey = "")))
        movies.refreshGroupReps(1)
        assertEquals(listOf(1L, 2L), allPage().map { it.id })
    }

    @Test fun remplissageDiffere_remplitLesClesPuisDedoublonne() = runBlocking {
        db.providerDao().upsert(ProviderEntity(id = 1, name = "Src", kind = "XTREAM", baseUrl = "http://h:8080", username = "u", password = "p"))
        movies.upsertAll(listOf(mv(1, "Nocturne HD", "hd").copy(groupKey = "", repScore = 0), mv(2, "Nocturne 4K", "uhd").copy(groupKey = "", repScore = 0), mv(3, "Autre", "hd").copy(groupKey = "", repScore = 0)))
        series.upsertAll(listOf(sr(1, "AMZ: Serie X", "s1").copy(groupKey = ""), sr(2, "Serie X", "s2").copy(groupKey = "")))
        assertEquals(3, allPage().size)
        val n = GroupKeyBackfill(db, db.providerDao(), movies, series).runNow(batch = 2, pauseMs = 0)
        assertEquals(5, n)
        assertTrue(movies.pendingGroupKeys(1, 10).isEmpty() && series.pendingGroupKeys(1, 10).isEmpty())
        assertEquals(2, allPage().size)
        assertEquals(1, series.observeDistinctCount(1).first())
        assertEquals(0, GroupKeyBackfill(db, db.providerDao(), movies, series).runNow(pauseMs = 0))    // rien à refaire
    }

    @Test fun groupeDUneSerie_toutesLesCopies() = runBlocking {
        series.upsertAll(listOf(sr(1, "AMZ: Serie X", "s1"), sr(2, "Serie X", "s2"), sr(3, "Autre serie", "s1")))
        series.refreshGroupReps(1)
        val key = series.byId(1)!!.groupKey
        assertEquals(listOf(1L, 2L), series.byGroup(1, key).map { it.id })
    }
}

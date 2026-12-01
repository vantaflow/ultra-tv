package com.ultratv.tv.nativeapp.data.db

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ultratv.tv.nativeapp.data.repo.GroupKeyBackfill
import com.ultratv.tv.nativeapp.data.versions.bestCopies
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
 * Un titre ne disparaît jamais parce que son représentant est écarté par un filtre : chaque requête garde la meilleure copie PARMI
 * celles qui passent les mêmes filtres (langue, note, genre, catégorie ; catégorie masquée du profil en Kotlin).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VersionGroupFiltersDaoTest {
    private val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), UltraDb::class.java).allowMainThreadQueries().build()
    private val movies get() = db.movieDao()
    private val series get() = db.seriesDao()

    @After fun close() = db.close()

    private fun mv(id: Long, name: String, cat: String, lang: String, rating: Double? = 7.0, year: Int? = 2021) =
        MovieEntity(id = id, providerId = 1, remoteId = "r$id", name = name, poster = "p", categoryId = cat, streamUrl = "u", container = null, year = year, rating = rating, plot = null).copy(lang = lang)

    private fun sr(id: Long, name: String, cat: String, lang: String) =
        SeriesEntity(id = id, providerId = 1, remoteId = "s$id", name = name, poster = "p", categoryId = cat, year = 2021, rating = 7.0, plot = null).copy(lang = lang)

    private suspend fun <T : Any> drain(src: PagingSource<Int, T>, size: Int): List<T> {
        val out = ArrayList<T>()
        var r = src.load(PagingSource.LoadParams.Refresh(null, size, false)) as PagingSource.LoadResult.Page
        out += r.data
        while (r.nextKey != null) {
            r = src.load(PagingSource.LoadParams.Append(r.nextKey!!, size, false)) as PagingSource.LoadResult.Page
            out += r.data
        }
        return out
    }

    private fun ids(l: List<MovieEntity>) = l.map { it.id }

    /** FR « HD » (1) et EN « 4K » (2) : sans filtre le représentant est la 4K (EN). */
    private suspend fun seedFrEn() {
        movies.upsertAll(listOf(mv(1, "Nocturne HD", "hd", "fr"), mv(2, "Nocturne 4K", "uhd", "en"), mv(3, "Autre", "hd", "en", year = 2019)))
    }

    @Test fun sansFiltre_uneSeuleCarte_laMeilleure() = runBlocking {
        seedFrEn()
        assertEquals(listOf(2L, 3L), ids(drain(movies.pagedAll(1, 0, listOf("")), 50)))
        assertEquals(2, movies.observeDistinctCount(1).first())
    }

    @Test fun puceDeLangue_laCopieFrSAfficheQuandLeRepresentantEstEn() = runBlocking {
        seedFrEn()
        assertEquals(listOf(1L), ids(drain(movies.pagedAll(1, 1, listOf("fr")), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredByRecent(1, 1, listOf("fr"), 0, 0, 0), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredByRating(1, 1, listOf("fr"), 0, 0, 0), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredByProvider(1, 1, listOf("fr"), 0, 0, 0), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredByTitle(1, 1, listOf("fr"), 0, 0, 0), 50)))
        assertEquals(listOf(2L, 3L), ids(drain(movies.pagedAll(1, 1, listOf("en")), 50)))
        assertEquals(mapOf("fr" to 1, "en" to 2), movies.observeLangCounts(1).first().associate { it.lang to it.n })
    }

    @Test fun puceDeLangue_dansUneCategorie() = runBlocking {
        movies.upsertAll(listOf(mv(1, "Nocturne HD", "tous", "fr"), mv(2, "Nocturne 4K", "tous", "en")))
        assertEquals(listOf(1L), ids(drain(movies.pagedForCategory(1, "tous", 1, listOf("fr")), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredInCategory(1, "tous", 1, listOf("fr"), 1, 0, 0, 0), 50)))
        assertEquals(listOf(2L), ids(drain(movies.pagedForCategory(1, "tous", 0, listOf("")), 50)))
    }

    @Test fun categorieMasquee_leRepresentantEcarte_uneAutreCopieS_affiche() = runBlocking {
        seedFrEn()
        val copies = movies.observeLatestCopies(1, 10).first()
        assertEquals(listOf(2L, 3L), ids(copies.bestCopies { true }.sortedBy { it.id }))
        // « uhd » masquée pour le profil : la copie HD du même titre reste montrée
        assertEquals(listOf(1L, 3L), ids(copies.bestCopies { it.categoryId != "uhd" }.sortedBy { it.id }))
        assertEquals(listOf(1L), ids(movies.observeTopRatedCopies(1, 10).first().bestCopies { it.categoryId != "uhd" && it.categoryId != "x" }.filter { it.title.startsWith("Nocturne") }))
    }

    @Test fun noteMinimale_laCopieQuiPasseLeFiltreS_affiche() = runBlocking {
        movies.upsertAll(listOf(mv(1, "Nocturne HD", "hd", "fr", rating = 8.0), mv(2, "Nocturne 4K", "uhd", "en", rating = 5.0)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredByRating(1, 0, listOf(""), 7, 0, 0), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedFilteredByRecent(1, 0, listOf(""), 7, 0, 0), 50)))
        assertEquals(listOf(2L), ids(drain(movies.pagedFilteredByRating(1, 0, listOf(""), 0, 0, 0), 50)))
        assertTrue(drain(movies.pagedFilteredByRating(1, 0, listOf(""), 9, 0, 0), 50).isEmpty())
    }

    @Test fun genre_laCopieDuGenreS_affiche() = runBlocking {
        seedFrEn()
        db.genreDao().insertAll(listOf(TitleGenreEntity(1, "MOVIE", "r1", "ACTION")))     // seule la copie FR porte le genre
        assertEquals(listOf(1L), ids(drain(movies.pagedGenreByRecent(1, "ACTION", 0, listOf(""), 0, 0, 0), 50)))
        assertEquals(listOf(1L), ids(drain(movies.pagedGenreByRating(1, "ACTION", 0, listOf(""), 0, 0, 0), 50)))
        assertEquals(listOf(1L), ids(movies.observeGenreRow(1, "ACTION", 10).first()))
        assertEquals(listOf(1L), ids(movies.byAutoGenre(1, "ACTION", 99, 10)))
        // genre porté par les deux copies : une seule carte, la meilleure
        db.genreDao().insertAll(listOf(TitleGenreEntity(1, "MOVIE", "r2", "ACTION")))
        assertEquals(listOf(2L), ids(drain(movies.pagedGenreByRecent(1, "ACTION", 0, listOf(""), 0, 0, 0), 50)))
    }

    @Test fun ligneSansCle_toujoursAffichee() = runBlocking {
        movies.upsertAll(listOf(mv(1, "Foo", "a", "fr").copy(groupKey = ""), mv(2, "Foo", "a", "fr").copy(groupKey = ""), mv(3, "Foo", "a", "en").copy(groupKey = "")))
        assertEquals(listOf(1L, 2L, 3L), ids(drain(movies.pagedAll(1, 0, listOf("")), 50)))
        assertEquals(listOf(2L, 1L), ids(drain(movies.pagedFilteredByRating(1, 1, listOf("fr"), 5, 0, 0), 50)))
        assertEquals(3, movies.observeDistinctCount(1).first())
    }

    @Test fun pagination_plusieursPages_sansDoublonNiTrou() = runBlocking {
        val rows = ArrayList<MovieEntity>()
        for (i in 1..30) { rows += mv(i * 2L - 1, "Titre numero $i", "c", "fr"); rows += mv(i * 2L, "Titre numero $i 4K", "c", "en") }
        movies.upsertAll(rows)
        val all = ids(drain(movies.pagedAll(1, 0, listOf("")), 7))
        assertEquals((1..30).map { it * 2L }, all)                                    // la 4K (EN) de chaque titre, dans l'ordre
        val fr = ids(drain(movies.pagedFilteredByProvider(1, 1, listOf("fr"), 0, 0, 0), 7))
        assertEquals((1..30).map { it * 2L - 1 }, fr)
        val cat = ids(drain(movies.pagedFilteredInCategory(1, "c", 1, listOf("fr"), 0, 0, 0, 0), 7))
        assertEquals(fr, cat)
        assertEquals(30, ids(drain(movies.pagedFilteredByRecent(1, 0, listOf(""), 0, 0, 0), 4)).toSet().size)
    }

    @Test fun series_memeRegle() = runBlocking {
        series.upsertAll(listOf(sr(1, "Serie X", "s1", "fr"), sr(2, "Serie X 4K", "s2", "en")))
        assertEquals(listOf(2L), drain(series.pagedAll(1, 0, listOf("")), 50).map { it.id })
        assertEquals(listOf(1L), drain(series.pagedAll(1, 1, listOf("fr")), 50).map { it.id })
        assertEquals(listOf(1L), drain(series.pagedFilteredByRecent(1, 1, listOf("fr"), 0, 0, 0), 50).map { it.id })
        assertEquals(listOf(1L), series.observeLatestCopies(1, 10).first().bestCopies { it.categoryId != "s2" }.map { it.id })
        assertEquals(1, series.observeDistinctCount(1).first())
    }

    private fun repAll(): List<Long> = db.openHelper.writableDatabase.query("SELECT id FROM movie WHERE repAll = 1 ORDER BY id").use { c -> generateSequence { if (c.moveToNext()) c.getLong(0) else null }.toList() }

    @Test fun recalculParTranches_memeResultatQueEnUnCoup() = runBlocking {
        seedFrEn()
        movies.refreshGroupReps(1, slice = 1)           // une tranche par identifiant
        assertEquals(listOf(2L, 3L), repAll())
    }

    @Test fun remplissage_autoCicatrise_memeSansCleVide() = runBlocking {
        db.providerDao().upsert(ProviderEntity(id = 1, name = "Src", kind = "XTREAM", baseUrl = "http://h:8080", username = "u", password = "p"))
        seedFrEn()
        movies.refreshGroupReps(1)
        db.openHelper.writableDatabase.execSQL("UPDATE movie SET repAll = 1")     // recalcul interrompu : plusieurs « représentants »
        assertEquals(listOf(1L, 2L, 3L), repAll())
        assertEquals(0, GroupKeyBackfill(db, db.providerDao(), movies, series).runNow(pauseMs = 0))   // aucune clé vide à remplir
        assertEquals(listOf(2L, 3L), repAll())
    }
}

package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ChannelDao
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import kotlinx.coroutines.yield

/**
 * Purge du contenu des catégories désactivées, par lots courts et HORS transaction. Un seul DELETE de dizaines de
 * milliers de films (index et recherche plein texte mis à jour ligne par ligne) gardait la base verrouillée plusieurs
 * minutes sur une box modeste : toute autre écriture attendait derrière (suppression de profil, choix du profil…).
 * Entre deux lots, la connexion d'écriture est rendue.
 */
object CategoryPurge {
    const val BATCH = 300
    /** SQLite plafonne les paramètres à 999 (identifiants de catégories + pid + limite). */
    private const val IDS_PER_QUERY = 500

    /** Appelle [deleteBatch] (ids, limite → lignes supprimées) jusqu'à épuisement, paquet d'identifiants par paquet. */
    suspend fun run(ids: List<String>, deleteBatch: suspend (List<String>, Int) -> Int) {
        for (chunk in ids.chunked(IDS_PER_QUERY)) {
            while (deleteBatch(chunk, BATCH) >= BATCH) yield()
        }
    }

    suspend fun purge(kind: String, pid: Long, ids: List<String>, channels: ChannelDao, movies: MovieDao, series: SeriesDao) = when (kind) {
        "LIVE" -> run(ids) { c, n -> channels.deleteForCategoriesLimited(pid, c, n) }
        "MOVIE" -> run(ids) { c, n -> movies.deleteForCategoriesLimited(pid, c, n) }
        else -> run(ids) { c, n -> series.deleteForCategoriesLimited(pid, c, n) }
    }
}

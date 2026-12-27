package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.EpgDao
import kotlinx.coroutines.yield

/**
 * Purge des programmes passés du guide, par lots courts et hors transaction. Un seul DELETE (appli rouverte après plusieurs
 * jours : tout l'ancien guide d'un coup) gardait la base verrouillée plus de 30 s sur une box de 2 Go, accueil vide pendant
 * ce temps. Entre deux lots, la connexion d'écriture est rendue.
 *
 * Avance par tranches de temps (index endMs) : les programmes gardés pour le replay ne sont lus qu'une fois par lot de leur
 * tranche, pas à chaque lot de toute la purge.
 */
object EpgPurge {
    const val BATCH = 500
    const val SLICE_MS = 3_600_000L

    suspend fun run(dao: EpgDao, nowMs: Long, pastCap: Int = EpgRetention.MAX_ARCHIVE_DAYS): Int {
        val end = nowMs - EpgRetention.PAST_KEEP_MS
        // Avant la plus longue archive possible : rien n'est gardé, une seule tranche.
        var from = Long.MIN_VALUE
        var to = minOf(end, nowMs - pastCap * EpgRetention.DAY_MS)
        var total = 0
        while (true) {
            do {
                val n = dao.deletePastSlice(from, to, nowMs, pastCap, BATCH)
                total += n
                yield()
            } while (n >= BATCH)
            if (to >= end) return total
            from = to
            to = minOf(end, to + SLICE_MS)
        }
    }
}

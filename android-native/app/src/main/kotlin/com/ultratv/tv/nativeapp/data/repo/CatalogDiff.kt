package com.ultratv.tv.nativeapp.data.repo

import androidx.room.Dao
import androidx.room.Query
import com.ultratv.tv.nativeapp.data.db.ChannelEntity

/** Lecture des chaînes existantes et suppressions ciblées pour la synchro par différences (même table `channel`). */
@Dao
interface ChannelDiffDao {
    @Query("SELECT * FROM channel WHERE providerId = :pid")
    suspend fun allForProvider(pid: Long): List<ChannelEntity>

    @Query("DELETE FROM channel WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

/**
 * Différences entre les chaînes en base et la playlist reçue, par identifiant fournisseur (`remoteId`, clé unique en
 * base : aucune collision possible à l'écriture). Une ligne identique n'est pas réécrite ; une ligne modifiée garde son
 * id Room (favoris, programmes du guide). Les chaînes manuelles ne sont jamais supprimées ici (voir [ManualChannels]).
 */
object CatalogDiff {
    data class Plan(val toWrite: List<ChannelEntity>, val toDelete: List<Long>, val unchanged: Int) {
        val writes get() = toWrite.size + toDelete.size
    }

    /** [incoming] : lignes prêtes à écrire (rang de catégorie déjà posé). */
    fun plan(existing: List<ChannelEntity>, incoming: List<ChannelEntity>): Plan {
        val byRemote = HashMap<String, ChannelEntity>(existing.size * 2)
        for (e in existing) if (!ManualChannels.isManual(e.remoteId)) byRemote[e.remoteId] = e
        val toWrite = ArrayList<ChannelEntity>()
        val seen = HashSet<String>(incoming.size * 2)
        var unchanged = 0
        for (c in incoming) {
            if (!seen.add(c.remoteId)) continue // doublon dans la playlist : la première gagne (comme l'index unique)
            val e = byRemote[c.remoteId]
            if (e == null) { toWrite += c.copy(id = 0); continue }
            val row = c.copy(id = e.id)
            if (row == e) unchanged++ else toWrite += row
        }
        val toDelete = byRemote.values.filter { it.remoteId !in seen }.map { it.id }
        return Plan(toWrite, toDelete, unchanged)
    }
}

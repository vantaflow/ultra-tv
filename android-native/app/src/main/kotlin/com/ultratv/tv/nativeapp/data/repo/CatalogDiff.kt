package com.ultratv.tv.nativeapp.data.repo

import androidx.room.Dao
import androidx.room.Query
import com.ultratv.tv.nativeapp.data.db.ChannelEntity

/** Empreinte des chaînes existantes pour la synchro par diff (champs comparés seulement). */
data class ChannelFingerprint(
    val id: Long, val remoteId: String, val name: String?, val logo: String?,
    val categoryId: String?, val streamUrl: String, val epgChannelId: String?,
    val props: String?, val catchupSource: String?, val catchupDays: Int,
    val num: Int, val seq: Int,
)

/** Lecture des empreintes et suppressions ciblées : même table `channel`, DAO séparé. */
@Dao
interface ChannelDiffDao {
    @Query("""SELECT id, remoteId, name, logo, categoryId, streamUrl, epgChannelId, props, catchupSource, catchupDays, num, seq
              FROM channel WHERE providerId = :pid""")
    suspend fun fingerprints(pid: Long): List<ChannelFingerprint>

    @Query("DELETE FROM channel WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

/**
 * Diff du catalogue direct : la clé d'identité est `epgChannelId` (tvg-id) s'il existe,
 * sinon l'URL du flux. L'ordre (seq) n'entre pas dans l'empreinte : un réordonnancement
 * du fournisseur ne réécrit pas les lignes inchangées, mais un changement de numéro
 * (renumérotation séquentielle) est réécrit. L'id Room des lignes conservées est gardé :
 * favoris, programmes EPG et liens survivent à la synchro.
 */
object CatalogDiff {

    private fun keyOf(epgChannelId: String?, streamUrl: String): String =
        epgChannelId?.takeIf { it.isNotBlank() } ?: streamUrl

    data class Plan(
        val toInsert: List<ChannelEntity>,
        val toUpdate: List<ChannelEntity>,
        val toDelete: List<Long>,
        val unchangedCount: Int,
    ) { val hasWrites get() = toInsert.isNotEmpty() || toUpdate.isNotEmpty() || toDelete.isNotEmpty() }

    fun plan(existing: List<ChannelFingerprint>, incoming: List<ChannelEntity>): Plan {
        val byKey = HashMap<String, MutableList<ChannelFingerprint>>(existing.size * 2)
        for (e in existing) byKey.getOrPut(keyOf(e.epgChannelId, e.streamUrl)) { ArrayList() }.add(e)

        val toInsert = ArrayList<ChannelEntity>()
        val toUpdate = ArrayList<ChannelEntity>()
        val used = HashSet<Long>()
        var unchanged = 0

        for (c in incoming) {
            val key = keyOf(c.epgChannelId, c.streamUrl)
            val match = byKey[key]?.firstOrNull { it.id !in used }
            if (match == null) { toInsert += c; continue }
            used.add(match.id)
            val same =
                match.name == c.name && match.logo == c.logo && match.categoryId == c.categoryId &&
                match.streamUrl == c.streamUrl && match.epgChannelId == c.epgChannelId &&
                match.props == c.props && match.catchupSource == c.catchupSource &&
                match.catchupDays == c.catchupDays && match.num == c.num
            if (same) unchanged++
            // remoteId conservé : l'index unique (providerId, remoteId) interdit un changement de clé
            // sur une ligne existante (les remoteId séquentiels « m3u-N » dépendent de l'ordre du fichier).
            toUpdate += c.copy(id = match.id, remoteId = match.remoteId, seq = if (same) match.seq else c.seq)
        }
        val toDelete = existing.filter { it.id !in used }.map { it.id }
        return Plan(toInsert, toUpdate, toDelete, unchanged)
    }
}

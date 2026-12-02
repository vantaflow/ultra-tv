package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Règles pures des réglages locaux d'une source (testées à part). */
object SourceLocalRules {
    /** Sources utilisables : toutes sauf les désactivées. */
    fun enabled(providers: List<ProviderEntity>, disabled: Set<Long>): List<ProviderEntity> =
        if (disabled.isEmpty()) providers else providers.filter { it.id !in disabled }

    /** L'alerte de [providerId] pour cette erreur ([kind]) a été masquée (et aucune synchro n'a réussi depuis). */
    fun isMuted(mutes: Map<Long, String>, providerId: Long, kind: String): Boolean = mutes[providerId] == kind

    /** Une source peut être désactivée si au moins une autre reste active (l'appli n'est jamais sans source). */
    fun canDisable(providers: List<ProviderEntity>, disabled: Set<Long>, id: Long): Boolean =
        id !in disabled && providers.any { it.id != id && it.id !in disabled }

    fun encodeIds(ids: Set<Long>): String = ids.sorted().joinToString(",")
    fun decodeIds(raw: String?): Set<Long> = raw.orEmpty().split(',').mapNotNull { it.trim().toLongOrNull() }.toSet()
    fun encodeMutes(m: Map<Long, String>): String = m.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }
    fun decodeMutes(raw: String?): Map<Long, String> = raw.orEmpty().split(',').mapNotNull { e ->
        val i = e.indexOf('=')
        if (i <= 0) null else e.substring(0, i).trim().toLongOrNull()?.let { it to e.substring(i + 1).trim() }
    }.filter { it.second.isNotEmpty() }.toMap()
}

/**
 * Réglages propres à cet appareil pour chaque source, hors base de données (la synchro cloud recrée les sources) :
 * - sources désactivées : gardées (identifiants, catalogue), mais ni synchronisées ni proposées nulle part ;
 * - alertes masquées : l'erreur de synchro d'une source n'est plus affichée en bandeau, jusqu'à la prochaine synchro réussie.
 */
@Singleton
class SourceLocalPrefs internal constructor(
    private val read: (String) -> String?,
    private val write: (String, String?) -> Unit,
) {
    @Inject constructor(@dagger.hilt.android.qualifiers.ApplicationContext ctx: android.content.Context) : this(
        { k -> ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getString(k, null) },
        { k, v -> ctx.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().apply { if (v == null) remove(k) else putString(k, v) }.apply() },
    )

    private val _disabled = MutableStateFlow(SourceLocalRules.decodeIds(read(KEY_DISABLED)))
    val disabled: StateFlow<Set<Long>> = _disabled
    private val _mutes = MutableStateFlow(SourceLocalRules.decodeMutes(read(KEY_MUTES)))
    val mutes: StateFlow<Map<Long, String>> = _mutes

    fun isDisabled(id: Long) = id in _disabled.value

    @Synchronized fun setDisabled(id: Long, on: Boolean) {
        val next = if (on) _disabled.value + id else _disabled.value - id
        if (next == _disabled.value) return
        write(KEY_DISABLED, SourceLocalRules.encodeIds(next).ifEmpty { null })
        _disabled.value = next
    }

    @Synchronized fun mute(id: Long, kind: String) = setMutes(_mutes.value + (id to kind))
    @Synchronized fun unmute(id: Long) { if (id in _mutes.value) setMutes(_mutes.value - id) }

    /** Source supprimée : plus rien à retenir pour elle. */
    @Synchronized fun forget(id: Long) { setDisabled(id, false); unmute(id) }

    private fun setMutes(m: Map<Long, String>) {
        write(KEY_MUTES, SourceLocalRules.encodeMutes(m).ifEmpty { null })
        _mutes.value = m
    }

    companion object {
        private const val PREFS = "source_local"
        private const val KEY_DISABLED = "disabled"
        private const val KEY_MUTES = "muted_alerts"

        /** Sans persistance (tests). */
        fun inMemory(): SourceLocalPrefs {
            val m = HashMap<String, String>()
            return SourceLocalPrefs({ m[it] }, { k, v -> if (v == null) m.remove(k) else m[k] = v })
        }
    }
}

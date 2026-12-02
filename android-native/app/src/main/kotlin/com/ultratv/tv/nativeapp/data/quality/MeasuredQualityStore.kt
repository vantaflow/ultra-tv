package com.ultratv.tv.nativeapp.data.quality

import android.content.Context
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Dernière qualité mesurée par chaîne ([MeasuredQuality], clé « source:identifiant du flux », stable d'une synchro à
 * l'autre alors que l'identifiant local de la chaîne change). Lue par les pastilles du Direct, écrite par le lecteur une
 * fois l'image lancée. Petit fichier de préférences, chargé une fois hors du fil principal ; aucun coût hors lecture.
 */
object MeasuredQualityStore {
    private const val PREFS = "measured_quality"
    private const val KEY = "v1"
    private const val MAX_ENTRIES = 3000

    /** Lu pendant la composition (lecture fine, clé par clé) ; écrit seulement sur le fil principal. */
    val state: SnapshotStateMap<String, Int> = mutableStateMapOf()

    private val loaded = AtomicBoolean(false)
    /** Ordre d'écriture (la plus ancienne mesure part en premier au-delà de [MAX_ENTRIES]). */
    private val order = LinkedHashMap<String, Int>()

    fun key(providerId: Long, remoteId: String) = "$providerId:$remoteId"

    /** Charge le fichier une fois (lecture disque sur IO, application à l'état sur le fil principal). */
    suspend fun load(context: Context) {
        if (!loaded.compareAndSet(false, true)) return
        val raw = withContext(Dispatchers.IO) {
            runCatching { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) }.getOrNull()
        }
        val parsed = decode(raw)
        withContext(Dispatchers.Main) {
            synchronized(order) { parsed.forEach { (k, v) -> if (k !in order) order[k] = v } }
            parsed.forEach { (k, v) -> if (k !in state) state[k] = v }
        }
    }

    /** Enregistre une mesure (appel depuis le fil principal) ; écriture disque sur IO, seulement si la valeur change. */
    suspend fun put(context: Context, key: String, packed: Int) {
        if (state[key] == packed) return
        state[key] = packed
        val snapshot = synchronized(order) {
            order.remove(key); order[key] = packed
            while (order.size > MAX_ENTRIES) order.remove(order.keys.first())
            encode(order)
        }
        withContext(Dispatchers.IO) {
            runCatching { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, snapshot).apply() }
        }
    }

    internal fun encode(m: Map<String, Int>): String = m.entries.joinToString(";") { "${it.key}=${it.value}" }

    internal fun decode(raw: String?): List<Pair<String, Int>> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(';').mapNotNull { part ->
            val i = part.lastIndexOf('=')
            if (i <= 0) null else part.substring(i + 1).toIntOrNull()?.let { part.substring(0, i) to it }
        }
    }
}

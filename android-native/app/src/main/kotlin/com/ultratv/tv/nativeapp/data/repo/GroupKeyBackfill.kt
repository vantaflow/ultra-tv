package com.ultratv.tv.nativeapp.data.repo

import androidx.room.withTransaction
import com.ultratv.tv.nativeapp.data.db.GroupKeyRow
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.ProviderRawDao
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.db.refreshGroupReps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remplissage DIFFÉRÉ de `groupKey` / `repScore` des films et séries déjà en base avant la migration 24 → 25 (celle-ci n'ajoute que les
 * colonnes : calculer 180 000 clés en Kotlin pendant l'ouverture de la base bloquerait le démarrage d'une box). En tâche de fond, par
 * lots (clés calculées HORS transaction, puis écriture du lot en transaction courte, une pause entre deux), puis recalcul des
 * représentants de CHAQUE source à chaque lancement (auto-cicatrisation : appli tuée entre une suppression et le recalcul), par tranches courtes.
 *
 * Fiable parce qu'AUTO-CICATRISANT : le travail restant se lit dans la base (`groupKey` vide), pas dans un drapeau mémorisé ; une
 * interruption (appli tuée) est reprise au lancement suivant. Les synchros écrivent directement la clé : elles ne créent plus de ligne vide.
 * Tant qu'une ligne n'a pas de clé, elle reste son propre représentant (on voit un doublon, jamais un titre disparu).
 */
@Singleton
class GroupKeyBackfill @Inject constructor(
    private val db: UltraDb,
    private val providers: ProviderRawDao,
    private val movieDao: MovieDao,
    private val seriesDao: SeriesDao,
    /** Version des règles de clé déjà appliquée aux lignes en base ; absente dans les tests (pas de remise à zéro). */
    private val keyVersion: GroupKeyVersion? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + com.ultratv.tv.nativeapp.BackgroundTasks.handler("groupKeys"))
    private val lock = Mutex()

    /** Lance le remplissage s'il reste des lignes sans clé (sans effet s'il tourne déjà). */
    fun ensure(delayMs: Long = 0) {
        if (lock.isLocked) return
        scope.launch {
            if (delayMs > 0) delay(delayMs)
            runCatching { runNow() }
        }
    }

    /** Remplit films puis séries, recalcule les représentants de toutes les sources ; renvoie le nombre de lignes remplies. */
    suspend fun runNow(batch: Int = BATCH, pauseMs: Long = PAUSE_MS): Int = lock.withLock {
        var total = 0
        // Règles de clé plus récentes que les lignes en base : seules les lignes concernées repassent à « sans clé », puis sont
        // recalculées ci-dessous. La version n'est notée qu'APRÈS la remise à zéro (appli tuée entre les deux : refait, sans dommage).
        if (keyVersion != null && keyVersion.applied() < GroupKeyVersion.CURRENT) {
            // Lignes dont le nom finit par « [MULTI-SUB] » ou « - 2026 » (voir TitleGroup.stripSuffixes) : la clé repasse à vide.
            db.withTransaction {
                for (table in listOf("movie", "series")) db.openHelper.writableDatabase.execSQL(
                    "UPDATE $table SET groupKey = '' WHERE groupKey != '' AND (name LIKE '%]%' OR name LIKE '% - 19__%' OR name LIKE '% - 20__%')",
                )
            }
            keyVersion.markApplied()
        }
        val ids = providers.allIds()
        // Source par source : la requête passe par l'index (providerId, groupKey) ; sans lui, chaque lancement relirait toute la table.
        for (pid in ids) {
            while (true) {
                val rows = movieDao.pendingGroupKeys(pid, batch)
                if (rows.isEmpty()) break
                write(rows, series = false) { id, key, score -> movieDao.setGroupKey(id, key, score) }
                total += rows.size
                if (pauseMs > 0) delay(pauseMs)
            }
            while (true) {
                val rows = seriesDao.pendingGroupKeys(pid, batch)
                if (rows.isEmpty()) break
                write(rows, series = true) { id, key, score -> seriesDao.setGroupKey(id, key, score) }
                total += rows.size
                if (pauseMs > 0) delay(pauseMs)
            }
        }
        total
    }

    /** Clés et scores calculés HORS transaction (CPU), puis le lot écrit en une transaction courte (verrou d'écriture tenu le moins possible). */
    private suspend fun write(rows: List<GroupKeyRow>, series: Boolean, set: suspend (Long, String, Int) -> Unit) {
        val computed = rows.map { Triple(it.id, TitleGroup.keyOf(it.name, it.year, series), VersionQuality.score(it.poster, it.name)) }
        db.withTransaction { for ((id, key, score) in computed) set(id, key, score) }
    }

    private companion object {
        const val BATCH = 1_000
        const val PAUSE_MS = 40L
    }
}

/** Version des règles de [TitleGroup.keyOf] appliquée aux clés déjà enregistrées (2 : « [MULTI-SUB] » et « - 2026 » en fin de nom). */
@Singleton
class GroupKeyVersion @Inject constructor(@dagger.hilt.android.qualifiers.ApplicationContext ctx: android.content.Context) {
    private val sp = ctx.getSharedPreferences("group_keys", android.content.Context.MODE_PRIVATE)
    fun applied(): Int = sp.getInt(KEY, 1)
    fun markApplied() { sp.edit().putInt(KEY, CURRENT).apply() }

    companion object {
        const val CURRENT = 2
        private const val KEY = "version"
    }
}

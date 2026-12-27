package com.ultratv.tv.nativeapp.data.repo

import com.ultratv.tv.nativeapp.data.db.WatchHistoryDao
import com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject
import javax.inject.Singleton

/** Dernière minute : titre considéré comme terminé (même seuil que « Continuer à regarder » et la marque « vu »). */
const val FINISHED_TAIL_MS = 60_000L

/**
 * Position où relancer un titre : terminé, il repart du début. Avant (#342), un épisode vu en entier reprenait à sa toute
 * fin : la lecture se terminait aussitôt et passait à l'épisode suivant. Durée inconnue (0) : position gardée.
 */
fun resumeStartMs(positionMs: Long, durationMs: Long): Long =
    if (durationMs > 0 && positionMs >= durationMs - FINISHED_TAIL_MS) 0L else positionMs.coerceAtLeast(0L)

@Singleton
class HistoryRepository @Inject constructor(
    private val dao: WatchHistoryDao,
    private val profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
    private val seriesDao: com.ultratv.tv.nativeapp.data.db.SeriesDao,
) {
    fun recent(pid: Long, limit: Int = 30): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeRecent(it, pid, limit) }

    fun recentByKind(pid: Long, kind: String, limit: Int = 30): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeRecentByKind(it, pid, kind, limit) }

    fun continueWatching(pid: Long, limit: Int = 20): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeContinueWatching(it, pid, limit) }

    fun episodesOf(pid: Long, seriesRemoteId: String): Flow<List<WatchHistoryEntity>> =
        profiles.currentId.flatMapLatest { dao.observeEpisodesOf(it, pid, seriesRemoteId) }

    suspend fun record(
        providerId: Long,
        kind: String,
        remoteId: String,
        title: String,
        poster: String?,
        streamUrl: String,
        positionMs: Long,
        durationMs: Long,
        parentRemoteId: String? = null,
    ) {
        dao.upsert(
            WatchHistoryEntity(
                providerId = providerId,
                kind = kind,
                remoteId = remoteId,
                title = title,
                // Épisode sans image : affiche de la série (carte vide à l'accueil, refus de Google TV sans image).
                poster = poster ?: parentRemoteId?.let { seriesDao.byRemoteId(providerId, it) }?.let { it.poster ?: it.backdrop },
                streamUrl = streamUrl,
                positionMs = positionMs,
                durationMs = durationMs,
                watchedAt = System.currentTimeMillis(),
                parentRemoteId = parentRemoteId,
                profileId = profiles.currentIdNow,
            ),
        )
    }

    suspend fun remove(providerId: Long, kind: String, remoteId: String) =
        dao.remove(profiles.currentIdNow, providerId, kind, remoteId)

    /** Position de reprise d'un film ou d'un épisode (ms) ; 0 = depuis le début, y compris s'il est terminé ([resumeStartMs]). */
    suspend fun resumePositionMs(providerId: Long, kind: String, remoteId: String): Long =
        dao.get(profiles.currentIdNow, providerId, kind, remoteId)?.let { resumeStartMs(it.positionMs, it.durationMs) } ?: 0L
}

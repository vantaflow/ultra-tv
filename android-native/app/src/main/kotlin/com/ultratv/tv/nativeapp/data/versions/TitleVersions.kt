package com.ultratv.tv.nativeapp.data.versions

import com.ultratv.tv.nativeapp.data.db.CategoryDao
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import com.ultratv.tv.nativeapp.data.db.SeriesEntity
import com.ultratv.tv.nativeapp.data.db.WatchHistoryDao
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.repo.TitleGroup
import com.ultratv.tv.nativeapp.data.repo.VersionQuality
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Versions (copies) d'un film ou d'une série : toutes les lignes du même groupe ([TitleGroup]) dans la même source, avec leur qualité,
 * leur langue, le nom de leur catégorie et la progression du profil. Ouvrir la fiche depuis N'IMPORTE QUELLE copie donne le même groupe.
 * Un titre sans clé encore remplie ([com.ultratv.tv.nativeapp.data.repo.GroupKeyBackfill]) se compose seul : jamais de version inventée.
 */
@Singleton
class TitleVersions @Inject constructor(
    private val movieDao: MovieDao,
    private val seriesDao: SeriesDao,
    private val categoryDao: CategoryDao,
    private val historyDao: WatchHistoryDao,
    private val profiles: ProfileRepository,
    private val choices: VersionChoiceStore,
) {
    suspend fun forMovie(opened: MovieEntity, allow: (categoryId: String?) -> Boolean = { true }): VersionSet? {
        val key = keyOf(opened.groupKey, opened.name, opened.year, series = false)
        val copies = if (opened.groupKey.isBlank()) listOf(opened) else movieDao.byGroup(opened.providerId, key).ifEmpty { listOf(opened) }
        val cats = categoryNames(opened.providerId, "MOVIE")
        val me = profiles.currentIdNow
        val options = copies.map { m ->
            val h = historyDao.get(me, m.providerId, "MOVIE", m.remoteId)
            option(m.id, m.remoteId, m.name, m.categoryId, cats, m.lang, !m.poster.isNullOrBlank(), h?.positionMs ?: 0L, h?.durationMs ?: 0L, h?.watchedAt ?: 0L, com.ultratv.tv.nativeapp.ui.detail.durationMinutes(com.ultratv.tv.nativeapp.data.repo.TitleCleaner.presentable(m.duration)))
        }
        return compose(key, "MOVIE", opened.providerId, options.filter { it.remoteId == opened.remoteId || allow(it.categoryId) }, opened.remoteId)
    }

    suspend fun forSeries(opened: SeriesEntity, allow: (categoryId: String?) -> Boolean = { true }): VersionSet? {
        val key = keyOf(opened.groupKey, opened.name, opened.year, series = true)
        val copies = if (opened.groupKey.isBlank()) listOf(opened) else seriesDao.byGroup(opened.providerId, key).ifEmpty { listOf(opened) }
        val cats = categoryNames(opened.providerId, "SERIES")
        val me = profiles.currentIdNow
        val options = copies.map { s ->
            // Progression d'une copie de série : son épisode le plus récemment regardé (la reprise reste attachée à l'épisode, donc à la copie).
            val last = historyDao.lastEpisodeOf(me, s.providerId, s.remoteId)
            option(s.id, s.remoteId, s.name, s.categoryId, cats, s.lang, !s.poster.isNullOrBlank(), last?.positionMs ?: 0L, last?.durationMs ?: 0L, last?.watchedAt ?: 0L)
        }
        return compose(key, "SERIES", opened.providerId, options.filter { it.remoteId == opened.remoteId || allow(it.categoryId) }, opened.remoteId)
    }

    /** Retient la version choisie pour ce titre (profil courant). */
    fun choose(kind: String, providerId: Long, groupKey: String, remoteId: String) = choices.set(kind, providerId, groupKey, remoteId)

    private fun keyOf(stored: String, name: String, year: Int?, series: Boolean) = stored.ifBlank { TitleGroup.keyOf(name, year, series) }

    private suspend fun categoryNames(pid: Long, kind: String): Map<String, String> =
        categoryDao.forProviderKind(pid, kind).associate { it.remoteId to com.ultratv.tv.nativeapp.ui.common.prettyCategoryName(it.name) }

    private fun option(
        id: Long, remoteId: String, name: String, categoryId: String?, cats: Map<String, String>, lang: String, poster: Boolean,
        progress: Long, duration: Long, watchedAt: Long, runtimeMin: Int? = null,
    ): VersionOption {
        val catName = categoryId?.let { cats[it] }
        return VersionOption(
            entityId = id, remoteId = remoteId, categoryId = categoryId, categoryName = catName, lang = lang, quality = VersionQuality.of(name, catName),
            audio = VersionLogic.audioIn(name, catName), hasPoster = poster, progressMs = progress, durationMs = duration, watchedAt = watchedAt, runtimeMin = runtimeMin,
        )
    }

    private fun compose(key: String, kind: String, providerId: Long, options: List<VersionOption>, openedRemoteId: String): VersionSet? {
        if (options.isEmpty()) return null
        val saved = choices.get(kind, providerId, key)
        val selected = VersionLogic.preselect(options, saved) ?: options.first { it.remoteId == openedRemoteId }
        return VersionSet(key, options, selected)
    }
}

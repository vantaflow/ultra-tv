package com.ultratv.tv.nativeapp.ui.series

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.data.db.EpisodeEntity
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.trailerLabel
import com.ultratv.tv.nativeapp.i18n.versionSeriesNote
import com.ultratv.tv.nativeapp.ui.common.FavoriteButton
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Fiche série (maquette SerieDetail) : colonne gauche 560 px, saisons en onglets et épisodes 16:9 à droite. */
@Composable
fun SeriesDetailScreen(
    seriesId: Long,
    onPlayEpisode: (url: String, title: String) -> Unit,
    onBack: () -> Unit = {},
    onOpenPerson: (String) -> Unit = {},
    vm: SeriesDetailViewModel = hiltViewModel(),
) {
    // Images introuvables de la fiche : UNE ligne de journal à la sortie de l'écran (jamais une par image).
    val tally = com.ultratv.tv.nativeapp.ui.common.rememberImageFailureTally("series")
    androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.common.LocalImageFailures provides tally) {
        SeriesDetailBody(seriesId, onPlayEpisode, onBack, onOpenPerson, vm)
    }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun SeriesDetailBody(
    seriesId: Long,
    onPlayEpisode: (url: String, title: String) -> Unit,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    vm: SeriesDetailViewModel,
) {
    val s by vm.series.collectAsState()
    val eps by vm.episodes.collectAsState()
    val loading by vm.loading.collectAsState()
    val watched by vm.watched.collectAsState()
    val traktSeen by vm.traktWatchedEpisodes.collectAsState()
    val extRatings by vm.ratings.collectAsState()
    val trailerUrl by vm.trailer.collectAsState()
    val logo by vm.logo.collectAsState()
    val epLine by vm.episodeLine.collectAsState()
    val versionSet by vm.versions.collectAsState()
    var versionsPanel by remember { mutableStateOf(false) }
    // Bande-annonce : lue dans l'appli (lecteur intégré), jamais dans l'appli ou le site YouTube.
    val trailerKey = remember(trailerUrl) { trailerUrl?.let(com.ultratv.tv.nativeapp.data.tmdb.TmdbTrailer::keyOf) }
    var trailerOpen by remember { mutableStateOf(false) }
    LaunchedEffect(seriesId) { vm.load(seriesId) }

    val loadState by vm.load.collectAsState()
    val epError by vm.episodesError.collectAsState()
    val series = s
    val S = LocalStrings.current
    val D = LocalDs.current
    // Chargement, série retirée de la source, lecture locale en échec : un état dessiné avec son action (jamais « Chargement… » sans fin).
    if (series == null || loadState != com.ultratv.tv.nativeapp.ui.detail.DetailLoad.Ready) {
        com.ultratv.tv.nativeapp.ui.detail.DetailStatePanel(loadState, onRetry = vm::retry, onBack = onBack)
        return
    }
    // Contrôle parental : catégorie verrouillée (code) ou masquée par le profil : ni fond, ni affiche, ni synopsis, ni requête d'image.
    val lock by vm.lock.collectAsState()
    if (lock != com.ultratv.tv.nativeapp.ui.detail.DetailLock.NONE) {
        com.ultratv.tv.nativeapp.ui.detail.LockedDetailGate(lock, com.ultratv.tv.nativeapp.data.repo.TitleCleaner.tidy(series.title), onUnlocked = vm::unlock, onBack = onBack)
        return
    }
    val seasons = remember(eps) { com.ultratv.tv.nativeapp.ui.detail.seasonsOf(eps) }
    val progress = remember(watched) { watched.associateBy { it.remoteId } }
    // Épisode à reprendre : le dernier regardé non terminé, sinon le suivant du dernier terminé, sinon le tout premier.
    val target: EpisodeEntity? = remember(eps, watched, traktSeen) { resumeTarget(eps, watched, traktSeen) }
    val resuming = target != null && isStarted(progress[target.remoteId])
    var season by remember(series.id) { mutableStateOf<Int?>(null) }
    val activeSeason = com.ultratv.tv.nativeapp.ui.detail.activeSeasonOf(seasons, season, target?.season)
    val shown = remember(eps, activeSeason) { eps.filter { it.season == activeSeason } }
    // Titres / résumés / vignettes TMDB : seule la saison affichée est demandée (la suivante en arrière-plan).
    LaunchedEffect(activeSeason) { vm.showSeason(activeSeason) }
    // Téléchargements hors ligne de la série (par identifiant d'épisode) et avertissement « connexion » avant une lecture en ligne.
    val dlVm: com.ultratv.tv.nativeapp.ui.downloads.DownloadActionsViewModel = hiltViewModel()
    val dlStrings = com.ultratv.tv.nativeapp.ui.downloads.rememberDownloadStrings()
    val dlFlow = remember(series.providerId, series.remoteId) { dlVm.forSeries(series) }
    val downloads by dlFlow.collectAsState(initial = emptyMap())
    val playOnline = onPlayEpisode
    val onPlayEpisode: (String, String) -> Unit = { u, t ->
        eps.firstOrNull { it.streamUrl == u }?.let { dlVm.warnBeforePlay(series.providerId, "EPISODE", it.remoteId, dlStrings) }
        playOnline(u, t)
    }

    // Appui long sur un épisode commencé (#342) : reprendre, depuis le début, ou télécharger.
    var episodeMenu by remember(series.id) { mutableStateOf<EpisodeEntity?>(null) }
    val toggleDownload: (EpisodeEntity) -> Unit = { ep -> downloads[ep.remoteId]?.let { dlVm.act(it, dlStrings) } ?: dlVm.downloadEpisode(series, ep, dlStrings) }
    val episodeMenuDialog: @Composable () -> Unit = {
        episodeMenu?.let { ep ->
            EpisodeMenu(
                ep, com.ultratv.tv.nativeapp.ui.downloads.downloadLabel(downloads[ep.remoteId], dlStrings), onDismiss = { episodeMenu = null },
                onPlay = { fromStart -> vm.playEpisode(series.name, series.remoteId, series.providerId, ep, fromStart, onPlayEpisode) },
                onDownload = { toggleDownload(ep) },
            )
        }
    }

    // Versions (copies) de la série : la rangée n'existe que s'il y en a au moins deux ; les saisons et épisodes suivent la version choisie.
    val versionsUi = remember(versionSet, D.lang) {
        com.ultratv.tv.nativeapp.ui.detail.buildVersionsUi(versionSet, D, D.hourShort.replace("%d", "").trim(), D.minShort.replace("%d", "").trim(), com.ultratv.tv.nativeapp.data.versions.VersionLogic.SERIES_SLOTS)
    }
    // « Ma liste » reste attachée à la copie d'où l'on vient, quelle que soit la version affichée.
    val favId = vm.openedRemoteId ?: series.remoteId

    if (com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
        val M = com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current
        val tc = com.ultratv.tv.nativeapp.data.repo.TitleCleaner
        val twoPane = com.ultratv.tv.nativeapp.ui.mobile.usesTwoPane(com.ultratv.tv.nativeapp.ui.common.LocalUiWidthDp.current)
        val fav: com.ultratv.tv.nativeapp.ui.common.FavoriteToggleViewModel = hiltViewModel()
        LaunchedEffect(favId) { fav.set("SERIES", favId) }
        val isFav by fav.isFav.collectAsState()
        val info: @Composable ColumnScope.() -> Unit = {
            Text(tc.tidy(series.title), color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 31.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            com.ultratv.tv.nativeapp.ui.mobile.MetaRow(
                listOfNotNull(series.year?.toString(), if (seasons.isNotEmpty()) D.seasonsCount(seasons.size) else null, tc.presentable(series.genre)) + com.ultratv.tv.nativeapp.data.tmdb.RatingsLogic.labels(extRatings, series.rating?.takeIf { it > 0.0 && it <= 10.0 }),
                listOfNotNull(series.lang.takeIf { it.isNotBlank() }?.uppercase()),
            )
            if (target != null) com.ultratv.tv.nativeapp.ui.mobile.MobilePrimaryButton(
                if (resuming) D.resumeEpisode(target.season, target.episode) else D.playEpisodeLabel(target.season, target.episode),
                { vm.playEpisode(series.name, series.remoteId, series.providerId, target, onReady = onPlayEpisode) },
            )
            com.ultratv.tv.nativeapp.ui.mobile.MobileActionTile(Icons.Heart, if (isFav) M.inMyList else M.myList, { fav.toggle() }, Modifier.fillMaxWidth(), active = isFav, fill = isFav)
            if (trailerKey != null) com.ultratv.tv.nativeapp.ui.mobile.MobileActionTile(com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Trailer, D.trailerLabel, { trailerOpen = true }, Modifier.fillMaxWidth())
            com.ultratv.tv.nativeapp.ui.trakt.TraktSeriesButton(series, eps, activeSeason, touch = true)
            if (versionsUi != null) com.ultratv.tv.nativeapp.ui.detail.VersionGroup(
                versionsUi, onSelect = vm::selectVersion, onOpenAll = { versionsPanel = true }, note = D.versionSeriesNote, chipMaxWidth = 240.dp,
            )
            tc.presentable(series.plot)?.let { com.ultratv.tv.nativeapp.ui.mobile.ExpandableText(it) }
        }
        val episodes: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {
            if (seasons.size > 1) item(key = "seasons") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                    items(seasons, key = { it }) { n ->
                        val sel = n == activeSeason
                        FocusSurface(onClick = { season = n }, shape = RoundedCornerShape(20.dp), bg = if (sel) Ux.Cta else Ux.Surface, modifier = Modifier.height(40.dp).semantics { selected = sel }) { _ ->
                            Box(Modifier.height(40.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text(D.seasonLabel(n), color = if (sel) Ux.TextOnLight else Ux.Text2, fontFamily = Manrope, fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (shown.isEmpty()) item(key = "empty") { com.ultratv.tv.nativeapp.ui.detail.EpisodesEmptyState(loading, epError.takeIf { eps.isEmpty() }, vm::retryEpisodes) }
            else item(key = "dl-season") {
                com.ultratv.tv.nativeapp.ui.mobile.MobileSecondaryButton(dlStrings.downloadSeason, onClick = { dlVm.downloadSeason(series, shown, dlStrings) })
            }
            val epKeys = com.ultratv.tv.nativeapp.ui.common.uniqueKeys(shown) { "${it.season}:${it.episode}:${it.remoteId}" }
            itemsIndexed(shown, key = { i, _ -> epKeys[i] }) { _, ep ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EpisodeRow(ep, cleanEpisodeTitle(ep.title, series.name, series.title), series.backdrop ?: series.poster, progress[ep.remoteId], D, traktSeen = com.ultratv.tv.nativeapp.data.trakt.TraktLibrary.episodeKey(ep.season, ep.episode) in traktSeen, modifier = Modifier.weight(1f), onLongClick = { if (isStarted(progress[ep.remoteId])) episodeMenu = ep }) { vm.playEpisode(series.name, series.remoteId, series.providerId, ep, onReady = onPlayEpisode) }
                    com.ultratv.tv.nativeapp.ui.downloads.EpisodeDownloadButton(series, ep, downloads[ep.remoteId], dlVm)
                }
            }
        }
        if (twoPane) Box(Modifier.fillMaxSize().background(Ux.Bg)) {
            Row(Modifier.fillMaxSize()) {
                Column(Modifier.weight(0.38f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 64.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    PosterImage(series.poster, series.name, Modifier.width(180.dp).aspectRatio(2f / 3f), radius = 28)
                    info()
                }
                LazyColumn(Modifier.weight(0.62f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 8.dp, end = 24.dp, top = 24.dp, bottom = 24.dp)) { episodes() }
            }
            com.ultratv.tv.nativeapp.ui.mobile.MobileBackButton(onBack, Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 8.dp).testTag("dt-back"))
        } else Box(Modifier.fillMaxSize().background(Ux.Bg)) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
                item(key = "visual") {
                    Box(Modifier.fillMaxWidth().height(240.dp).offset(x = 0.dp)) {
                        Box(Modifier.fillMaxSize().background(Ux.Tone)) { com.ultratv.tv.nativeapp.ui.movies.DetailVisual(series.backdrop, series.poster, series.name) }
                        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(0.5f to androidx.compose.ui.graphics.Color.Transparent, 1f to Ux.Bg)))
                    }
                }
                item(key = "info") { Column(Modifier.offset(y = (-40).dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { info() } }
                episodes()
            }
            com.ultratv.tv.nativeapp.ui.mobile.MobileBackButton(onBack, Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 8.dp).windowInsetsPadding(androidx.compose.foundation.layout.WindowInsets.Companion.statusBars).testTag("dt-back"))
        }
        if (trailerOpen && trailerKey != null) com.ultratv.tv.nativeapp.ui.trailer.TrailerPlayer(trailerKey, tc.tidy(series.title), onClose = { trailerOpen = false })
        if (versionsPanel && versionsUi != null) com.ultratv.tv.nativeapp.ui.detail.VersionPanel(
            versionsUi, titleLine = tc.tidy(series.title), seriesNoun = true,
            onPick = { vm.selectVersion(it); versionsPanel = false }, onClose = { versionsPanel = false },
        )
        episodeMenuDialog()
        return
    }

    com.ultratv.tv.nativeapp.ui.detail.SeriesDetailTv(
        data = com.ultratv.tv.nativeapp.ui.detail.SeriesDetailData(
            series = series, episodes = eps, seasons = seasons, activeSeason = activeSeason, target = target, resuming = resuming,
            progress = progress, traktSeen = traktSeen, ratings = extRatings, trailerUrl = trailerUrl, downloads = downloads, loading = loading,
            episodesError = epError, logo = logo,
            episodeLine = remember(epLine, D.lang) { com.ultratv.tv.nativeapp.ui.detail.episodeLineText(D, epLine, System.currentTimeMillis()) },
            versions = versionsUi, favoriteRemoteId = vm.openedRemoteId,
        ),
        onSeason = { season = it },
        onPlayTarget = { target?.let { vm.playEpisode(series.name, series.remoteId, series.providerId, it, onReady = onPlayEpisode) } },
        onPlayEpisode = { vm.playEpisode(series.name, series.remoteId, series.providerId, it, onReady = onPlayEpisode) },
        onOpenPerson = onOpenPerson,
        dlVm = dlVm, dlStrings = dlStrings, onBack = onBack, onRetryEpisodes = vm::retryEpisodes, onSelectVersion = vm::selectVersion,
        // Épisode commencé : menu ; sinon l'appui long télécharge directement, comme avant.
        onLongPressEpisode = { ep -> if (isStarted(progress[ep.remoteId])) episodeMenu = ep else toggleDownload(ep) },
    )
    episodeMenuDialog()
}

/** Épisode commencé et pas terminé : il a une position où reprendre. */
private fun isStarted(h: com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity?): Boolean =
    h != null && com.ultratv.tv.nativeapp.ui.detail.isResuming(com.ultratv.tv.nativeapp.data.repo.resumeStartMs(h.positionMs, h.durationMs))

private enum class EpisodeAction { RESUME, FROM_START, DOWNLOAD }

@Composable
private fun EpisodeMenu(ep: EpisodeEntity, downloadLabel: String, onDismiss: () -> Unit, onPlay: (fromStart: Boolean) -> Unit, onDownload: () -> Unit) {
    val D = LocalDs.current
    val M = com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current
    com.ultratv.tv.nativeapp.ui.design.ChoiceDialog(
        D.episodeWord(ep.episode),
        listOf(EpisodeAction.RESUME to D.resumeEpisode(ep.season, ep.episode), EpisodeAction.FROM_START to M.fromStart, EpisodeAction.DOWNLOAD to downloadLabel),
        EpisodeAction.RESUME,
        onPick = { a ->
            onDismiss()
            when (a) {
                EpisodeAction.RESUME -> onPlay(false)
                EpisodeAction.FROM_START -> onPlay(true)
                EpisodeAction.DOWNLOAD -> onDownload()
            }
        },
        onDismiss = onDismiss,
    )
}

/**
 * Dernier épisode commencé et inachevé ; sans historique local, le suivant du dernier vu sur Trakt ([traktSeen],
 * « SxE ») ; à défaut le premier non vu ; à défaut le premier.
 */
fun resumeTarget(eps: List<EpisodeEntity>, watched: List<com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity>, traktSeen: Set<String> = emptySet()): EpisodeEntity? {
    if (eps.isEmpty()) return null
    val byRid = eps.associateBy { it.remoteId }
    watched.firstOrNull { it.positionMs > 0 && (it.durationMs == 0L || it.positionMs < it.durationMs - 60_000) }
        ?.let { byRid[it.remoteId] }?.let { return it }
    if (watched.isEmpty() && traktSeen.isNotEmpty()) {
        com.ultratv.tv.nativeapp.data.trakt.TraktUpNext.nextEpisode(traktSeen, eps.map { com.ultratv.tv.nativeapp.data.trakt.EpisodeRef(it.season, it.episode) })
            ?.let { n -> eps.firstOrNull { it.season == n.season && it.episode == n.episode } }?.let { return it }
    }
    val sorted = eps.sortedWith(compareBy({ it.season }, { it.episode }))
    val seen = watched.map { it.remoteId }.toSet()
    // Liste vide (épisodes encore en chargement) : rien à proposer — avant, `first()` plantait.
    return sorted.firstOrNull { it.remoteId !in seen } ?: sorted.firstOrNull()
}

/** Titre d'épisode lisible : retire le nom de la série et le marqueur SxxExx que beaucoup de sources y répètent. */
fun cleanEpisodeTitle(raw: String, seriesName: String, seriesTitle: String): String {
    // « <série> - S01E01 - <titre> » : ce qui suit le marqueur est le titre, même quand la source abrège le nom de la
    // série (« Daily Dose - S01E01 - … » pour « Daily Dose of Sunshine » laissait « Daily Dose -  - … »).
    SXXEXX.find(raw)?.let { m -> raw.substring(m.range.last + 1).trim('-', '–', '·', ':', ' ').takeIf { it.isNotEmpty() }?.let { return it } }
    var t = raw
    for (n in listOf(seriesName, seriesTitle)) if (n.isNotBlank()) t = t.replace(n, "", ignoreCase = true)
    t = t.replace(SXXEXX, "")
    return t.trim().trim('-', '–', '·', ':', ' ').trim()
}

@Composable
fun BackLink(label: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    FocusSurface(onClick = onBack, shape = RoundedCornerShape(22.design), bg = androidx.compose.ui.graphics.Color.Transparent, ringWidth = 4.design, focusedScale = 1f, modifier = modifier.height(48.design)) { f ->
        Row(Modifier.height(48.design).padding(horizontal = 12.design), verticalAlignment = Alignment.CenterVertically) {
            DIcon(Icons.Chevron, 20.design, if (f) Ux.TextOnLight else Ux.Text3, strokeWidth = 2.5f)
            Spacer(Modifier.width(8.design))
            Text(label, color = if (f) Ux.TextOnLight else Ux.Text3, fontFamily = Manrope, fontSize = 22.spx, maxLines = 1)
        }
    }
}

@Composable
private fun EpisodeRow(ep: EpisodeEntity, title: String, fallbackImage: String?, h: com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity?, D: com.ultratv.tv.nativeapp.i18n.DesignStrings, modifier: Modifier = Modifier, traktSeen: Boolean = false, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
    val dur = h?.durationMs ?: 0L
    val pos = h?.positionMs ?: 0L
    val done = dur > 0 && pos >= dur - 60_000
    val fraction = if (done) 1f else if (dur > 0) pos.toFloat() / dur else 0f
    val length = com.ultratv.tv.nativeapp.ui.movies.movieDuration(com.ultratv.tv.nativeapp.data.repo.TitleCleaner.presentable(ep.duration), D.hourShort.replace("%d", "").trim(), D.minShort.replace("%d", "").trim())
    val state = when {
        // Terminé ici, ou vu sur Trakt (sans progression locale) : même marque « vu ».
        done || (traktSeen && dur <= 0) -> D.watchedLabel
        dur > 0 && pos > 0 -> D.remainingMin(((dur - pos) / 60_000L).toInt().coerceAtLeast(1))
        else -> null
    }
    val meta = listOfNotNull(length, state).joinToString(" · ")
    FocusSurface(onClick = onClick, onLongClick = onLongClick, shape = RoundedCornerShape(20.design), bg = Ux.SurfaceDeep, ringWidth = 5.design, focusedScale = 1f, modifier = modifier.fillMaxWidth().height(150.design)) { f ->
        Row(Modifier.fillMaxSize().padding(horizontal = 20.design), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.design)) {
            Box(Modifier.width(240.design).aspectRatio(16f / 9f)) {
                ThumbImage(ep.image ?: fallbackImage, "", Modifier.fillMaxSize(), radius = 14)
                if (fraction > 0f) ProgressLine(fraction, Modifier.align(Alignment.BottomStart).fillMaxWidth(), heightPx = 6, track = androidx.compose.ui.graphics.Color(0x66000000))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.design)) {
                Text(if (title.isEmpty()) D.episodeWord(ep.episode) else "${D.episodeShort(ep.episode)} · $title", color = if (f) Ux.TextOnLight else Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 24.spx, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (meta.isNotEmpty()) Text(meta, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = 22.spx, maxLines = 1)
                ep.plot?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = if (f) Ux.OnFocus2 else Ux.Text3, fontFamily = Manrope, fontSize = 24.spx, lineHeight = 32.spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Créée une fois (et non à chaque ligne d'épisode composée). */
private val SXXEXX = Regex("\\bS\\d{1,2}\\s?E\\d{1,3}\\b", RegexOption.IGNORE_CASE)

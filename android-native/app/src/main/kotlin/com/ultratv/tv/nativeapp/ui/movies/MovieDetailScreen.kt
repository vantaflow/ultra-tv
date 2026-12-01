package com.ultratv.tv.nativeapp.ui.movies

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.data.db.MovieEntity
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.net.SyncErrorKind
import com.ultratv.tv.nativeapp.ui.common.LocalImageFailures
import com.ultratv.tv.nativeapp.ui.common.UiLog
import com.ultratv.tv.nativeapp.ui.common.rememberImageFailureTally
import com.ultratv.tv.nativeapp.ui.common.uiAttempt
import com.ultratv.tv.nativeapp.ui.detail.DetailLoad
import com.ultratv.tv.nativeapp.ui.detail.DetailLock
import com.ultratv.tv.nativeapp.ui.detail.LockedDetailGate
import com.ultratv.tv.nativeapp.ui.detail.detailLockOf
import kotlinx.coroutines.flow.first
import com.ultratv.tv.nativeapp.ui.detail.DetailStatePanel
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.trailerLabel
import com.ultratv.tv.nativeapp.i18n.typeMovie
import com.ultratv.tv.nativeapp.i18n.directorLabel
import com.ultratv.tv.nativeapp.i18n.similarTitles
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.launch
import com.ultratv.tv.nativeapp.i18n.traktWatched
import com.ultratv.tv.nativeapp.ui.common.FavoriteButton
import com.ultratv.tv.nativeapp.ui.common.RequestInitialFocus
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.series.BackLink
import com.ultratv.tv.nativeapp.ui.design.AvatarImage
import com.ultratv.tv.nativeapp.ui.design.BackdropImage
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.PosterImage
import com.ultratv.tv.nativeapp.ui.design.SectionTitle
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val playback: PlaybackContext,
    private val history: com.ultratv.tv.nativeapp.data.repo.HistoryRepository,
    private val tmdb: com.ultratv.tv.nativeapp.data.tmdb.TmdbRepository,
    private val trakt: com.ultratv.tv.nativeapp.data.trakt.TraktLibraryRepository,
    private val ratingsClient: com.ultratv.tv.nativeapp.data.tmdb.RatingsClient,
    private val fanart: com.ultratv.tv.nativeapp.data.extmeta.FanartRepository,
    private val profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
    private val titleVersions: com.ultratv.tv.nativeapp.data.versions.TitleVersions,
) : ViewModel() {

    /** Versions (copies) du film : toutes celles du groupe, la choisie en tête ; null tant qu'inconnues, une seule copie = rangée absente. */
    private val _versions = MutableStateFlow<com.ultratv.tv.nativeapp.data.versions.VersionSet?>(null)
    val versions: StateFlow<com.ultratv.tv.nativeapp.data.versions.VersionSet?> = _versions.asStateFlow()

    /** Copie d'où l'on vient (celle de la carte ouverte) : « Ma liste » reste attachée à elle, quelle que soit la version affichée. */
    @Volatile var openedRemoteId: String? = null; private set

    /**
     * Choix d'une version : retenu pour ce titre (profil courant), puis la fiche affiche cette copie (en-tête, reprise, détails) ;
     * « Regarder » lance alors cette copie. La progression reste attachée à la copie regardée.
     */
    fun selectVersion(remoteId: String) {
        val set = _versions.value ?: return
        val opt = set.options.firstOrNull { it.remoteId == remoteId } ?: return
        if (opt.remoteId == set.selected.remoteId) return
        val providerId = _m.value?.providerId ?: return
        titleVersions.choose("MOVIE", providerId, set.groupKey, opt.remoteId)
        _versions.value = set.copy(selected = opt)
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val e = uiAttempt("movie", "version") { catalog.movieById(opt.entityId) }.getOrNull() ?: return@launch
            _m.value = e
            loadRest(e)
        }
    }

    /**
     * Versions du titre ouvert : les copies du même groupe (jamais celles d'une catégorie verrouillée ou masquée, sauf la copie ouverte).
     * Renvoie la copie à AFFICHER : la version retenue pour ce titre, sinon celle commencée, sinon le représentant du groupe.
     */
    private suspend fun resolveShown(opened: MovieEntity): MovieEntity {
        val vs = uiAttempt("movie", "versions") {
            val hidden = kotlinx.coroutines.withTimeoutOrNull(3_000) { profiles.hiddenCategoryKeys.first() }
            val locked = catalog.lockedCategoryIds(opened.providerId, "MOVIE")
            titleVersions.forMovie(opened) { cat -> hidden != null && detailLockOf("MOVIE", opened.providerId, cat, locked, hidden, false) == DetailLock.NONE }
        }.getOrNull()
        _versions.value = vs
        val chosen = if (vs == null || vs.selected.entityId == opened.id) opened
            else uiAttempt("movie", "version") { catalog.movieById(vs.selected.entityId) }.getOrNull() ?: opened
        _m.value = chosen
        return chosen
    }

    /** Logo et fond Fanart.tv (par identifiant TMDB) ; null tant qu'inconnus, hors appairage ou sans clé côté Worker. */
    private val _fanart = MutableStateFlow<com.ultratv.tv.nativeapp.data.extmeta.FanartArt?>(null)
    val fanartArt: StateFlow<com.ultratv.tv.nativeapp.data.extmeta.FanartArt?> = _fanart.asStateFlow()

    /** Notes IMDb / Rotten Tomatoes (Worker → OMDb) ; null tant qu'inconnues. */
    private val _ratings = MutableStateFlow<com.ultratv.tv.nativeapp.data.tmdb.ExternalRatings?>(null)
    val ratings: StateFlow<com.ultratv.tv.nativeapp.data.tmdb.ExternalRatings?> = _ratings.asStateFlow()

    /** Position de reprise en ms (0 = jamais commencé). */
    private val _info = MutableStateFlow<com.ultratv.tv.nativeapp.data.db.VodInfoEntity?>(null)
    val info: StateFlow<com.ultratv.tv.nativeapp.data.db.VodInfoEntity?> = _info.asStateFlow()
    private val _infoLoading = MutableStateFlow(true)
    val infoLoading: StateFlow<Boolean> = _infoLoading.asStateFlow()

    /** Photos de la distribution (TMDB) : nom en minuscules → URL. Vide : initiales dans les bulles. */
    private val _photos = MutableStateFlow<Map<String, String>>(emptyMap())
    val photos: StateFlow<Map<String, String>> = _photos.asStateFlow()

    /** Titres proches (même genre, sinon même catégorie) déjà au catalogue : aucune requête réseau. */
    private val _similar = MutableStateFlow<List<MovieEntity>>(emptyList())
    val similar: StateFlow<List<MovieEntity>> = _similar.asStateFlow()

    private val _resume = MutableStateFlow(0L)
    val resumeMs: StateFlow<Long> = _resume.asStateFlow()

    /** « Lecture » repart du début : on efface la position mémorisée avant de lancer. */
    fun restart(m: MovieEntity, onReady: (url: String, title: String) -> Unit) {
        viewModelScope.launch {
            // Position non effacée (base indisponible) : la lecture part quand même du début, une ligne de journal.
            uiAttempt("movie", "depuis-le-debut") { history.remove(m.providerId, "MOVIE", m.remoteId) }
            _resume.value = 0L
            play(m, onReady)
        }
    }

    private val _m = MutableStateFlow<MovieEntity?>(null)
    val movie: StateFlow<MovieEntity?> = _m.asStateFlow()

    /** Film vu sur Trakt (historique du compte lié) : affiche la marque « Vu » sur la fiche. */
    val traktWatched: StateFlow<Boolean> = kotlinx.coroutines.flow.combine(_m, trakt.library) { m, lib -> m != null && lib.isMovieWatched(m.title, m.year) }
                .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), false)
    /** État de la fiche : chargement, prête, titre retiré du catalogue, ou lecture locale en échec (cause classée). */
    private val _load = MutableStateFlow<DetailLoad>(DetailLoad.Loading)
    val load: StateFlow<DetailLoad> = _load.asStateFlow()

    private var lastId = 0L
    private var loadJob: kotlinx.coroutines.Job? = null
    /** Copie ouverte (celle de la carte) : le verrou parental s'évalue sur elle, la version affichée peut en différer. */
    private var openedMovie: MovieEntity? = null

    /** Contrôle parental : tant que ce n'est pas [DetailLock.NONE], rien n'est chargé ni affiché (ni fond, ni affiche, ni synopsis). */
    private val _lock = MutableStateFlow(DetailLock.NONE)
    val lock: StateFlow<DetailLock> = _lock.asStateFlow()
    /** Déverrouillage valable pour la visite (cette instance) : gardé en mémoire, jamais persisté. */
    private var unlocked = false

    /** Code accepté : la fiche se charge. Sans effet sur une catégorie masquée par le profil. */
    fun unlock() {
        if (_lock.value != DetailLock.PIN) return
        unlocked = true
        _lock.value = DetailLock.NONE
        val movie = openedMovie ?: _m.value ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch { loadRest(resolveShown(movie)) }
    }

    /** Sources complémentaires déjà signalées pendant cette visite (une ligne de journal par source, jamais une par appel). */
    private val noted = java.util.Collections.synchronizedSet(HashSet<String>())

    /** Compléments de la fiche (TMDB, notes, Fanart) : sans eux la fiche reste telle quelle ; l'échec laisse une ligne par source. */
    private suspend inline fun <T> enrich(source: String, block: () -> T): T? =
        try {
            block()
        } catch (e: kotlin.coroutines.cancellation.CancellationException) {
            throw e
        } catch (t: Throwable) {
            if (noted.add(source)) UiLog.failure("movie", source, t)
            null
        }

    /** Relit le titre après un échec (bouton « Réessayer ») ou une synchro passée entre-temps. */
    fun retry() = load(lastId)

    fun load(id: Long) {
        // Retour du lecteur (même titre déjà affiché) : la fiche reste affichée pendant la relecture, sans silhouette ni focus perdu.
        val alreadyShown = id == lastId && _load.value == DetailLoad.Ready
        // Autre titre : le déverrouillage de la visite précédente ne s'applique pas.
        if (id != lastId) unlocked = false
        lastId = id
        noted.clear()
        if (!alreadyShown) _load.value = DetailLoad.Loading
        // Un chargement en cours (retour pressé trop tôt, « Réessayer » répété) est annulé : jamais deux chargements concurrents.
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val read = uiAttempt("movie", "chargement") { catalog.movieById(id) }
            val m = read.getOrNull()
            // Retour du lecteur : la copie affichée (version choisie) reste en place jusqu'à la relecture des versions, sans saut d'en-tête.
            if (!alreadyShown || m == null) _m.value = m
            openedMovie = m
            if (m != null) openedRemoteId = m.remoteId
            when {
                read.isFailure -> {
                    _resume.value = 0L; _infoLoading.value = false
                    _load.value = DetailLoad.Failed(SyncErrorKind.OTHER)
                    return@launch
                }
                m == null -> {
                    // Titre retiré de la source depuis l'accueil : jamais l'adresse ni l'identifiant de la source.
                    UiLog.emit("ui.movie", "introuvable id=$id")
                    _resume.value = 0L; _infoLoading.value = false
                    _load.value = DetailLoad.NotFound
                    return@launch
                }
            }
            val movie = m ?: return@launch
            // Verrou lu avant l'affichage : une lecture impossible laisse la fiche verrouillée (jamais ouverte par défaut).
            val lk = uiAttempt("movie", "verrou") {
                // Clés masquées illisibles dans le délai : on ne devine pas, la fiche reste verrouillée.
                val hiddenKeys = kotlinx.coroutines.withTimeoutOrNull(3_000) { profiles.detailBlockedCategoryKeys.first() } ?: return@uiAttempt DetailLock.PIN
                detailLockOf("MOVIE", movie.providerId, movie.categoryId, catalog.lockedCategoryIds(movie.providerId, "MOVIE"), hiddenKeys, unlocked)
            }.getOrDefault(if (unlocked) DetailLock.NONE else DetailLock.PIN)
            // Versions : seulement fiche non protégée (une copie verrouillée ou masquée ne dévoile jamais une autre copie à sa place).
            val shown = if (lk == DetailLock.NONE) resolveShown(movie) else movie
            _lock.value = lk
            _load.value = DetailLoad.Ready
            if (lk != DetailLock.NONE) return@launch
            loadRest(shown)
        }
    }

    /** Résumé, titres proches, détails de la source, puis compléments TMDB / notes / Fanart : seulement fiche non protégée. */
    private suspend fun loadRest(movie: MovieEntity): Unit = kotlinx.coroutines.coroutineScope {
        launch {
            _resume.value = uiAttempt("movie", "reprise") { history.resumePositionMs(movie.providerId, "MOVIE", movie.remoteId) }.getOrDefault(0L)
            // Jamais une autre copie du même titre (versions), ni deux copies d'un même titre proche.
            _similar.value = uiAttempt("movie", "similaires") { catalog.similarMovies(movie.providerId, movie.remoteId, 12)?.second }.getOrNull().orEmpty()
                .filter { movie.groupKey.isBlank() || it.groupKey != movie.groupKey }.distinctBy { it.groupKey.ifBlank { "#${it.id}" } }
        }
        // Détails (get_vod_info) en paresseux : cache Room d'abord, réseau seulement si périmé.
        _infoLoading.value = true
        val source = uiAttempt("movie", "details-source") { catalog.vodInfo(movie) }.getOrNull()
        _info.value = source
        _infoLoading.value = false
        // Fiche enrichie TMDB (désactivée si l'appareil n'est pas appairé) : comble ce que la source ne fournit pas.
        val t = enrich("tmdb") { tmdb.forMovie(movie, source?.tmdbId) }
        if (t?.tmdbId != null) {
            _info.value = com.ultratv.tv.nativeapp.data.tmdb.mergeVodInfo(source, movie, t)
            _m.value = com.ultratv.tv.nativeapp.data.tmdb.mergeMovie(movie, t)
            _photos.value = enrich("tmdb") { tmdb.castPhotos(com.ultratv.tv.nativeapp.data.tmdb.TmdbKind.MOVIE, t.tmdbId) } ?: emptyMap()
            _ratings.value = enrich("notes") { ratingsClient.forTmdb(com.ultratv.tv.nativeapp.data.tmdb.TmdbKind.MOVIE, t.tmdbId) }
            _fanart.value = enrich("logo") { fanart.movie(t.tmdbId, tmdb.langCode()) }
        }
    }

    /** Enregistre le contexte de lecture puis appelle [onReady] avec l'URL du film. */
    fun play(m: MovieEntity, onReady: (url: String, title: String) -> Unit) {
        playback.set(PlaybackContext.Item(
            providerId = m.providerId, kind = "MOVIE", remoteId = m.remoteId,
            title = m.name, poster = m.poster, streamUrl = m.streamUrl,
        ))
        onReady(m.streamUrl, m.name)
    }
}

@Composable
fun MovieDetailScreen(
    movieId: Long,
    onPlay: (url: String, title: String) -> Unit,
    onBack: () -> Unit = {},
    onOpenPerson: (String) -> Unit = {},
    onOpenMovie: (Long) -> Unit = {},
    vm: MovieDetailViewModel = hiltViewModel(),
) {
    // Images introuvables de la fiche : UNE ligne de journal à la sortie de l'écran (jamais une par image).
    val tally = rememberImageFailureTally("movie")
    androidx.compose.runtime.CompositionLocalProvider(LocalImageFailures provides tally) {
        MovieDetailBody(movieId, onPlay, onBack, onOpenPerson, onOpenMovie, vm)
    }
}

@OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun MovieDetailBody(
    movieId: Long,
    onPlay: (url: String, title: String) -> Unit,
    onBack: () -> Unit,
    onOpenPerson: (String) -> Unit,
    onOpenMovie: (Long) -> Unit,
    vm: MovieDetailViewModel,
) {
    val m by vm.movie.collectAsState()
    val resume by vm.resumeMs.collectAsState()
    val traktSeen by vm.traktWatched.collectAsState()
    LaunchedEffect(movieId) { vm.load(movieId) }

    val loadState by vm.load.collectAsState()
    val movie = m
    val S = LocalStrings.current
    val D = LocalDs.current
    // Chargement, titre retiré de la source, lecture locale en échec : un état dessiné avec son action (jamais « Chargement… » sans fin).
    if (movie == null || loadState != DetailLoad.Ready) {
        DetailStatePanel(loadState, onRetry = vm::retry, onBack = onBack)
        return
    }
    // Contrôle parental : catégorie verrouillée (code) ou masquée par le profil : ni fond, ni affiche, ni synopsis, ni requête d'image.
    val lock by vm.lock.collectAsState()
    if (lock != DetailLock.NONE) {
        LockedDetailGate(lock, com.ultratv.tv.nativeapp.data.repo.TitleCleaner.tidy(movie.title), onUnlocked = vm::unlock, onBack = onBack)
        return
    }
    // Lecture en ligne pendant un téléchargement : avertit si l'abonnement n'a qu'une connexion (rien si le film est téléchargé).
    val dlVm: com.ultratv.tv.nativeapp.ui.downloads.DownloadActionsViewModel = hiltViewModel()
    val dlStrings = com.ultratv.tv.nativeapp.ui.downloads.rememberDownloadStrings()
    val playOnline = onPlay
    val onPlay = withDownloadWarning(warn = { dlVm.warnBeforePlay(movie.providerId, "MOVIE", movie.remoteId, dlStrings) }, play = playOnline)
    val info by vm.info.collectAsState()
    val infoLoading by vm.infoLoading.collectAsState()
    val photos by vm.photos.collectAsState()
    val extRatings by vm.ratings.collectAsState()
    val T = com.ultratv.tv.nativeapp.data.repo.TitleCleaner
    val title = remember(movie.id) { T.tidy(movie.title) }
    val year = movie.year?.toString() ?: T.presentable(info?.releaseDate)?.take(4)?.takeIf { it.all(Char::isDigit) }
    val duration = movieDuration(T.presentable(info?.duration) ?: T.presentable(movie.duration), D.hourShort.replace("%d", "").trim(), D.minShort.replace("%d", "").trim())
    val genre = T.presentable(info?.genre) ?: T.presentable(movie.genre)
    val plot = T.presentable(info?.plot) ?: T.presentable(movie.plot)
    val rating = (info?.rating ?: movie.rating)?.takeIf { it > 0.0 && it <= 10.0 }
    val art by vm.fanartArt.collectAsState()
    // Fond Fanart.tv seulement si la fiche n'en a aucun (source ou TMDB).
    val backdrop = T.presentable(info?.backdrop) ?: T.presentable(movie.backdrop) ?: art?.background
    val quality = remember(movie.id) { T.clean(movie.name).quality }
    val langBadge = movie.lang.takeIf { it.isNotBlank() }?.uppercase()
    val seenBadge = if (traktSeen) "✓ " + D.traktWatched else null
    val people = remember(info, movie.id) {
        // Le champ réalisateur peut, lui aussi, lister plusieurs noms (« Ridley Scott, Ridley Scott ») : découpé comme la distribution.
        (T.presentable(info?.director).orEmpty().split(',') + (T.presentable(info?.cast) ?: T.presentable(movie.cast)).orEmpty().split(','))
            .map { it.trim() }
            .filter { it.isNotEmpty() && T.presentable(it) != null }.distinct().take(6)
    }
    val skeleton = infoLoading && info == null
    var versionsPanel by remember { mutableStateOf(false) }
    // Versions (copies) du film : la rangée n'existe que s'il y en a au moins deux ; l'en-tête suit la version choisie.
    val versionSet by vm.versions.collectAsState()
    val versionsUi = remember(versionSet, D.lang) {
        com.ultratv.tv.nativeapp.ui.detail.buildVersionsUi(versionSet, D, D.hourShort.replace("%d", "").trim(), D.minShort.replace("%d", "").trim())
    }
    // « Ma liste » reste attachée à la copie d'où l'on vient, quelle que soit la version affichée.
    val favId = vm.openedRemoteId ?: movie.remoteId

    if (com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current) {
        val M = com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current
        val fav: com.ultratv.tv.nativeapp.ui.common.FavoriteToggleViewModel = hiltViewModel()
        LaunchedEffect(favId) { fav.set("MOVIE", favId) }
        val isFav by fav.isFav.collectAsState()
        // Bande-annonce : clé YouTube de la source (ou TMDB), lue dans l'appli par le lecteur intégré.
        val trailerKey = T.presentable(info?.trailer)?.let(com.ultratv.tv.nativeapp.data.tmdb.TmdbTrailer::keyOf)
        var trailerOpen by remember { mutableStateOf(false) }
        com.ultratv.tv.nativeapp.ui.mobile.MobileDetailFrame(backdrop, movie.poster, title, onBack) {
            Text(title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 33.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (skeleton) Skeleton(Modifier.width(220.dp).height(18.dp))
            else com.ultratv.tv.nativeapp.ui.mobile.MetaRow(listOfNotNull(year, duration, genre) + com.ultratv.tv.nativeapp.data.tmdb.RatingsLogic.labels(extRatings, rating), listOfNotNull(quality, langBadge, seenBadge))
            com.ultratv.tv.nativeapp.ui.mobile.MobilePrimaryButton(S.play, { if (resume > 0) vm.restart(movie, onPlay) else vm.play(movie, onPlay) })
            if (resume > 0) com.ultratv.tv.nativeapp.ui.mobile.MobileSecondaryButton(D.resumeAt(formatClock(resume)), onClick = { vm.play(movie, onPlay) })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                com.ultratv.tv.nativeapp.ui.mobile.MobileActionTile(Icons.Heart, if (isFav) M.inMyList else M.myList, { fav.toggle() }, Modifier.weight(1f), active = isFav, fill = isFav)
                com.ultratv.tv.nativeapp.ui.downloads.MovieDownloadTile(movie, Modifier.weight(1f))
                if (trailerKey != null) com.ultratv.tv.nativeapp.ui.mobile.MobileActionTile(com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Trailer, D.trailerLabel, { trailerOpen = true }, Modifier.weight(1f))
            }
            // Trakt : watchlist, vu / non vu, note (rien si le compte n'est pas lié).
            com.ultratv.tv.nativeapp.ui.trakt.TraktMovieActionsMobile(movie)
            if (versionsUi != null) com.ultratv.tv.nativeapp.ui.detail.VersionGroup(versionsUi, onSelect = vm::selectVersion, onOpenAll = { versionsPanel = true }, chipMaxWidth = 240.dp)
            if (skeleton) { Skeleton(Modifier.fillMaxWidth().height(16.dp)); Skeleton(Modifier.fillMaxWidth().height(16.dp)); Skeleton(Modifier.width(200.dp).height(16.dp)) }
            else plot?.let { com.ultratv.tv.nativeapp.ui.mobile.ExpandableText(it) }
            if (people.isNotEmpty()) {
                Text(D.castTitle, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(top = 4.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(people) { name ->
                        Column(Modifier.width(60.dp).clickable { onOpenPerson(name) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AvatarImage(photos[name.lowercase()], name, Modifier.size(52.dp))
                            Text(name, color = Ux.Text2, fontFamily = Manrope, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        if (trailerOpen && trailerKey != null) com.ultratv.tv.nativeapp.ui.trailer.TrailerPlayer(trailerKey, title, onClose = { trailerOpen = false })
        if (versionsPanel && versionsUi != null) com.ultratv.tv.nativeapp.ui.detail.VersionPanel(
            versionsUi, titleLine = title, seriesNoun = false,
            onPick = { vm.selectVersion(it); versionsPanel = false }, onClose = { versionsPanel = false },
        )
        return
    }

    val similar by vm.similar.collectAsState()
    val playRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    // Clé = identité de la fiche (l'écran), pas la copie affichée : choisir une version ne rejoue pas le focus initial.
    RequestInitialFocus(playRequester, hasFocus = { focused }, key = movieId)
    val directors = remember(info) { T.presentable(info?.director).orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() && T.presentable(it) != null }.distinct().take(2) }
    val trailerKey = T.presentable(info?.trailer)?.let(com.ultratv.tv.nativeapp.data.tmdb.TmdbTrailer::keyOf)
    var trailerOpen by remember { mutableStateOf(false) }
    val MS = com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current
    // Reprise : barre et « reste » seulement si la durée du film est connue.
    val minutes = remember(info?.duration, movie.duration) { com.ultratv.tv.nativeapp.ui.detail.durationMinutes(T.presentable(info?.duration) ?: T.presentable(movie.duration)) }
    val progress = if (resume > 0 && minutes != null) (resume / (minutes * 60_000f)).coerceIn(0f, 1f) else 0f
    val progressLine = if (resume <= 0) null else listOfNotNull(
        D.resumeAt(formatClock(resume)),
        minutes?.let { mins -> ((mins * 60_000L - resume) / 60_000L).toInt().takeIf { it > 0 }?.let { D.remainingMin(it) } },
    ).joinToString(" · ")
    // La pastille de qualité suit la version choisie (lue aussi dans le nom de sa catégorie), sinon celle du nom de la copie.
    val shownQuality = versionsUi?.selected?.badge ?: quality
    val chips = remember(year, genre, shownQuality, langBadge, seenBadge) {
        listOfNotNull(year) + genre?.split(',', '/', '|', ';')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()?.take(3).orEmpty() + listOfNotNull(shownQuality, langBadge, seenBadge)
    }
    val ratingCells = buildList {
        (extRatings?.imdb ?: rating)?.let { add(com.ultratv.tv.nativeapp.ui.detail.RatingCell(String.format(java.util.Locale.ROOT, "%.1f", it), "IMDb")) }
        extRatings?.rt?.let { add(com.ultratv.tv.nativeapp.ui.detail.RatingCell("$it %", "Rotten Tomatoes")) }
        duration?.let { add(com.ultratv.tv.nativeapp.ui.detail.RatingCell(it, com.ultratv.tv.nativeapp.ui.detail.durationLabel(D))) }
    }
    val tvActions = movieTvActions(resume, play = { vm.play(movie, onPlay) }, restart = { vm.restart(movie, onPlay) })
    val model = com.ultratv.tv.nativeapp.ui.detail.MovieDetailTvModel(
        title = title, backdrop = backdrop, poster = movie.poster, chips = chips, ratings = ratingCells, synopsis = plot, skeleton = skeleton,
        primaryLabel = if (resume > 0) D.resumeAt(formatClock(resume)) else S.play,
        fromStartLabel = if (resume > 0) MS.fromStart else null,
        trailerLabel = D.trailerLabel, progress = progress, progressLine = progressLine,
        cast = people.map { n -> com.ultratv.tv.nativeapp.ui.detail.CastUi(n, if (n in directors) D.directorLabel else null, photos[n.lowercase()]) },
        castTitle = D.castTitle, backDescription = MS.a11yBack, logo = art?.logo,
        versions = versionsUi,
    )
    val similarSlot: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(16.design)) {
            SectionTitle(D.similarTitles, 28)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(20.design)) {
                val simKeys = com.ultratv.tv.nativeapp.ui.common.uniqueKeys(similar) { it.id }
                items(similar.size, key = { simKeys[it] }, contentType = { "similar" }) { si ->
                    val sm = similar[si]
                    com.ultratv.tv.nativeapp.ui.design.VodCard(T.tidy(sm.title), sm.poster, Modifier.width(170.design).testTag("dt-similar-${sm.id}"), year = sm.year) { onOpenMovie(sm.id) }
                }
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        com.ultratv.tv.nativeapp.ui.detail.MovieDetailTv(
            m = model,
            // Principal : « Reprendre à … » si le film est commencé, sinon « Regarder » (depuis le début).
            onPrimary = tvActions.onPrimary,
            onFromStart = tvActions.onFromStart,
            onTrailer = if (trailerKey != null) ({ trailerOpen = true }) else null,
            onBack = onBack, onOpenPerson = onOpenPerson,
            playRequester = playRequester, onPlayFocusChanged = { focused = it },
            favorite = { com.ultratv.tv.nativeapp.ui.detail.FavoriteIconButton("MOVIE", favId) },
            // Téléchargement hors ligne (file, pause, reprise, progression) puis Trakt (rien si le compte n'est pas lié).
            actionsExtra = { com.ultratv.tv.nativeapp.ui.downloads.MovieDownloadPill(movie) },
            afterActions = { com.ultratv.tv.nativeapp.ui.trakt.TraktMovieActions(movie) },
            below = if (similar.isNotEmpty()) similarSlot else null,
            onSelectVersion = vm::selectVersion,
        )
        // Bande-annonce : surcouche plein écran (rendue par-dessus l'écran, focus piégé, Retour revient à la fiche).
        if (trailerOpen && trailerKey != null) com.ultratv.tv.nativeapp.ui.trailer.TrailerPlayer(trailerKey, title, onClose = { trailerOpen = false })
    }
}

/**
 * Enveloppe [play] dans l'avertissement de téléchargement : lecture en ligne pendant un téléchargement, [warn] prévient
 * d'abord si l'abonnement n'a qu'une connexion, puis la lecture démarre avec les mêmes arguments.
 */
internal fun withDownloadWarning(warn: () -> Unit, play: (url: String, title: String) -> Unit): (String, String) -> Unit =
    { url, title -> warn(); play(url, title) }

/** Actions du film à la télécommande : principal et « Depuis le début ». */
internal class MovieTvActions(val onPrimary: () -> Unit, val onFromStart: () -> Unit)

/**
 * Film commencé ([resumeMs] > 0) : le bouton principal REPREND ([play], position gardée) et « Depuis le début » repart de
 * zéro ([restart], position effacée). Film jamais commencé : le principal ([restart]) lance depuis le début.
 */
internal fun movieTvActions(resumeMs: Long, play: () -> Unit, restart: () -> Unit) =
    MovieTvActions(onPrimary = { if (resumeMs > 0) play() else restart() }, onFromStart = restart)

/**
 * Visuel de fiche. Un fond PAYSAGE est recadré plein cadre ; mais certaines sources renvoient en `backdrop_path` une
 * image portrait (l'affiche) : on la détecte au chargement et on bascule sur l'affiche 2:3 nette dans son cadre,
 * sur un fond flou. Jamais d'affiche portrait agrandie en plein cadre.
 */
@Composable
fun DetailVisual(backdrop: String?, poster: String?, title: String) {
    var landscape by remember(backdrop) { mutableStateOf<Boolean?>(if (backdrop == null) false else null) }
    Box(Modifier.fillMaxSize()) {
        if (backdrop != null && landscape != false) {
            coil3.compose.AsyncImage(
                model = backdrop, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize(),
                onSuccess = { st -> val img = st.result.image; landscape = img.width.toFloat() / img.height.coerceAtLeast(1) >= 1.3f },
                onError = { landscape = false },
            )
        }
        if (landscape == false) {
            val art = poster ?: backdrop
            Box(Modifier.align(Alignment.CenterEnd).width(1100.design).fillMaxHeight()) {
                BlurredFill(art, Modifier.fillMaxSize())
                PosterImage(art, title, Modifier.align(Alignment.Center).padding(start = 220.design).height(760.design).aspectRatio(2f / 3f), radius = 22)
            }
        }
    }
}

/** Barre de remplissage de même taille que le contenu attendu : aucun saut de mise en page à l'arrivée des détails. */
@Composable
fun Skeleton(modifier: Modifier, circle: Boolean = false) {
    Box(modifier.clip(if (circle) androidx.compose.foundation.shape.CircleShape else RoundedCornerShape(8.design)).background(Ux.Surface))
}

/** Fond flou de l'image (API 31+, hors petites box) ; sinon simple aplat — le voile de lisibilité fait le reste. */
@Composable
fun BlurredFill(url: String?, modifier: Modifier) {
    val lowRam = com.ultratv.tv.nativeapp.ui.common.LocalLowRam.current
    if (url.isNullOrBlank() || lowRam || android.os.Build.VERSION.SDK_INT < 31) { Box(modifier.background(Ux.Surface)); return }
    coil3.compose.AsyncImage(
        model = url, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
        modifier = modifier.blur(48.design),
    )
}

/** « 01:52:00 » ou « 112 » (minutes) → « 1 h 52 » ; une valeur illisible est masquée. */
fun movieDuration(raw: String?, hUnit: String = "h", minUnit: String = "min"): String? {
    // Durée écrite en chiffres arabo-indiens par une ancienne version (synchro après une remise à zéro de la locale) : relue en 0-9.
    val t = com.ultratv.tv.nativeapp.i18n.LatinDigits.normalize(raw?.trim().orEmpty())
    if (t.isEmpty()) return null
    val mins = when {
        t.all { it.isDigit() } -> t.toIntOrNull()
        HMS.matches(t) -> t.split(':').let { it[0].toInt() * 60 + it[1].toInt() }
        else -> return t.takeIf { it.length <= 12 }
    } ?: return null
    if (mins <= 0) return null
    return if (mins >= 60) "${mins / 60} $hUnit ${String.format(java.util.Locale.ROOT, "%02d", mins % 60)}" else "$mins $minUnit"
}

/** h:mm:ss (ou m:ss sous l'heure) pour « Reprendre à … ». */
fun formatClock(ms: Long): String {
    val t = ms / 1000
    val h = t / 3600; val mi = (t % 3600) / 60; val se = t % 60
    return if (h > 0) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, mi, se) else String.format(java.util.Locale.ROOT, "%d:%02d", mi, se)
}

/** Créée une fois (movieDuration est appelée pour chaque ligne d'épisode). */
private val HMS = Regex("""\d{1,2}:\d{2}(:\d{2})?""")

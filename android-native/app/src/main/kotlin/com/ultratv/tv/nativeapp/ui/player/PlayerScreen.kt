package com.ultratv.tv.nativeapp.ui.player

import com.ultratv.tv.nativeapp.i18n.locale
import com.ultratv.tv.nativeapp.data.db.countLive
import androidx.compose.ui.draw.alpha
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Intent
import android.net.Uri
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.foundation.border
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import com.ultratv.tv.nativeapp.ui.common.bleedScreenEdges
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.adaptive.AdaptiveProfile
import com.ultratv.tv.nativeapp.adaptive.NetworkMonitor
import com.ultratv.tv.nativeapp.adaptive.PlaybackResolver
import com.ultratv.tv.nativeapp.adaptive.ResolvedPlayback
import com.ultratv.tv.nativeapp.data.db.ChannelDao
import com.ultratv.tv.nativeapp.data.db.streamProps
import com.ultratv.tv.nativeapp.data.db.EpgDao
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.prefs.UserPrefs
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.recording.RecordingRepository
import com.ultratv.tv.nativeapp.data.repo.HistoryRepository
import com.ultratv.tv.nativeapp.data.repo.LivePlaybackQueue
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.repo.TitleCleaner
import com.ultratv.tv.nativeapp.i18n.DesignStrings
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.replayTag
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.recConnectionBusy
import com.ultratv.tv.nativeapp.i18n.errNetworkHint
import com.ultratv.tv.nativeapp.i18n.errServerDown
import com.ultratv.tv.nativeapp.i18n.errServerDownHint
import com.ultratv.tv.nativeapp.i18n.errTooMany
import com.ultratv.tv.nativeapp.i18n.errTooManyHint
import com.ultratv.tv.nativeapp.i18n.errRejected
import com.ultratv.tv.nativeapp.i18n.errGenericHint
import com.ultratv.tv.nativeapp.i18n.errNotFoundHint
import com.ultratv.tv.nativeapp.i18n.errFormatHint
import com.ultratv.tv.nativeapp.i18n.errDecoder
import com.ultratv.tv.nativeapp.i18n.errDecoderHint
import com.ultratv.tv.nativeapp.i18n.errNoPicture
import com.ultratv.tv.nativeapp.i18n.handoffFailed
import com.ultratv.tv.nativeapp.i18n.handoffNoSource
import com.ultratv.tv.nativeapp.i18n.handoffSend
import com.ultratv.tv.nativeapp.i18n.handoffSent
import com.ultratv.tv.nativeapp.i18n.recNoSpace
import com.ultratv.tv.nativeapp.i18n.recNothing
import com.ultratv.tv.nativeapp.i18n.recScheduled
import com.ultratv.tv.nativeapp.i18n.remindSet
import com.ultratv.tv.nativeapp.ui.player.osd.OsdNextAction
import com.ultratv.tv.nativeapp.ui.player.osd.OsdNextInfo
import com.ultratv.tv.nativeapp.ui.player.osd.OsdRibbon
import com.ultratv.tv.nativeapp.ui.player.osd.OsdText
import com.ultratv.tv.nativeapp.ui.common.EpgClock
import com.ultratv.tv.nativeapp.ui.common.ModalFocusScope
import com.ultratv.tv.nativeapp.ui.common.Toaster
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.i18n.typeMovie
import com.ultratv.tv.nativeapp.ui.design.DIcon
import com.ultratv.tv.nativeapp.ui.mobile.lockOrientation
import com.ultratv.tv.nativeapp.ui.mobile.MobileControls
import com.ultratv.tv.nativeapp.ui.mobile.GestureHudView
import com.ultratv.tv.nativeapp.ui.mobile.enterPip
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.clickable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.aspectRatio
import com.ultratv.tv.nativeapp.ui.design.FocusSurface
import com.ultratv.tv.nativeapp.ui.design.LiveBadge
import com.ultratv.tv.nativeapp.ui.design.LogoBox
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PillButton
import com.ultratv.tv.nativeapp.ui.design.Sora
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.designT
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.player.engine.AspectMode
import com.ultratv.tv.nativeapp.ui.player.engine.BufferPreset
import com.ultratv.tv.nativeapp.ui.player.engine.ChannelPlaybackMemory
import com.ultratv.tv.nativeapp.ui.player.engine.Combo
import com.ultratv.tv.nativeapp.ui.player.engine.DecoderMode
import com.ultratv.tv.nativeapp.ui.player.engine.EngineKind
import com.ultratv.tv.nativeapp.ui.player.engine.Notice
import com.ultratv.tv.nativeapp.ui.player.engine.Phase
import com.ultratv.tv.nativeapp.ui.player.engine.PlayErrorKind
import com.ultratv.tv.nativeapp.ui.player.engine.PlaybackSession
import com.ultratv.tv.nativeapp.ui.player.engine.PrefsChannelPlaybackMemory
import com.ultratv.tv.nativeapp.ui.player.osd.LiveOsd
import com.ultratv.tv.nativeapp.ui.player.osd.LiveOsdFocus
import com.ultratv.tv.nativeapp.ui.player.osd.LiveOsdLogic
import com.ultratv.tv.nativeapp.ui.player.osd.LiveOsdState
import com.ultratv.tv.nativeapp.ui.player.osd.OsdActionId
import com.ultratv.tv.nativeapp.ui.player.osd.OsdActionInputs
import com.ultratv.tv.nativeapp.ui.player.osd.OsdActions
import com.ultratv.tv.nativeapp.ui.player.osd.OsdBadge
import com.ultratv.tv.nativeapp.ui.player.osd.OsdChannelInfo
import com.ultratv.tv.nativeapp.ui.player.osd.OsdDecision
import com.ultratv.tv.nativeapp.ui.player.osd.OsdKey
import com.ultratv.tv.nativeapp.ui.player.osd.OsdModel
import com.ultratv.tv.nativeapp.ui.player.osd.OsdProgress
import com.ultratv.tv.nativeapp.ui.player.osd.OsdRecent
import com.ultratv.tv.nativeapp.ui.player.osd.OsdStage
import com.ultratv.tv.nativeapp.ui.player.osd.liveOsdStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val playback: PlaybackContext,
    private val history: HistoryRepository,
    private val zapQueue: LivePlaybackQueue,
    private val provider: ProviderRepository,
    private val epgDao: EpgDao,
    private val recordings: RecordingRepository,
    private val limits: com.ultratv.tv.nativeapp.data.prefs.ProviderLimitsStore,
    private val prefs: UserPreferencesStore,
    private val channelDao: ChannelDao,
    private val profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
    private val channelOrder: com.ultratv.tv.nativeapp.data.repo.ChannelOrderRepository,
    private val adaptive: AdaptiveProfile,
    private val categoryManager: com.ultratv.tv.nativeapp.data.repo.CategoryManager,
    private val catalogRepo: com.ultratv.tv.nativeapp.data.repo.CatalogRepository,
    private val episodeDao: com.ultratv.tv.nativeapp.data.db.EpisodeDao,
    private val trakt: com.ultratv.tv.nativeapp.data.trakt.TraktScrobbler,
    private val skips: com.ultratv.tv.nativeapp.data.skip.SkipSegmentsRepository,
    val memory: PrefsChannelPlaybackMemory,
    val network: NetworkMonitor,
    val remoteBus: com.ultratv.tv.nativeapp.data.remote.RemoteBus,
    val guard: com.ultratv.tv.nativeapp.data.parental.ParentalGuard,
    val screenTime: com.ultratv.tv.nativeapp.data.screentime.ScreenTimeController,
    private val movieDao: com.ultratv.tv.nativeapp.data.db.MovieDao,
    private val vodInfoDao: com.ultratv.tv.nativeapp.data.db.VodInfoDao,
    private val reminders: com.ultratv.tv.nativeapp.data.reminders.RemindersScheduler,
    private val recScheduler: com.ultratv.tv.nativeapp.data.recording.RecordingScheduler,
    private val handoffSender: com.ultratv.tv.nativeapp.data.config.HandoffSender,
    private val mediaServer: com.ultratv.tv.nativeapp.data.mediaserver.MediaServerClient,
) : ViewModel() {

    /**
     * Rapport de lecture vers le serveur Jellyfin / Emby de l'élément en cours (reprise « Continuer à regarder » côté serveur).
     * Sans effet pour toute autre source ; jamais bloquant ni fatal.
     */
    private fun mediaReport(kind: com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.Report, positionMs: Long, paused: Boolean) {
        val c = playback.current.value ?: return
        if (c.kind == "LIVE" || !com.ultratv.tv.nativeapp.data.mediaserver.MediaLink.isMedia(c.streamUrl)) return
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            val p = provider.byId(c.providerId)?.takeIf { com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.isMediaKind(it.kind) } ?: return@launch
            mediaServer.report(p, kind, c.remoteId, positionMs, paused)
        }
    }

    /** « Envoyer vers… » : autres appareils du compte (liste reçue avec la dernière synchro). */
    fun handoffDevices(): List<com.ultratv.tv.nativeapp.data.config.CloudDevice> = handoffSender.otherDevices()

    /** Dépose la demande pour l'autre appareil (référence + position, jamais d'URL ni d'identifiants). */
    fun sendHandoff(to: com.ultratv.tv.nativeapp.data.config.CloudDevice, positionMs: Long, onDone: (com.ultratv.tv.nativeapp.data.config.HandoffSend) -> Unit) {
        viewModelScope.launch {
            val item = playback.current.value
            onDone(if (item == null) com.ultratv.tv.nativeapp.data.config.HandoffSend.Failed else handoffSender.send(to, item, positionMs))
        }
    }

    /** Chaîne regardée (base), pour les actions sur le programme suivant de l'OSD. */
    private suspend fun currentChannel(): com.ultratv.tv.nativeapp.data.db.ChannelEntity? {
        val item = playback.current.value?.takeIf { it.kind == "LIVE" } ?: return null
        return channelDao.byRemoteId(item.providerId, item.remoteId)
    }

    /** « Me rappeler » du programme suivant (même rappel que le Guide). [onDone] : vrai si le rappel est posé. */
    fun remindProgramme(prog: EpgEntity, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ch = currentChannel()
            if (ch != null) reminders.add(
                com.ultratv.tv.nativeapp.data.reminders.ReminderEntity(
                    providerId = ch.providerId, channelRemoteId = ch.remoteId, channelName = ch.name,
                    programmeTitle = prog.title, startMs = prog.startMs, endMs = prog.endMs,
                ),
            )
            onDone(ch != null)
        }
    }

    /** « Enregistrer » le programme suivant (même programmation que le Guide, sans la série entière). */
    fun recordProgramme(prog: EpgEntity, onResult: (com.ultratv.tv.nativeapp.data.recording.ScheduleResult) -> Unit) {
        viewModelScope.launch {
            val ch = currentChannel() ?: return@launch
            onResult(recScheduler.schedule(ch, prog, false))
        }
    }

    val prefsFlow: Flow<UserPrefs> = prefs.flow
    suspend fun playbackPrefs(): UserPrefs = prefs.flow.first()

    /** Réglages EFFECTIFS : les choix manuels de l'utilisateur l'emportent sur l'automatique. */
    fun resolved(p: UserPrefs): ResolvedPlayback = PlaybackResolver.resolve(adaptive.state.value.auto, p, adaptive.heapClassMb)
    val adaptiveState get() = adaptive.state

    val current: StateFlow<PlaybackContext.Item?> = playback.current

    /**
     * Chaîne du direct qui exige le code parental à l'OUVERTURE du lecteur (null = lecture libre) : chaîne verrouillée ou
     * rangée dans une catégorie verrouillée, quelle que soit l'entrée (Guide, recherche, accueil, lien profond, rappel).
     * Code déjà saisi par l'écran de départ : non redemandé (voir ParentalUnlocks).
     */
    suspend fun lockedAtOpen(url: String): com.ultratv.tv.nativeapp.data.db.ChannelEntity? {
        val it = playback.current.value ?: return null
        if (it.kind != "LIVE" || it.streamUrl != url) return null
        val c = channelDao.byRemoteId(it.providerId, it.remoteId) ?: return null
        return if (guard.admit(c)) null else c
    }

    /**
     * Programme en cours de la chaîne regardée (guide). Relu à la FIN du programme (borné 15 s – 2 min), pas toutes les
     * 20 s. Sans guide : programme court du fournisseur demandé 2 s après le zap, pas pendant l'ouverture du flux.
     */
    val nowProgramme: StateFlow<EpgEntity?> = playback.current.flatMapLatest { item ->
        if (item == null || item.kind != "LIVE") flowOf(null)
        else flow<EpgEntity?> {
            var first = true
            while (true) {
                val ch = channelDao.byRemoteId(item.providerId, item.remoteId)
                val now = System.currentTimeMillis()
                var cur = ch?.let { epgDao.rangeForChannels(listOf(it.id), now, now + 1).firstOrNull { p -> p.startMs <= now && p.endMs > now } }
                if (cur == null && ch != null) {
                    if (first) { emit(null); delay(2_000) }
                    // Pas de guide pour cette chaîne : programme court du fournisseur (limité, voir ensureShortEpg).
                    if (catalogRepo.ensureShortEpg(listOf(ch.id))) {
                        val t = System.currentTimeMillis()
                        cur = epgDao.rangeForChannels(listOf(ch.id), t, t + 1).firstOrNull { p -> p.startMs <= t && p.endMs > t }
                    }
                }
                first = false
                emit(cur)
                delay(((cur?.endMs ?: 0L) - System.currentTimeMillis() + 1_000).coerceIn(15_000L, 120_000L))
            }
        }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Enregistre le direct jusqu'à la fin du programme en cours (+ 10 min de marge, 15 min au moins, 6 h au plus) ; sans guide,
     * 4 h. Auparavant : 120 min fixes, quel que soit le programme. L'enregistrement s'arrête aussi depuis Enregistrements.
     */
    fun recordLive(minutes: Int, toast: String, singleConnectionWarning: String) {
        val c = playback.current.value ?: return
        if (c.kind != "LIVE") return
        viewModelScope.launch {
            recordings.enqueue(c.providerId, "LIVE", c.remoteId, c.title, c.streamUrl, minutes)
            // Abonnement à une seule connexion (réglage de la source) : l'enregistrement en ouvre une seconde pendant la lecture.
            if (limits.maxConnections(c.providerId) <= 1) Toaster.show("$toast\n$singleConnectionWarning") else Toaster.ok(toast)
        }
    }

    /** Options proposées avant d'enregistrer (fin du programme en cours si le guide la connaît). */
    internal fun recordOptions(): List<LiveRecordOption> = liveRecordOptions(System.currentTimeMillis(), nowProgramme.value?.endMs)

    /**
     * La chaîne regardée est-elle dans les favoris du profil ? Même clé que la liste du Direct
     * (`LiveViewModel.toggleFavorite`) : fournisseur de la chaîne, genre « LIVE », identifiant distant.
     */
    val isFavoriteNow: StateFlow<Boolean> = playback.current.flatMapLatest { item ->
        if (item == null || item.kind != "LIVE") flowOf(false) else catalogRepo.isFavorite(item.providerId, "LIVE", item.remoteId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Ajoute la chaîne regardée aux favoris, ou l'en retire (bouton de l'OSD du Direct). */
    fun toggleFavorite() {
        val c = playback.current.value ?: return
        if (c.kind != "LIVE") return
        viewModelScope.launch {
            val on = catalogRepo.isFavorite(c.providerId, "LIVE", c.remoteId).first()
            catalogRepo.setFavorite(c.providerId, "LIVE", c.remoteId, !on)
        }
    }

    private fun setLive(target: com.ultratv.tv.nativeapp.data.db.ChannelEntity, url: String) {
        playback.set(PlaybackContext.Item(
            providerId = target.providerId, kind = "LIVE", remoteId = target.remoteId, title = target.title, poster = target.logo, streamUrl = url,
            badge = TitleCleaner.prefixBadge(target.name, TitleCleaner.clean(target.name, live = true).title),
        ))
    }

    /** Chaîne suivante / précédente de la file de zapping (live) ; renvoie la nouvelle URL ou null. */
    // Chaîne verrouillée : la file ne bouge pas, la fenêtre de code s'affiche (guard.pending) ; null jusqu'à l'accord.
    suspend fun zap(forward: Boolean): String? {
        val target = zapQueue.peek(forward) ?: return null
        return guard.request(target) {
            com.ultratv.tv.nativeapp.ui.player.zap.ZapTune.onZap(android.os.SystemClock.uptimeMillis())
            zapQueue.moveTo(target); setLive(target, target.streamUrl); target.streamUrl
        }
    }

    /** Programme qui suit le programme en cours de la chaîne regardée (« Ensuite »). Relu avec le programme en cours. */
    val nextProgramme: StateFlow<EpgEntity?> = kotlinx.coroutines.flow.combine(playback.current, nowProgramme) { i, n -> i to n }
        .distinctUntilChanged()
        .flatMapLatest { (item, now) ->
            flow<EpgEntity?> {
                if (item == null || item.kind != "LIVE") { emit(null); return@flow }
                val ch = channelDao.byRemoteId(item.providerId, item.remoteId)
                emit(ch?.let { upcomingFor(it.id, 1, now).firstOrNull() })
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Programmes autour de maintenant (3 h avant, 6 h après) de la chaîne regardée : alimente le ruban de la soirée de l'OSD.
     * Relu avec le programme en cours (un changement de programme redessine le ruban) ; vide sans guide.
     */
    val schedule: StateFlow<List<EpgEntity>> = kotlinx.coroutines.flow.combine(playback.current, nowProgramme) { i, n -> i to n }
        .distinctUntilChanged()
        .flatMapLatest { (item, _) ->
            flow<List<EpgEntity>> {
                if (item == null || item.kind != "LIVE") { emit(emptyList()); return@flow }
                val ch = channelDao.byRemoteId(item.providerId, item.remoteId)
                val t = System.currentTimeMillis()
                emit(if (ch == null) emptyList() else epgDao.rangeForChannels(listOf(ch.id), t - 3 * 60 * 60_000L, t + 6 * 60 * 60_000L))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private suspend fun upcomingFor(channelId: Long, count: Int, now: EpgEntity?): List<EpgEntity> {
        val t = System.currentTimeMillis()
        return ProgrammeInfo.after(epgDao.rangeForChannels(listOf(channelId), t - 60_000, t + 12 * 60 * 60_000), now, t, count)
    }

    /** Fiche « programme » du Direct : les [count] programmes suivants de la chaîne regardée. */
    suspend fun upcoming(count: Int): List<EpgEntity> {
        val item = playback.current.value?.takeIf { it.kind == "LIVE" } ?: return emptyList()
        val ch = channelDao.byRemoteId(item.providerId, item.remoteId) ?: return emptyList()
        return upcomingFor(ch.id, count, nowProgramme.value)
    }

    /** Fiche « programme » VOD : année, résumé, genre du film / de l'épisode en cours, depuis la base locale. */
    suspend fun vodFacts(): VodFacts? {
        val c = playback.current.value ?: return null
        return when (c.kind) {
            "MOVIE" -> {
                val m = movieDao.byRemoteId(c.providerId, c.remoteId)
                val info = vodInfoDao.get(c.providerId, c.remoteId)
                VodFacts(m?.year ?: ProgrammeInfo.yearOf(info?.releaseDate), info?.plot?.takeIf { it.isNotBlank() } ?: m?.plot, info?.genre ?: m?.genre)
            }
            "EPISODE" -> episodeDao.byRemoteId(c.providerId, c.remoteId)?.let { VodFacts(null, it.plot, null) }
            else -> null
        }
    }

    data class DrawerEntry(
        val channel: com.ultratv.tv.nativeapp.data.db.ChannelEntity,
        val now: EpgEntity?, val next: EpgEntity?, val isCurrent: Boolean,
    )

    private suspend fun entriesFor(all: List<com.ultratv.tv.nativeapp.data.db.ChannelEntity>, currentId: Long?): List<DrawerEntry> {
        // Une chaîne une seule fois : son identifiant sert de clé à la liste du tiroir (doublon = plantage).
        val channels = all.distinctBy { it.id }
        val now = System.currentTimeMillis()
        val rows = channels.map { it.id }.chunked(500).flatMap { epgDao.rangeForChannels(it, now - 30 * 60_000, now + 4 * 60 * 60_000) }.groupBy { it.channelId }
        return channels.map { c ->
            val list = rows[c.id].orEmpty()
            DrawerEntry(c, list.firstOrNull { it.startMs <= now && it.endMs > now }, list.firstOrNull { it.startMs > now }, c.id == currentId)
        }
    }

    /** File de zapping courante (la liste que l'utilisateur parcourait avant d'ouvrir le lecteur). */
    // Recalculée quand la LISTE change, pas à chaque zap (seule la position bouge alors) : la chaîne en cours est
    // marquée dans `queue` d'après la lecture. Avant : jusqu'à 400 chaînes + leur guide relus en base à chaque appui.
    private val queueEntries: StateFlow<List<DrawerEntry>> = zapQueue.state.map { it?.channels.orEmpty() }
        .distinctUntilChanged { a, b -> a.size == b.size && a.map { it.id } == b.map { it.id } }
        // Programmes relus chaque minute : la liste reste abonnée pendant la lecture, ils ne doivent pas rester figés.
        .flatMapLatest { list -> flow { while (true) { emit(entriesFor(list, null)); delay(60_000) } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Catégorie parcourue dans le tiroir (null = la file de zapping courante). */
    private val browsedCategory = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val browsedEntries = kotlinx.coroutines.flow.MutableStateFlow<List<DrawerEntry>?>(null)

    /** Programmes obtenus par le secours « programme court » (guide complet absent), par chaîne. */
    private val shortProgrammes = kotlinx.coroutines.flow.MutableStateFlow<Map<Long, Pair<EpgEntity?, EpgEntity?>>>(emptyMap())

    val queue: StateFlow<List<DrawerEntry>> = kotlinx.coroutines.flow.combine(queueEntries, browsedEntries, playback.current, shortProgrammes) { q, b, cur, sp ->
        val base = (b ?: q).map { it.copy(isCurrent = it.channel.remoteId == cur?.remoteId) }
        if (sp.isEmpty()) base else base.map { e -> if (e.now == null) sp[e.channel.id]?.let { (n, x) -> e.copy(now = n, next = x) } ?: e else e }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Catégories LIVE actives (colonne de gauche du tiroir). */
    val categories: StateFlow<List<com.ultratv.tv.nativeapp.data.repo.CategoryRow>> = playback.current.flatMapLatest { item ->
        // Seulement les catégories ACTIVES : une catégorie désactivée n'a plus de chaînes (liste vide si on la choisit).
        if (item == null) flowOf(emptyList()) else categoryManager.observe(item.providerId, "LIVE", "").map { rows -> rows.filter { it.enabled } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeCategory: StateFlow<String?> = browsedCategory

    /** Tiroir : complète les lignes sans programme (chaînes visibles ou focalisée) via le programme court du fournisseur. */
    fun fillProgrammes(channels: List<com.ultratv.tv.nativeapp.data.db.ChannelEntity>) {
        if (channels.isEmpty()) return
        viewModelScope.launch {
            if (!catalogRepo.ensureShortEpg(channels.map { it.id })) return@launch
            val got = entriesFor(channels, null).filter { it.now != null || it.next != null }
            if (got.isNotEmpty()) shortProgrammes.value = shortProgrammes.value + got.associate { it.channel.id to (it.now to it.next) }
        }
    }

    /** Charge les chaînes d'une catégorie dans le tiroir (sans zapper), après un court anti-rebond (voir [DebouncedBrowser]). */
    fun browse(categoryId: String) {
        if (playback.current.value == null) return
        browser.request(categoryId)
    }

    /** Catégorie demandée (focalisée) dont la liste n'est pas encore arrivée ; null = la liste affichée est à jour. */
    val pendingCategory: StateFlow<String?> get() = browser.pending

    private val browser = DebouncedBrowser(viewModelScope) { id -> loadCategory(id) }

    /** Liste des chaînes d'une catégorie du tiroir : « Toutes les chaînes » (ordre du Direct), Favoris, ou une catégorie. */
    private suspend fun loadCategory(categoryId: String) {
        val cur = playback.current.value ?: return
        val pid = cur.providerId
        val channels = when (categoryId) {
            com.ultratv.tv.nativeapp.ui.live.CATEGORY_FAVORITES -> channelOrder.favorites(pid)
            com.ultratv.tv.nativeapp.ui.live.CATEGORY_ALL -> {
                // Fenêtre centrée sur la chaîne en cours (comme le zapping depuis « Tout » dans le Direct).
                val c = channelDao.byRemoteId(pid, cur.remoteId)
                when {
                    channelOrder.sortNow().active -> channelOrder.allWindow(pid, c, 401)
                    c != null && c.catRank > 0 -> com.ultratv.tv.nativeapp.data.repo.LiveAllPagingSource.window(channelDao, c)
                    c != null -> {
                        // Repli (ordre pas encore précalculé) : même ordre, calculé par jointure.
                        val rank = channelDao.rankAllLegacy(pid, c.id)
                        channelDao.windowAllLegacy(pid, 401, (rank - 200).coerceAtLeast(0))
                    }
                    else -> channelDao.windowAllLegacy(pid, 401, 0)
                }
            }
            else -> channelOrder.categoryWindow(pid, categoryId, null, 300)
        }.filter { !it.junk && !it.isSeparator }
        val entries = entriesFor(channels, null)
        if (browser.pending.value != categoryId) return   // tiroir refermé ou autre catégorie demandée entre-temps
        // Liste et catégorie changent ensemble : le titre ne passe pas à la nouvelle catégorie avec l'ancienne liste.
        browsedEntries.value = entries
        browsedCategory.value = categoryId
    }

    /** Totaux « Toutes les chaînes » et Favoris (colonne des catégories) ; relus à chaque ouverture du tiroir. */
    data class DrawerTotals(val all: Int? = null, val favorites: Int = 0)
    private val _totals = kotlinx.coroutines.flow.MutableStateFlow(DrawerTotals())
    val drawerTotals: StateFlow<DrawerTotals> = _totals

    fun refreshDrawerTotals() {
        val pid = playback.current.value?.providerId ?: return
        viewModelScope.launch {
            _totals.value = DrawerTotals(
                all = runCatching { channelDao.countLive(pid) }.getOrNull(),
                favorites = runCatching { channelDao.countFavorites(pid, profiles.currentIdNow) }.getOrDefault(0),
            )
        }
    }

    fun resetBrowse() { browser.reset(); browsedCategory.value = null; browsedEntries.value = null }

    suspend fun zapTo(channel: com.ultratv.tv.nativeapp.data.db.ChannelEntity): String? {
        val browsed = browsedEntries.value
        if (browsed == null) {
            val s = zapQueue.state.value ?: return null
            if (s.channels.none { it.id == channel.id }) return null
        }
        // La file ne change qu'après l'accord du code parental (chaîne verrouillée).
        return guard.request(channel) {
            if (browsed != null) zapQueue.set(browsed.map { it.channel }, channel)   // autre catégorie : la file devient cette catégorie
            else zapQueue.state.value?.let { zapQueue.set(it.channels, channel) }
            val resolved = channel.streamUrl
            setLive(channel, resolved)
            resolved
        }
    }

    /**
     * Zappe vers une chaîne de l'historique du profil (rangée « Chaînes récentes » de l'OSD). Dans la file en cours : [zapTo].
     * Sinon la file devient la catégorie de la chaîne (comme le choix d'une catégorie dans la liste) ; le code parental est
     * demandé de la même façon (ParentalGuard) pour une chaîne verrouillée.
     */
    suspend fun zapToRecent(channel: com.ultratv.tv.nativeapp.data.db.ChannelEntity): String? {
        val inQueue = zapQueue.state.value?.channels?.any { it.id == channel.id } == true
        if (inQueue && browsedEntries.value == null) return zapTo(channel)
        val inCategory = channel.categoryId?.let { channelOrder.categoryWindow(channel.providerId, it, null, 300) }.orEmpty()
        val list = if (inCategory.any { it.id == channel.id }) inCategory else listOf(channel) + inCategory
        return guard.request(channel) { zapQueue.set(list, channel); setLive(channel, channel.streamUrl); channel.streamUrl }
    }

    /** Toutes les qualités de la chaîne en cours (elle comprise) ; vide s'il n'y en a qu'une ou hors direct. */
    suspend fun liveVariants(): List<com.ultratv.tv.nativeapp.data.db.ChannelEntity> {
        val cur = currentLiveChannel() ?: return emptyList()
        return channelDao.variantsOf(cur.providerId, cur.title, cur.lang).takeIf { it.size > 1 }.orEmpty()
    }

    private fun currentLiveChannel(): com.ultratv.tv.nativeapp.data.db.ChannelEntity? {
        val c = playback.current.value?.takeIf { it.kind == "LIVE" } ?: return null
        return zapQueue.state.value?.channels?.firstOrNull { it.remoteId == c.remoteId && it.providerId == c.providerId }
    }

    /** Change de qualité sans quitter le lecteur : la file de zapping reste la même, la nouvelle qualité y prend la place de l'ancienne. */
    suspend fun switchVariant(picked: com.ultratv.tv.nativeapp.data.db.ChannelEntity): String? {
        val cur = currentLiveChannel() ?: return null
        // Même chaîne pour l'utilisateur : elle garde son numéro et sa catégorie (une version d'une autre catégorie passait de 8 à 104).
        val channel = picked.copy(num = cur.num, seq = cur.seq, categoryId = cur.categoryId)
        val queue = zapQueue.state.value?.channels.orEmpty()
        val list = if (queue.any { it.id == channel.id }) queue.map { if (it.id == channel.id) channel else it } else queue.map { if (it.id == cur.id) channel else it }
        return guard.request(channel) { zapQueue.set(list, channel); setLive(channel, channel.streamUrl); channel.streamUrl }
    }

    /** Épisode suivant (saison suivante comprise) devenu l'élément courant ; null en fin de série ou hors épisode. */
    suspend fun nextEpisode(): PlaybackContext.Item? = stepEpisode(1)

    /** Épisode précédent (saison précédente comprise) devenu l'élément courant ; null au premier épisode ou hors épisode. */
    suspend fun previousEpisode(): PlaybackContext.Item? = stepEpisode(-1)

    /** (un épisode précède, un épisode suit) l'épisode en cours, sans changer l'élément courant. */
    suspend fun episodeNeighbors(): Pair<Boolean, Boolean> {
        val c = playback.current.value ?: return false to false
        if (c.kind != "EPISODE") return false to false
        val cur = episodeDao.byRemoteId(c.providerId, c.remoteId) ?: return false to false
        val all = episodeDao.observeForSeries(cur.seriesId).first()
        val i = all.indexOfFirst { it.id == cur.id }
        return (i > 0) to (i >= 0 && i + 1 < all.size)
    }

    private suspend fun stepEpisode(delta: Int): PlaybackContext.Item? {
        val c = playback.current.value ?: return null
        if (c.kind != "EPISODE") return null
        val cur = episodeDao.byRemoteId(c.providerId, c.remoteId) ?: return null
        val all = episodeDao.observeForSeries(cur.seriesId).first()
        val at = all.indexOfFirst { it.id == cur.id }
        if (at < 0) return null
        val nx = all.getOrNull(at + delta) ?: return null
        val tag = "S${"%02d".format(java.util.Locale.ROOT, nx.season)}E${"%02d".format(java.util.Locale.ROOT, nx.episode)}"
        val series = c.title.substringBefore(" · ")
        val epTitle = com.ultratv.tv.nativeapp.ui.series.cleanEpisodeTitle(nx.title, series, series)
        val item = c.copy(remoteId = nx.remoteId, title = listOf(series, tag, epTitle).filter { it.isNotBlank() }.joinToString(" · "), streamUrl = nx.streamUrl, poster = nx.image ?: c.poster)
        playback.set(item)
        return item
    }

    /** Passages à sauter (intro, rappel, générique) de l'élément en cours ; vide hors film / épisode ou si inconnu. */
    suspend fun skipSegments(durationMs: Long): List<com.ultratv.tv.nativeapp.data.skip.SkipSegment> {
        val c = playback.current.value ?: return emptyList()
        return skips.forItem(c, durationMs)
    }

    /** Un épisode suit-il l'épisode en cours (saison suivante comprise) ? Sans changer l'élément courant. */
    suspend fun hasNextEpisode(): Boolean {
        val c = playback.current.value ?: return false
        if (c.kind != "EPISODE") return false
        val cur = episodeDao.byRemoteId(c.providerId, c.remoteId) ?: return false
        val all = episodeDao.observeForSeries(cur.seriesId).first()
        val i = all.indexOfFirst { it.id == cur.id }
        return i >= 0 && i + 1 < all.size
    }

    /** Épisode qui suit l'épisode en cours (carte « Épisode suivant dans N s »), sans changer l'élément courant ; null en fin de série. */
    suspend fun peekNextEpisode(): NextEpisodeInfo? {
        val c = playback.current.value ?: return null
        if (c.kind != "EPISODE") return null
        val cur = episodeDao.byRemoteId(c.providerId, c.remoteId) ?: return null
        val all = episodeDao.observeForSeries(cur.seriesId).first()
        val i = all.indexOfFirst { it.id == cur.id }
        val nx = all.getOrNull(i + 1)?.takeIf { i >= 0 } ?: return null
        val series = c.title.substringBefore(" · ")
        return NextEpisodeInfo(nx.episode, com.ultratv.tv.nativeapp.ui.series.cleanEpisodeTitle(nx.title, series, series), nx.plot?.takeIf { it.isNotBlank() }, nx.image ?: c.poster)
    }

    suspend fun prepareResume(): Long {
        val c = playback.current.value ?: return 0L
        if (c.kind == "LIVE") return 0L
        // Reprise venue d'un autre appareil (« Reprendre sur cet appareil ? ») : sa position prime sur l'historique local.
        playback.pendingStartMs?.let { playback.pendingStartMs = null; return it }
        val local = history.resumePositionMs(c.providerId, c.kind, c.remoteId)
        // Serveur Jellyfin / Emby : la position enregistrée sur le serveur prime (elle suit l'utilisateur d'un appareil à l'autre).
        if (com.ultratv.tv.nativeapp.data.mediaserver.MediaLink.isMedia(c.streamUrl)) {
            val p = provider.byId(c.providerId)?.takeIf { com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.isMediaKind(it.kind) }
            if (p != null) {
                val pos = kotlinx.coroutines.withTimeoutOrNull(4_000) { mediaServer.resumeMs(p, c.remoteId, local) } ?: local
                mediaReport(com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.Report.START, pos, false)
                return pos
            }
        }
        return local
    }

    /** Scrobble Trakt (film / épisode seulement ; sans effet sur le direct). Jamais bloquant. */
    fun scrobbleTick(playing: Boolean, positionMs: Long, durationMs: Long) = trakt.onTick(playback.current.value, playing, positionMs, durationMs)
    fun scrobblePause(positionMs: Long, durationMs: Long) = trakt.onPause(playback.current.value, positionMs, durationMs)
    fun scrobbleStop(positionMs: Long, durationMs: Long) {
        mediaReport(com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.Report.STOP, positionMs, true)
        trakt.onStop(playback.current.value, positionMs, durationMs)
    }

    fun recordProgress(positionMs: Long, durationMs: Long) {
        val c = playback.current.value ?: return
        if (positionMs < 5_000 && c.kind != "LIVE") return
        mediaReport(com.ultratv.tv.nativeapp.data.mediaserver.MediaServer.Report.PROGRESS, positionMs, false)
        // NonCancellable : à la sortie du lecteur le ViewModel est détruit juste après onDispose et son viewModelScope annulé —
        // la dernière position (celle qui alimente « Continuer à regarder ») pouvait être perdue avant d'être écrite.
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            history.record(
                providerId = c.providerId, kind = c.kind, remoteId = c.remoteId, title = c.title, poster = c.poster, streamUrl = c.streamUrl,
                positionMs = if (c.kind == "LIVE") 0 else positionMs, durationMs = if (c.kind == "LIVE") 0 else durationMs, parentRemoteId = c.parentRemoteId,
            )
        }
    }

    suspend fun streamProps(key: String) = channelDao.streamProps(key)

    fun setEngine(v: String) { viewModelScope.launch { prefs.setPlayerEngine(v) } }
    fun setDecoder(v: String) { viewModelScope.launch { prefs.setDecoderMode(v) } }
}

private enum class Panel { None, Options, Tracks, Subtitles, Display }

/** Onglets du panneau de réglages (maquette LecteurReglages). */
private enum class SideTab { TRACKS, DISPLAY, PLAYER, STATS }

/**
 * Lecteur (maquette Lecteur.dc.html). La surcouche est la même quel que soit le moteur (Media3 / LibVLC) :
 * en-tête (badge EN DIRECT, chaîne, programme, heure), pied (progression, pause 96 px focalisée, pilules).
 * Elle disparaît après 5 s d'inactivité. Aucune URL n'est jamais affichée, ni dans l'interface ni dans les messages d'erreur.
 */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(url: String, title: String, onBack: () -> Unit, onHome: (() -> Unit)? = null, onNavigate: ((String) -> Unit)? = null, vm: PlayerViewModel = hiltViewModel()) {
    // Le lecteur reste sombre quel que soit le thème de l'application.
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val D = LocalDs.current
    val S = LocalStrings.current
    val item by vm.current.collectAsState()
    val isLive = item?.kind == "LIVE"
    val prefs by vm.prefsFlow.collectAsState(initial = null)
    // Lu dans le gestionnaire de touches : toujours la valeur courante du réglage.
    val zapVertical by androidx.compose.runtime.rememberUpdatedState(prefs?.zapVertical == true)
    // Code parental à l'ouverture : rien ne se lance (ni flux, ni contexte) avant l'accord ; annuler ferme le lecteur.
    var openAllowed by remember { mutableStateOf<Boolean?>(null) }
    var openLocked by remember { mutableStateOf<com.ultratv.tv.nativeapp.data.db.ChannelEntity?>(null) }
    // Film ou épisode verrouillé lancé par lien profond (écran d'accueil du système) : code avant toute lecture.
    var openLockedVod by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (openAllowed == null) {
            val c = vm.lockedAtOpen(url)
            val vod = if (c == null) com.ultratv.tv.nativeapp.data.parental.DeepLinkLocks.pendingTitle(url) else null
            openLocked = c; openLockedVod = vod; openAllowed = c == null && vod == null
        }
    }
    if (openAllowed != true) {
        Box(Modifier.fillMaxSize().background(Color.Black))
        openLockedVod?.let { t ->
            com.ultratv.tv.nativeapp.ui.parental.PinPromptDialog(
                title = com.ultratv.tv.nativeapp.data.repo.TitleCleaner.tidy(t),
                onUnlocked = { com.ultratv.tv.nativeapp.data.parental.DeepLinkLocks.grant(url); openLockedVod = null; openAllowed = true },
                onCancel = { com.ultratv.tv.nativeapp.data.parental.DeepLinkLocks.refuse(url); onBack() },
            )
        }
        openLocked?.let { c ->
            com.ultratv.tv.nativeapp.ui.parental.PinPromptDialog(
                title = c.title,
                onUnlocked = { vm.guard.markUnlocked(c); openLocked = null; openAllowed = true },
                onCancel = onBack,
            )
        }
        return
    }
    val p = prefs ?: run { Box(Modifier.fillMaxSize().background(Color.Black)); return }

    var currentUrl by remember { mutableStateOf(url) }
    var panel by remember { mutableStateOf(Panel.None) }
    var drawerOpen by remember { mutableStateOf(false) }
    var infoOpen by remember { mutableStateOf(false) }
    /** Choix de la durée d'un enregistrement du direct (null = fermé). */
    var recordChoice by remember { mutableStateOf<List<LiveRecordOption>?>(null) }
    var overlayVisible by remember { mutableStateOf(true) }
    var lastInteraction by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var aspect by remember { mutableStateOf(AspectMode.FIT) }
    var speed by remember { mutableStateOf(1f) }
    var statsOpen by remember { mutableStateOf(false) }
    // Tactile : orientation, gestes et niveaux (luminosité / volume).
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val M = com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings.current
    val portrait = touch && androidx.compose.ui.platform.LocalConfiguration.current.let { it.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT }
    val levels = remember { com.ultratv.tv.nativeapp.ui.mobile.PlayerLevels(context) }
    var hud by remember { mutableStateOf<com.ultratv.tv.nativeapp.ui.mobile.GestureHud?>(null) }
    var dragStartLevel by remember { mutableStateOf(0f) }
    var lockedLandscape by remember { mutableStateOf(false) }
    LaunchedEffect(hud) { if (hud != null) { delay(900); hud = null } }
    if (touch) {
        com.ultratv.tv.nativeapp.ui.mobile.ImmersiveWhen(fullscreen = !portrait)
        DisposableEffect(Unit) { onDispose { levels.resetBrightness(); context.lockOrientation(null) } }
        LaunchedEffect(portrait) { lockedLandscape = !portrait && lockedLandscape }
    }
    var sleepDeadline by remember { mutableLongStateOf(0L) }
    val latestPrefs by androidx.compose.runtime.rememberUpdatedState(p)

    // [B2·sous-titres] style, langues préférées (DataStore) et recherche en ligne.
    val subVm: com.ultratv.tv.nativeapp.ui.player.subtitles.SubtitleViewModel = hiltViewModel()
    val touchUi = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    // Direct ouvert depuis la liste : la session de l'aperçu est REPRISE (même moteur ; si l'aperçu jouait déjà cette
    // chaîne, son flux continue sans rechargement). Ouvert d'ailleurs : session propre, tout aperçu restant est fermé.
    val shared = com.ultratv.tv.nativeapp.ui.player.engine.LocalSharedLive.current
    val adoption = remember {
        if (shared == null) null
        else if (isLive) shared.adopt(item?.let { "${it.providerId}:${it.remoteId}" })
        else { shared.stop(); null }
    }
    if (adoption != null && shared != null) shared.env = remember {
        com.ultratv.tv.nativeapp.ui.player.engine.LiveEnv(
            settings = { vm.resolved(latestPrefs) }, subtitles = { subVm.current },
            uiLanguage = { if (latestPrefs.language == "system") java.util.Locale.getDefault().language else latestPrefs.language },
        )
    }
    // Retour vers la liste : la session est rendue à l'aperçu (sans rechargement) si c'est encore le vrai direct.
    val handBack = remember { booleanArrayOf(false) }
    val container = remember { adoption?.session?.container ?: FrameLayout(context).apply { setBackgroundColor(android.graphics.Color.BLACK) } }
    val session = remember {
        adoption?.session ?: PlaybackSession(
            ctx = context, scope = scope, container = container,
            settings = { vm.resolved(latestPrefs) }, memory = vm.memory, network = vm.network,
            isLive = isLive, autoFrameRate = p.autoFrameRate, userAgent = "UltraTV/1.0 (Android TV)",
            opener = { u -> com.ultratv.tv.nativeapp.data.stalker.StreamUrls.openForZap(context, u) },
            presence = { u -> com.ultratv.tv.nativeapp.data.stalker.StreamUrls.presence(context, u) },   // stalker:// : lien + en-têtes MAG à chaque ouverture
            textureView = com.ultratv.tv.nativeapp.ui.player.engine.useTextureView(p.videoSurface, touchUi),
            videoSurfacePref = { latestPrefs.videoSurface },
            subtitles = { subVm.current },
            uiLanguage = { if (latestPrefs.language == "system") java.util.Locale.getDefault().language else latestPrefs.language },
            propsLookup = { k -> vm.streamProps(k) },
            vlcNatives = com.ultratv.tv.nativeapp.ui.player.engine.VlcNatives,
        )
    }
    val state by session.state.collectAsState()
    // Quitter le lecteur : la vidéo est une couche à part (SurfaceView) qui restait affichée jusqu'à la destruction de
    // l'écran — après la composition de l'écran suivant et la libération du moteur. On la met en pause et on la MASQUE
    // tout de suite, puis on quitte (la libération se fait ensuite, dans onDispose).
    // [finish] : ce qui suit la sortie (Retour : onBack ; raccourci de l'OSD : onNavigate, qui ferme le lecteur puis ouvre la route).
    val leaveThen: (() -> Unit) -> Unit = leave@{ finish ->
        if (handBack[0] && shared != null) { shared.demote(); finish(); return@leave }
        session.engine?.pause()
        session.container.visibility = android.view.View.INVISIBLE
        finish()
    }
    val leave: () -> Unit = { leaveThen(onBack) }
    // Liste des chaînes (OK) maintenue À JOUR pendant toute la lecture du direct : abonnée seulement à l'ouverture du
    // tiroir, elle relisait la file, son guide et les compteurs de catégories à chaque OK (tiroir vide un moment).
    // Collecte sans lecture de valeur : aucune recomposition du lecteur.
    // Préparée 1,5 s APRÈS la première image : pas de lecture de la base pendant le démarrage du flux.
    if (isLive) LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { state.phase }.first { it == Phase.PLAYING }
        delay(1_500)
        launch { vm.queue.collect {} }
        launch { vm.categories.collect {} }
    }
    // [B2·zapping] saisie du numéro, chaîne précédente, récentes (ZapViewModel).
    val zap: com.ultratv.tv.nativeapp.ui.player.zap.ZapViewModel = hiltViewModel()
    val X = com.ultratv.tv.nativeapp.ui.player.playerExtras()
    // Code parental : une chaîne verrouillée n'est lancée qu'après le code (zapping, numéro, liste, télécommande du téléphone).
    val pinPending by vm.guard.pending.collectAsState()
    DisposableEffect(Unit) { onDispose { vm.guard.endSession() } }
    // Fréquence de l'écran adaptée à la vidéo seulement ici ; rendue au système en quittant le lecteur (voir DisplayModeGate).
    DisposableEffect(Unit) {
        com.ultratv.tv.nativeapp.ui.player.engine.DisplayModeGate.enter()
        onDispose { com.ultratv.tv.nativeapp.ui.player.engine.DisplayModeGate.exit(context) }
    }
    val zapPreview by zap.preview.collectAsState()
    val zapRecent by zap.recent.collectAsState()
    LaunchedEffect(item) { zap.onPlaying(item) }
    LaunchedEffect(zapPreview != null) { if (zapPreview != null) zap.loadRecent() }
    // [B2·timeshift] pause du direct : tampon disque via un relais local (une seule connexion fournisseur).
    val ts: com.ultratv.tv.nativeapp.ui.player.timeshift.TimeshiftViewModel = hiltViewModel()
    var tsActive by remember { mutableStateOf(false) }
    var tsSnap by remember { mutableStateOf<com.ultratv.tv.nativeapp.ui.player.timeshift.TimeshiftSnapshot?>(null) }
    var liveUrlBeforeTs by remember { mutableStateOf<String?>(null) }
    var pendingPause by remember { mutableStateOf(false) }
    // Pause du direct par la fenêtre DVR du flux (HLS / DASH) : le lecteur garde le même flux, sans tampon ni relais.
    var tsDvr by remember { mutableStateOf(false) }
    fun startTimeshift() {
        val dvr = session.engine?.liveWindow()
        if (com.ultratv.tv.nativeapp.data.timeshift.DvrMath.usable(dvr)) {
            session.engine?.pause(); tsDvr = true; tsActive = true; liveUrlBeforeTs = currentUrl
            tsSnap = ts.dvrSnapshot(dvr)
            return
        }
        if (state.isProtected) { Toaster.show(X.tsHls); return }   // flux protégé : jamais relayé par le tampon local
        when (ts.support(currentUrl)) {
            com.ultratv.tv.nativeapp.ui.player.timeshift.TimeshiftSupport.OK -> {
                val live = currentUrl
                val pidTs = item?.providerId
                // Avec une seule connexion, le flux direct est fermé AVANT d'ouvrir celle du relais ; avec 2 ou plus, on peut enchaîner sans trou.
                if (pidTs == null || ts.maxConnections(pidTs) <= 1) session.release()
                if (pidTs != null) scope.launch { if (ts.connectionConflict(pidTs)) Toaster.show(D.recConnectionBusy) }
                ts.activate(live, "UltraTV/1.0 (Android TV)")?.let { liveUrlBeforeTs = live; tsActive = true; pendingPause = true; currentUrl = it }
                    ?: run { session.start(live, item?.let { "${it.providerId}:${it.remoteId}" }, 0) }
            }
            com.ultratv.tv.nativeapp.ui.player.timeshift.TimeshiftSupport.NO_SPACE -> Toaster.show(X.tsNoSpace)
            // HLS sans fenêtre DVR, Media3 : pause simple. Reprise dans la fenêtre du flux si elle tient encore, sinon
            // la reconnexion du direct (liveReconnect) repart au direct.
            com.ultratv.tv.nativeapp.ui.player.timeshift.TimeshiftSupport.HLS_UNSUPPORTED ->
                session.engine?.takeIf { it.kind == com.ultratv.tv.nativeapp.ui.player.engine.EngineKind.EXO }?.let { if (it.isPlaying) it.pause() else it.play() } ?: Toaster.show(X.tsHls)
            else -> Toaster.show(X.tsHls)
        }
    }
    fun endDvr() { tsDvr = false; tsActive = false; tsSnap = null }
    fun tsJump(sec: Int) {
        if (tsDvr) {
            val eng = session.engine ?: return
            eng.liveWindow()?.let { w -> eng.seekTo(com.ultratv.tv.nativeapp.data.timeshift.DvrMath.jump(w, sec)) } ?: endDvr()
            return
        }
        ts.jump(sec)?.let { currentUrl = it }
    }
    fun tsBackToLive() {
        if (tsDvr) { session.engine?.let { it.seekToLiveEdge(); it.play() }; endDvr(); return }
        ts.goLive()?.let { currentUrl = it; pendingPause = false }
    }
    LaunchedEffect(state.phase) {
        if (!tsActive) return@LaunchedEffect
        if (tsDvr) {
            // Sortie de la fenêtre (pause trop longue) ou flux coupé : retour au direct, comme une reprise normale.
            if (state.phase == Phase.ERROR || state.phase == Phase.ENDED) { endDvr(); Toaster.show(X.tsFailed); session.retry() }
            return@LaunchedEffect
        }
        if (state.phase == Phase.PLAYING && pendingPause) { session.engine?.pause(); pendingPause = false }
        if (state.phase == Phase.ERROR || state.phase == Phase.ENDED) {
            ts.deactivate(); tsActive = false; tsSnap = null; Toaster.show(X.tsFailed)
            liveUrlBeforeTs?.let { currentUrl = it }
        }
    }
    // Direct : chaque chaîne réellement regardée entre dans « Dernières chaînes regardées » au bout de
    // [LiveHistoryPolicy.MIN_WATCH_MS] d'image, zapping compris (haut / bas, numéro, liste, récentes, télécommande). Avant :
    // seule la chaîne affichée en QUITTANT le lecteur était enregistrée — toutes celles regardées entre-temps manquaient.
    val liveWatchKey = item?.takeIf { it.kind == "LIVE" }?.let { "${it.providerId}:${it.remoteId}" }
    val livePlaying = state.phase == Phase.PLAYING
    LaunchedEffect(liveWatchKey, livePlaying) {
        if (!LiveHistoryPolicy.shouldArm(liveWatchKey, livePlaying)) return@LaunchedEffect
        kotlinx.coroutines.delay(LiveHistoryPolicy.MIN_WATCH_MS)
        vm.recordProgress(0, 0)
    }
    DisposableEffect(Unit) {
        onDispose {
            session.engine?.let { vm.recordProgress(it.positionMs, it.durationMs.coerceAtLeast(0)); vm.scrobbleStop(it.positionMs, it.durationMs.coerceAtLeast(0)) }
            // Session reprise de l'aperçu : rendue (Retour) ou libérée (toute autre sortie) par la session partagée.
            if (adoption != null && shared != null) shared.onFullscreenGone() else session.release()
            ts.deactivate()
        }
    }
    // Épisode terminé : marqué vu, puis l'épisode suivant démarre (Réglages › Lecture › Épisode suivant automatique).
    LaunchedEffect(state.phase) {
        if (state.phase != Phase.ENDED || isLive || item?.kind != "EPISODE" || !latestPrefs.autoPlayNextEpisode) return@LaunchedEffect
        session.engine?.let { e -> val d = e.durationMs.coerceAtLeast(0); if (d > 0) { vm.recordProgress(d, d); vm.scrobbleStop(d, d) } }
        vm.nextEpisode()?.let { currentUrl = it.streamUrl }
    }
    // Application quittée (Accueil, autre appli, veille) hors image dans l'image : plus de son en arrière-plan.
    // Au retour, le direct repart au bord du direct ; un film reprend où il en était.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        var stoppedByApp = false
        val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
            when (ev) {
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    val inPip = (context as? android.app.Activity)?.isInPictureInPictureMode == true
                    if (!inPip) session.engine?.let { e -> vm.recordProgress(e.positionMs, e.durationMs.coerceAtLeast(0)); vm.scrobblePause(e.positionMs, e.durationMs.coerceAtLeast(0)); e.pause(); stoppedByApp = true }
                }
                androidx.lifecycle.Lifecycle.Event.ON_START -> if (stoppedByApp) {
                    stoppedByApp = false
                    if (isLive && !tsActive) session.retry() else session.engine?.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(Unit) {
        session.notices.collect { n ->
            Toaster.show(when (n) { Notice.USING_VLC -> D.noticeVlc; Notice.USING_EXO -> D.noticeExo; Notice.USING_SOFTWARE -> D.noticeSoftware; Notice.RETRYING -> D.noticeRetry })
        }
    }
    // Aperçu promu : le flux de l'URL d'ouverture joue déjà — aucun `start` (ni arrêt, ni rechargement).
    val skipFirstStart = remember { booleanArrayOf(adoption?.playing == true) }
    if (adoption != null && shared != null) LaunchedEffect(item?.remoteId) { shared.onFullscreenChannel(item?.let { "${it.providerId}:${it.remoteId}" }) }
    LaunchedEffect(currentUrl) {
        val it = vm.current.value
        val resume = vm.prepareResume()
        subVm.ensureLoaded()
        if (tsActive && !ts.isLocalUrl(currentUrl)) { ts.deactivate(); tsActive = false; tsSnap = null; tsDvr = false }   // [B2·timeshift] autre chaîne : le relais lâche la connexion d'abord
        if (skipFirstStart[0]) { skipFirstStart[0] = false; if (currentUrl == url) return@LaunchedEffect }
        // Zapping en rafale : on attend que la série s'arrête (une nouvelle chaîne annule cet effet) — un seul flux ouvert.
        com.ultratv.tv.nativeapp.ui.player.zap.ZapTune.takeDelay().takeIf { it > 0 }?.let { kotlinx.coroutines.delay(it) }
        // [téléchargements] film / épisode téléchargé : fichier local (file://) à la place du flux.
        session.start(com.ultratv.tv.nativeapp.data.downloads.OfflineMedia.resolve(it, currentUrl), it?.let { x -> "${x.providerId}:${x.remoteId}" }, resume)   // stalker:// : la session demande le lien à chaque ouverture
    }
    // Progression enregistrée toutes les 10 s (« Reprendre la lecture »).
    // (La progression VOD est enregistrée toutes les 30 s par la boucle de la surcouche ; plus de doublon à 10 s.)
    // Minuterie de sommeil.
    LaunchedEffect(sleepDeadline) {
        if (sleepDeadline <= 0L) return@LaunchedEffect
        while (System.currentTimeMillis() < sleepDeadline) delay(5_000)
        session.engine?.pause(); onBack()
    }
    // [B2·replay] « Depuis le début » sur le programme en cours ; l'URL (identifiants inclus) n'est jamais affichée.
    val replayVm: com.ultratv.tv.nativeapp.ui.player.replay.ReplayViewModel = hiltViewModel()
    val nowProg by vm.nowProgramme.collectAsState()
    // Replay lancé depuis le guide (« Revoir ») : on reprend le programme pour que le repli d'URL fonctionne aussi.
    val guideReplay = remember { replayVm.takePending() }
    var replayProg by remember { mutableStateOf<EpgEntity?>(guideReplay?.first) }
    var liveUrlBeforeReplay by remember { mutableStateOf<String?>(null) }
    // Position du moteur dans le replay d'archive (ms depuis son départ) : heure réelle = départ du programme + position.
    var replayPosMs by remember { mutableStateOf(0L) }
    // Chaîne dont le nom annonce le HDR : départ direct en SurfaceView (écran HDR) et pastille « HDR » de secours.
    val nameHdr = isLive && remember(item?.title, title) {
        com.ultratv.tv.nativeapp.data.repo.ChannelNameParser.parse(item?.title ?: title).flags and com.ultratv.tv.nativeapp.data.repo.ChannelNameParser.F_HDR != 0
    }
    // Reconnexion automatique : vrai direct seulement (pas un replay « Depuis le début » ni le relais du différé).
    // SideEffect : appliqué à chaque composition, avant le démarrage du lancement (LaunchedEffect(currentUrl)).
    androidx.compose.runtime.SideEffect {
        session.liveReconnect = replayProg == null && !tsActive
        session.hdrHint = nameHdr
        // Vrai direct sans différé ni replay, sans erreur : Retour rend la chaîne à l'aperçu de la liste.
        handBack[0] = adoption != null && isLive && !tsActive && replayProg == null && state.phase != Phase.ERROR
    }
    var canReplay by remember { mutableStateOf(false) }
    LaunchedEffect(nowProg?.id) { canReplay = replayVm.canReplay(nowProg) }
    LaunchedEffect(item?.remoteId) { if (replayProg !== guideReplay?.first) replayProg = null }
    LaunchedEffect(state.phase) {
        val rp = replayProg ?: return@LaunchedEffect
        val pid = item?.providerId ?: guideReplay?.second ?: return@LaunchedEffect
        if (state.phase == Phase.PLAYING) replayVm.worked(pid)
        else if (state.phase == Phase.ERROR) replayVm.retryUrl(rp, pid)?.let { currentUrl = it }
    }
    // [B2·veille] minuterie de la pilule « Veille » : « Toujours là ? » 1 min avant, puis arrêt (flux fermé) et accueil.
    val sleepTimer = remember { com.ultratv.tv.nativeapp.ui.player.sleep.SleepTimer() }
    var sleepPhase by remember { mutableStateOf(com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.IDLE) }
    var sleepLeft by remember { mutableStateOf(0) }
    var sleepMenu by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            sleepPhase = sleepTimer.phase(now); sleepLeft = sleepTimer.secondsLeft(now)
            if (sleepPhase == com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.EXPIRED) {
                sleepTimer.cancel()
                session.release()      // libère la connexion unique du fournisseur
                (onHome ?: onBack)()
                break
            }
            delay(1_000)
        }
    }
    // Position / durée / horloge (500 ms) ; masquage de la surcouche après 5 s sans action.
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(-1L) }
    // Passer l'intro / le rappel / le générique (TheIntroDB) : passages chargés une fois la durée connue, par élément.
    // Rien n'est jamais sauté sans l'utilisateur : un bouton s'affiche pendant le passage, OK (ou un appui) l'exécute.
    var skipSegs by remember { mutableStateOf(emptyList<com.ultratv.tv.nativeapp.data.skip.SkipSegment>()) }
    var skipHasNext by remember { mutableStateOf(false) }
    val skipDurKnown = dur > 0
    LaunchedEffect(item?.remoteId, skipDurKnown) {
        skipSegs = emptyList(); skipHasNext = false
        if (isLive || !skipDurKnown || (item?.kind != "MOVIE" && item?.kind != "EPISODE")) return@LaunchedEffect
        skipHasNext = vm.hasNextEpisode()
        skipSegs = vm.skipSegments(dur)
    }
    // derivedStateOf : la position change chaque seconde, mais l'écran n'est recomposé que si l'OFFRE change (apparition /
    // disparition du bouton), pas à chaque seconde de lecture.
    val skipOfferState = remember {
        androidx.compose.runtime.derivedStateOf {
            if (item?.kind == "LIVE" || skipSegs.isEmpty() || state.phase != Phase.PLAYING) null
            else com.ultratv.tv.nativeapp.data.skip.SkipSegmentsLogic.offerAt(skipSegs, pos, dur, item?.kind == "EPISODE", skipHasNext)
        }
    }
    val skipOffer = skipOfferState.value
    val doSkip: () -> Unit = {
        val o = skipOffer
        if (o != null && o.toNextEpisode) scope.launch {
            session.engine?.let { e -> val d = e.durationMs.coerceAtLeast(0); if (d > 0) { vm.recordProgress(d, d); vm.scrobbleStop(d, d) } }
            vm.nextEpisode()?.let { currentUrl = it.streamUrl }
        } else o?.targetMs?.let { t -> session.engine?.seekTo(t); pos = t / 1_000 * 1_000 }
    }
    // Pastilles techniques (film / épisode) : calculées à l'affichage de la surcouche et à chaque changement de flux ou de
    // moteur, jamais en continu. Deux relectures après la première image (les statistiques audio arrivent un peu plus tard).
    var badges by remember { mutableStateOf(TechBadges.EMPTY) }
    LaunchedEffect(currentUrl) { badges = TechBadges.EMPTY }
    LaunchedEffect(currentUrl, overlayVisible, state.phase, state.combo) {
        if (isLive || !overlayVisible || state.phase != Phase.PLAYING) return@LaunchedEffect
        repeat(3) {
            val b = VodOverlayLogic.badges(session.engine?.stats())
            if (!b.isEmpty && b != badges) badges = b
            if (b.quality != null && b.codec != null && b.audio != null) return@LaunchedEffect
            delay(1_500)
        }
    }
    var epNav by remember { mutableStateOf(false to false) }
    LaunchedEffect(item?.remoteId) { epNav = if (item?.kind == "EPISODE") vm.episodeNeighbors() else (false to false) }
    // Carte « Épisode suivant dans N s » : informative, affichée pendant les NEXT_CARD_SECONDS dernières secondes d'un épisode qui
    // a une suite. Le passage à la suite reste celui de la fin de lecture (Réglages › Lecture) ou du bouton « Épisode suivant ».
    var nextInfo by remember { mutableStateOf<NextEpisodeInfo?>(null) }
    LaunchedEffect(item?.remoteId, epNav.second) { nextInfo = if (epNav.second) vm.peekNextEpisode() else null }
    val nextSecsState = remember {
        androidx.compose.runtime.derivedStateOf {
            val left = dur - pos
            if (item?.kind != "EPISODE" || dur <= 0 || left <= 0 || left > NEXT_CARD_SECONDS * 1_000L || state.phase != Phase.PLAYING) 0
            else ((left + 999) / 1_000).toInt()
        }
    }
    val nextSecs = if (nextInfo != null) nextSecsState.value else 0
    // Marques d'intro / de générique sur la barre (fractions de la durée), seulement quand on les connaît.
    val vodMarks = remember(skipSegs, dur) {
        if (dur <= 0) emptyList() else skipSegs.map { sg -> (sg.startMs.toFloat() / dur).coerceIn(0f, 1f) to ((sg.endMs ?: dur).toFloat() / dur).coerceIn(0f, 1f) }
    }
    var playing by remember { mutableStateOf(true) }
    // Temps d'écran : la lecture effective compte ici (pas les menus) ; hors plage ou limite atteinte, la lecture est mise en pause en continu.
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.screenTime.setPlaying(false) } }
    val screenTimeState by vm.screenTime.state.collectAsState()
    val screenTimeBlocked = screenTimeState.verdict is com.ultratv.tv.nativeapp.data.screentime.Verdict.Blocked
    LaunchedEffect(screenTimeBlocked) {
        while (screenTimeBlocked) { session.engine?.let { if (it.isPlaying) it.pause() }; kotlinx.coroutines.delay(1_000) }
    }
    var clock by remember { mutableStateOf(EpgClock.wall(System.currentTimeMillis())) }
    // Délai de masquage de la surcouche : 5 s pour le bandeau, 8 s pour l'OSD complet du direct (trois étages à lire).
    var hideAfterMs by remember { mutableStateOf(OSD_HIDE_BANNER_MS) }
    LaunchedEffect(Unit) {
        var lastSave = System.currentTimeMillis()
        while (true) {
            // Position écrite seulement en VOD (le direct affiche l'horaire du programme) et arrondie à la seconde :
            // chaque écriture recompose tout le lecteur — avant, 2 fois par seconde y compris en direct.
            session.engine?.let { e -> if (!isLive) { pos = e.positionMs / 1_000 * 1_000; dur = e.durationMs }; playing = e.isPlaying; vm.remoteBus.setPlaying(e.isPlaying); vm.screenTime.setPlaying(e.isPlaying); if (!isLive) vm.scrobbleTick(e.isPlaying, e.positionMs, e.durationMs.coerceAtLeast(0)) }
            // Film / épisode : position enregistrée toutes les 30 s (box éteinte ou appli fermée en force : la reprise tient).
            if (!isLive && playing && System.currentTimeMillis() - lastSave > 30_000) { lastSave = System.currentTimeMillis(); session.engine?.let { vm.recordProgress(it.positionMs, it.durationMs.coerceAtLeast(0)) } }
            clock = EpgClock.wall(System.currentTimeMillis())
            if (replayProg != null) session.engine?.let { replayPosMs = it.positionMs.coerceAtLeast(0) }
            if (tsActive && tsDvr) session.engine?.let { e ->
                // La fenêtre glisse pendant la pause : la position est ramenée avant d'en sortir (sinon erreur de lecture).
                val w = e.liveWindow()
                if (w == null) endDvr() else {
                    if (com.ultratv.tv.nativeapp.data.timeshift.DvrMath.nearStart(w)) e.seekTo(com.ultratv.tv.nativeapp.data.timeshift.DvrMath.START_MARGIN_MS)
                    tsSnap = ts.dvrSnapshot(w)
                }
            } else if (tsActive) tsSnap = ts.snapshot()
            if (overlayVisible && panel == Panel.None && !drawerOpen && System.currentTimeMillis() - lastInteraction > hideAfterMs) overlayVisible = false
            delay(500)
        }
    }
    // Pas de veille ni d'économiseur d'écran pendant la lecture (la box s'endormait au milieu d'un épisode).
    val activity = context as? android.app.Activity
    androidx.compose.runtime.DisposableEffect(playing, state.phase) {
        val keep = playing || state.phase == Phase.LOADING
        activity?.window?.let { w -> if (keep) w.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        onDispose { activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    // Session média système (Google TV / Fire TV / touches média) : titre, chaîne ou série, image, durée et commandes
    // lecture / pause / avance / retour. Reflète le moteur en cours (Media3 ou VLC) ; sans session, la lecture est inchangée.
    val mediaSession = remember { com.ultratv.tv.nativeapp.ui.player.PlayerMediaSession.create(context, { session.engine }, { session.state.value.phase }) }
    DisposableEffect(mediaSession) { onDispose { mediaSession?.release() } }
    val nowPlaying = remember(item, title, nowProg?.title) {
        MediaSessionLogic.nowPlaying(item?.kind, item?.title, title, nowProg?.title, item?.poster)
    }
    LaunchedEffect(mediaSession, nowPlaying) { mediaSession?.setNowPlaying(nowPlaying) }
    LaunchedEffect(mediaSession, playing, state.phase, state.combo) { mediaSession?.refresh() }
    LaunchedEffect(mediaSession) { while (mediaSession != null) { delay(2_000); mediaSession.refresh() } }
    LaunchedEffect(aspect) { session.engine?.setAspect(aspect) }
    LaunchedEffect(speed) { session.engine?.setSpeed(speed) }
    LaunchedEffect(state.combo, state.phase) { session.engine?.setAspect(aspect) }

    fun touch() { lastInteraction = System.currentTimeMillis(); overlayVisible = true }
    // Défilement de la position à la télécommande (film / épisode) : voir SeekScrubLogic. La lecture continue ; seule la cible bouge,
    // le saut réel a lieu 700 ms après la dernière touche (ou sur OK). Commandes ensuite encore ~3 s puis masquage habituel.
    var scrub by remember { mutableStateOf<SeekScrubLogic.State?>(null) }
    var barFocused by remember { mutableStateOf(false) }
    var focusBarOnShow by remember { mutableStateOf(false) }
    var scrubKeyDown by remember { mutableStateOf(false) }
    val barFocus = remember { FocusRequester() }
    val rtlLayout = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    fun commitScrub() {
        val st = scrub ?: return
        scrub = null
        val ms = (st.target * 1000).toLong()
        session.engine?.seekTo(ms)
        pos = ms / 1_000 * 1_000
        lastInteraction = System.currentTimeMillis() - (hideAfterMs - SeekScrubLogic.HIDE_AFTER_JUMP_MS).coerceAtLeast(0)
        overlayVisible = true
    }
    LaunchedEffect(scrub != null) {
        while (scrub != null) {
            delay(100)
            scrub?.let { if (SeekScrubLogic.shouldCommit(it, System.currentTimeMillis(), scrubKeyDown)) commitScrub() }
        }
    }
    // Changement de média, passage au direct ou panneau ouvert : un défilement en cours est abandonné.
    LaunchedEffect(currentUrl, isLive, panel) { scrub = null }
    LaunchedEffect(overlayVisible, panel) { if (!overlayVisible || panel != Panel.None) barFocused = false }
    fun vodScrubPress(forward: Boolean, repeat: Boolean) {
        val e = session.engine ?: return
        val now = System.currentTimeMillis()
        // Durée inconnue : repli sur un saut direct de 10 s.
        if (e.durationMs <= 0) { e.seekTo((e.positionMs + if (forward) 10_000 else -10_000).coerceAtLeast(0)); lastInteraction = now; overlayVisible = true; return }
        scrubKeyDown = true
        scrub = SeekScrubLogic.press(scrub, e.positionMs / 1000.0, if (e.durationMs > 0) e.durationMs / 1000.0 else 0.0, forward, repeat, now)
        lastInteraction = now; overlayVisible = true
    }
    // Télécommande sur le téléphone : pause, sauts et zapping demandés par la page web locale (voir data/remote).
    val onRemote by androidx.compose.runtime.rememberUpdatedState<(com.ultratv.tv.nativeapp.data.remote.RemoteAction) -> Unit> { a ->
        when (a) {
            is com.ultratv.tv.nativeapp.data.remote.RemoteAction.PlayPause ->
                if (isLive && replayProg == null && !tsActive) startTimeshift() else session.engine?.let { if (it.isPlaying) it.pause() else it.play() }
            is com.ultratv.tv.nativeapp.data.remote.RemoteAction.Seek ->
                if (tsActive) tsJump((a.deltaMs / 1_000).toInt())
                else if (!isLive) session.engine?.let { it.seekTo(com.ultratv.tv.nativeapp.ui.mobile.seekTarget(it.positionMs, a.deltaMs, it.durationMs)) }
            is com.ultratv.tv.nativeapp.data.remote.RemoteAction.Zap -> if (isLive) scope.launch { vm.zap(a.forward)?.let { currentUrl = it } }
            is com.ultratv.tv.nativeapp.data.remote.RemoteAction.Key -> Unit      // gérées par l'activité principale
        }
        touch()
    }
    LaunchedEffect(Unit) { vm.remoteBus.actions.collect { onRemote(it) } }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.remoteBus.setPlaying(null) } }
    // Épisode précédent / suivant (boutons de la surcouche) : la position atteinte est enregistrée avant de changer.
    fun stepEpisode(delta: Int) {
        scope.launch {
            session.engine?.let { e -> vm.recordProgress(e.positionMs, e.durationMs.coerceAtLeast(0)); vm.scrobbleStop(e.positionMs, e.durationMs.coerceAtLeast(0)) }
            (if (delta > 0) vm.nextEpisode() else vm.previousEpisode())?.let { currentUrl = it.streamUrl }
            touch()
        }
    }
    // Suivant / précédent média : chaîne en direct, épisode en différé (règles : MediaKeyRouter). Deux chemins mènent ici (touche
    // reçue par la fenêtre, ou session média pour un casque Bluetooth) ; le même appui reçu par les deux n'agit qu'une fois.
    val skipDebounce = remember { SkipDebounce() }
    fun mediaSkip(fwd: Boolean) {
        if (!skipDebounce.accept(fwd, android.os.SystemClock.uptimeMillis())) return
        val action = if (fwd) MediaKeyAction.NEXT else MediaKeyAction.PREVIOUS
        when (MediaKeyRouter.skipTarget(action, isLive, epNav.second, epNav.first)) {
            SkipTarget.CHANNEL_NEXT, SkipTarget.CHANNEL_PREVIOUS -> scope.launch { vm.zap(fwd)?.let { currentUrl = it } }
            SkipTarget.EPISODE_NEXT -> stepEpisode(1)
            SkipTarget.EPISODE_PREVIOUS -> stepEpisode(-1)
            SkipTarget.NONE -> Unit
        }
        touch()
    }
    androidx.compose.runtime.SideEffect { mediaSession?.setSkipHandler { fwd -> mediaSkip(fwd) } }
    // Direct : la surcouche sert d'abord de BANDEAU (étage haut de l'OSD : chaîne, programme) ; Haut zappe, OK ou Bas ouvrent
    // l'OSD complet (récents + barre de contrôles, focus sur la barre ; voir LiveOsdLogic.decide). Gauche/Droite/Menu/Info
    // l'ouvrent aussi. Sans cette séparation, le 1er zap affichait les commandes et la touche suivante y déplaçait le focus
    // (plus de zapping, OK = pause).
    var controlsEngaged by remember { mutableStateOf(false) }
    LaunchedEffect(overlayVisible) { if (!overlayVisible) controlsEngaged = false }
    // Téléphone : « Plus » ouvre les commandes complètes de l'OSD (barre minimale par défaut) ; refermé avec la surcouche.
    var osdMore by remember { mutableStateOf(false) }
    LaunchedEffect(overlayVisible) { if (!overlayVisible) osdMore = false }
    LaunchedEffect(controlsEngaged, isLive, osdMore) { hideAfterMs = if (isLive && (controlsEngaged || osdMore)) OSD_HIDE_FULL_MS else OSD_HIDE_BANNER_MS }
    // OSD complet à la télécommande ; étage qui porte le focus (Retour : récents → barre → fermeture).
    val osdOpen = isLive && overlayVisible && controlsEngaged
    var osdStage by remember { mutableStateOf(OsdStage.CONTROLS) }
    val osdFocus = remember { LiveOsdFocus() }
    val osdBack = if (isLive) LiveOsdLogic.backEffect(osdOpen, osdStage, state.phase == Phase.PLAYING) else LiveOsdLogic.BackEffect.NOT_OSD
    // Historique du profil relu à l'ouverture de l'OSD (télécommande : OSD complet ; tactile : surcouche visible).
    val osdShown = isLive && overlayVisible && (controlsEngaged || touch)
    LaunchedEffect(osdShown) { if (osdShown) zap.loadRecent() }
    BackHandler {
        when {
            zap.isEntering -> zap.cancelEntry()
            // Défilement en cours : Retour l'annule (position d'avant, aucun saut) sans quitter ni masquer.
            scrub != null -> { scrub = null; touch() }
            pinPending != null -> vm.guard.cancel()
            infoOpen -> infoOpen = false
            // Retour ferme ce qui est ouvert puis QUITTE le lecteur (retour au menu). Il ne ramène plus à la chaîne
            // précédente : touche « chaîne précédente » de la télécommande pour cela (KEYCODE_LAST_CHANNEL).
            panel != Panel.None -> panel = Panel.None
            drawerOpen -> drawerOpen = false
            // Direct, OSD ouvert : Retour dans les récents ramène le focus sur la barre ; dans la barre, il ferme l'OSD.
            osdBack == LiveOsdLogic.BackEffect.FOCUS_CONTROLS -> { touch(); runCatching { osdFocus.bar.requestFocus() } }
            osdBack == LiveOsdLogic.BackEffect.CLOSE_OSD -> overlayVisible = false
            // Direct : seul l'OSD complet se referme d'abord ; le simple bandeau d'information affiché après un zap
            // ne retient pas Retour (Retour quitte alors le lecteur, voir l'issue #30).
            !isLive && overlayVisible && state.phase == Phase.PLAYING -> overlayVisible = false
            else -> leave()
        }
    }
    val rootFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { rootFocus.requestFocus() } }
    // OSD refermé : le focus revient à la racine, où les touches du Direct sont lues.
    LaunchedEffect(osdOpen, isLive, state.phase == Phase.ERROR) { if (LiveOsdLogic.shouldRestoreRootFocus(isLive, osdOpen, state.phase == Phase.ERROR)) runCatching { rootFocus.requestFocus() } }
    // Focus de la barre de l'OSD : posé par LiveOsd lui-même, APRÈS sa composition (réessayé quelques images, la demande échoue
    // tant que le bouton n'est pas attaché), y compris à l'ouverture par OK / Bas depuis le bandeau.
    val pauseFocus = remember { FocusRequester() }
    LaunchedEffect(overlayVisible) {
        if (overlayVisible && panel == Panel.None) {
            // Film / épisode ouvert par Gauche / Droite : le focus va sur la barre de progression, pas sur Pause.
            if (focusBarOnShow && !isLive) {
                focusBarOnShow = false
                repeat(8) { if (runCatching { barFocus.requestFocus() }.isSuccess) return@LaunchedEffect; delay(32) }
            }
            runCatching { pauseFocus.requestFocus() }
        } else focusBarOnShow = false
    }

    // ── OSD du Direct (ui/player/osd) : boutons de la barre, récents, favori ; partagés par la TV et le tactile paysage.
    val togglePlay: () -> Unit = {
        if (isLive && replayProg == null && !tsActive) startTimeshift() else session.engine?.let { if (it.isPlaying) it.pause() else it.play() }
        touch()
    }
    // Lance (ou relance à un autre départ) un replay d'archive pour [rp] ; l'URL du direct est gardée pour « Direct ».
    val startReplayOf: (EpgEntity) -> Unit = { rp ->
        scope.launch {
            val u = replayVm.urlFor(rp)
            if (u == null) { Toaster.show(X.tsFailed); return@launch }
            if (replayProg == null) liveUrlBeforeReplay = currentUrl
            replayProg = rp; replayPosMs = 0; currentUrl = u
        }
    }
    // Retour au direct : URL gardée au lancement du replay, ou celle de la chaîne quand le replay vient du guide.
    val replayToLive: () -> Unit = {
        val rp = replayProg
        replayProg = null
        val saved = liveUrlBeforeReplay
        if (saved != null) currentUrl = saved
        else if (rp != null) scope.launch { replayVm.liveUrl(rp.channelId)?.let { currentUrl = it } }
    }
    // Saut dans le replay : positionnement du flux s'il le permet ; sinon (≥ 1 min) nouvelle demande d'archive à l'heure visée.
    val replayJump: (Int) -> Unit = { delta ->
        val rp = replayProg; val e = session.engine
        if (rp != null && e != null) {
            if (e.durationMs > 0) e.seekTo(com.ultratv.tv.nativeapp.data.replay.ReplayTransport.jumpTarget(e.positionMs, delta, e.durationMs))
            else if (kotlin.math.abs(delta) >= com.ultratv.tv.nativeapp.data.replay.ReplayTransport.LONG_JUMP_SEC) scope.launch {
                val target = com.ultratv.tv.nativeapp.data.replay.ReplayTransport.wallClockMs(rp.startMs, e.positionMs) + delta * 1000L
                if (target >= System.currentTimeMillis() - 30_000) replayToLive()
                else replayVm.programmeFrom(rp, target)?.let { startReplayOf(it) }
            }
        }
        touch()
    }
    val replayNeighbour: (Boolean) -> Unit = { forward ->
        replayProg?.let { rp -> scope.launch { replayVm.neighbour(rp, forward)?.let { startReplayOf(it) } ?: if (forward) replayToLive() else Unit } }
        touch()
    }
    // Retour arrière dans le direct d'une chaîne à archive : replay qui démarre 5 min plus tôt.
    val liveRewind: () -> Unit = {
        nowProg?.let { np ->
            scope.launch {
                val from = System.currentTimeMillis() - com.ultratv.tv.nativeapp.data.replay.ReplayTransport.LIVE_REWIND_SEC * 1000L
                replayVm.programmeFrom(np, from)?.let { startReplayOf(it) } ?: Toaster.show(X.tsFailed)
            }
        }
        touch()
    }
    // Fin du flux d'archive : programme suivant déjà diffusé, sinon retour au direct.
    LaunchedEffect(state.phase) {
        val rp = replayProg ?: return@LaunchedEffect
        if (state.phase == Phase.ENDED) replayVm.neighbour(rp, true)?.let { startReplayOf(it) } ?: replayToLive()
    }
    val toggleReplay: () -> Unit = {
        val rp = replayProg
        if (rp != null) replayToLive()
        else nowProg?.let { np -> scope.launch { replayVm.urlFor(np)?.let { u -> liveUrlBeforeReplay = currentUrl; replayProg = np; currentUrl = u } } }
        touch()
    }
    val O = liveOsdStrings()
    val osdLabels = remember(O, D, X, S) { O.labels(D, X, S) }
    val isFavNow by vm.isFavoriteNow.collectAsState()
    val pipSupported = remember { context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PICTURE_IN_PICTURE) }
    val currentKey = item?.let { "${it.providerId}:${it.remoteId}" }
    // Réglage « Numéros de chaîne » désactivé : l'OSD (tactile et TV) n'affiche aucun numéro.
    val showNumbers = com.ultratv.tv.nativeapp.ui.common.LocalChannelDisplay.current.showNumbers
    val osdRecents = remember(zapRecent, currentKey, item?.title, showNumbers) {
        OsdModel.recents(zapRecent.map { OsdRecent("${it.channel.providerId}:${it.channel.remoteId}", it.channel.logo, it.number.takeIf { n -> showNumbers && n > 0 }, it.channel.title, it.now) }, currentKey, item?.title)
    }
    val osdActions = if (!isLive) emptyList() else OsdActions.build(
        OsdActionInputs(
            playing = playing, tsActive = tsActive, isFavorite = isFavNow, aspect = aspect,
            // Différé : « Retour au direct » ; sinon « Depuis le début » / « Retour au direct » du replay.
            replayLabel = if (tsActive) X.backToLive else if (replayProg != null) X.backToLive else if (canReplay) X.fromStart else null,
            replayActive = tsActive || replayProg != null,
            sleepActive = sleepPhase != com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.IDLE || sleepDeadline > 0,
            pipSupported = pipSupported, shortcuts = onNavigate != null,
            replayBar = replayProg != null, prevProgrammeLabel = X.prevProgramme, nextProgrammeLabel = X.nextProgramme,
            rewindLabel = if (canReplay && replayProg == null) X.rewindLive else null,
        ),
        osdLabels,
    )
    // Raccourcis (Ma liste, Films…) : le lecteur se ferme (même sortie que Retour) puis la route s'ouvre.
    val navigateTo: (String) -> Unit = { route -> onNavigate?.let { go -> leaveThen { go(route) } } }
    val onOsdAction: (OsdActionId) -> Unit = { id ->
        touch()
        when (id) {
            OsdActionId.PLAY_PAUSE -> togglePlay()
            OsdActionId.JUMP_BACK -> if (replayProg != null && !tsActive) replayJump(-LiveOsdLogic.REPLAY_SHORT_JUMP_SEC) else tsJump(-LiveOsdLogic.TIMESHIFT_JUMP_SEC)
            OsdActionId.JUMP_FORWARD -> if (replayProg != null && !tsActive) replayJump(LiveOsdLogic.REPLAY_SHORT_JUMP_SEC) else tsJump(LiveOsdLogic.TIMESHIFT_JUMP_SEC)
            OsdActionId.JUMP_BACK_MIN -> replayJump(-com.ultratv.tv.nativeapp.data.replay.ReplayTransport.LONG_JUMP_SEC)
            OsdActionId.JUMP_FORWARD_MIN -> replayJump(com.ultratv.tv.nativeapp.data.replay.ReplayTransport.LONG_JUMP_SEC)
            OsdActionId.PREV_PROGRAMME -> replayNeighbour(false)
            OsdActionId.NEXT_PROGRAMME -> replayNeighbour(true)
            OsdActionId.LIVE_REWIND -> liveRewind()
            OsdActionId.AUDIO -> panel = Panel.Tracks
            OsdActionId.SUBS -> panel = Panel.Subtitles
            OsdActionId.ASPECT -> aspect = LiveOsdLogic.nextAspect(aspect)        // même état que le panneau Lecteur
            OsdActionId.CHANNELS -> drawerOpen = true
            // Historique : pas d'écran « regardé récemment » pour le Direct ; on place le focus sur la rangée des chaînes récentes.
            OsdActionId.HISTORY -> if (osdRecents.isNotEmpty()) runCatching { osdFocus.recents.requestFocus() } else Toaster.show(O.historyEmpty)
            OsdActionId.FAVORITE -> vm.toggleFavorite()
            OsdActionId.RECORD -> recordChoice = vm.recordOptions()
            OsdActionId.PIP -> if (!context.enterPip()) Toaster.show(M.pipUnavailable)
            OsdActionId.REPLAY -> if (tsActive) tsBackToLive() else toggleReplay()
            OsdActionId.SLEEP -> sleepMenu = true
            OsdActionId.PLAYER -> panel = Panel.Options
            else -> OsdActions.routeOf(id)?.let(navigateTo)
        }
    }
    val onOsdRecent: (String) -> Unit = { key ->
        zapRecent.firstOrNull { "${it.channel.providerId}:${it.channel.remoteId}" == key }?.let { r ->
            touch(); controlsEngaged = false
            scope.launch { vm.zapToRecent(r.channel)?.let { currentUrl = it } }
        }
    }
    // Étage haut : programme du guide (ou nom de la chaîne), fenêtre du différé, horloge.
    val osdNext by vm.nextProgramme.collectAsState()
    // Carte « Ensuite » de l'OSD : mêmes rappel et enregistrement que le Guide.
    val onOsdNext: (OsdNextAction) -> Unit = { act ->
        osdNext?.let { n ->
            touch()
            when (act) {
                OsdNextAction.REMIND -> vm.remindProgramme(n) { ok -> if (ok) Toaster.ok(D.remindSet) }
                OsdNextAction.RECORD -> vm.recordProgramme(n) { r ->
                    when (r) {
                        is com.ultratv.tv.nativeapp.data.recording.ScheduleResult.Scheduled -> Toaster.ok(D.recScheduled(r.count))
                        com.ultratv.tv.nativeapp.data.recording.ScheduleResult.NoSpace -> Toaster.err(D.recNoSpace)
                is com.ultratv.tv.nativeapp.data.recording.ScheduleResult.Conflict -> Toaster.err(com.ultratv.tv.nativeapp.i18n.recConflict(D, r.maxConnections))
                        com.ultratv.tv.nativeapp.data.recording.ScheduleResult.NothingToSchedule -> Toaster.show(D.recNothing)
                    }
                }
            }
        }
    }
    val osdCurrentChannel =if (isLive) vm.queue.collectAsState().value.firstOrNull { it.isCurrent }?.channel else null
    val osdChannelNumber = osdCurrentChannel?.let { com.ultratv.tv.nativeapp.ui.common.LocalChannelDisplay.current.numbering.numberOf(it) }?.takeIf { showNumbers && it > 0 }
    val osdSchedule by vm.schedule.collectAsState()
    // Qualité RÉELLE du direct (#312) : résolution et cadence lues dans les statistiques du moteur quelques secondes après
    // le début de l'image (valeurs déjà relevées par le moteur : aucun appel natif sur ce fil, voir VlcStateCache), puis
    // mémorisée pour la pastille de la chaîne dans le Direct. Quelques relectures au plus par lancement de chaîne.
    var liveMeasured by remember { mutableStateOf<Int?>(null) }
    val measureCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(currentUrl) { liveMeasured = null }
    LaunchedEffect(currentUrl, state.phase) {
        if (!isLive || state.phase != Phase.PLAYING) return@LaunchedEffect
        val ch = osdCurrentChannel ?: return@LaunchedEffect
        val store = com.ultratv.tv.nativeapp.data.quality.MeasuredQualityStore
        store.load(measureCtx)
        repeat(4) {
            delay(2_000)
            val st = session.engine?.stats()
            val m = com.ultratv.tv.nativeapp.data.quality.MeasuredQuality.measure(st?.resolution, st?.frameRate)
            if (m != null) {
                liveMeasured = m
                // Cadence parfois connue un peu plus tard (VLC) : on continue tant qu'elle manque.
                if (com.ultratv.tv.nativeapp.data.quality.MeasuredQuality.fpsOfPacked(m) != null || it == 3) {
                    store.put(measureCtx, store.key(ch.providerId, ch.remoteId), m)
                    return@LaunchedEffect
                }
            }
        }
    }
    // Pastille HDR : type du flux lu dans les statistiques du moteur (quelques relectures après le début de la lecture, pas en continu).
    var liveHdr by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentUrl) { liveHdr = null }
    LaunchedEffect(currentUrl, overlayVisible, state.phase) {
        if (!isLive || !overlayVisible || state.phase != Phase.PLAYING || touch) return@LaunchedEffect
        repeat(3) {
            val k = session.engine?.stats()?.hdrKind
            if (k != null && k != liveHdr) liveHdr = k
            if (k != null) return@LaunchedEffect
            delay(1_500)
        }
    }
    val osdState = if (!isLive) null else {
        val snap = tsSnap?.takeIf { tsActive }
        val nowMs = System.currentTimeMillis()
        LiveOsdState(
            channel = OsdChannelInfo(
                item?.poster, osdChannelNumber, item?.title ?: title, item?.badge,
                // Pastille HDR dès que le moteur le détecte (aussi au changement de chaîne), relevés des statistiques en secours.
                quality = osdCurrentChannel?.let { c ->
                    com.ultratv.tv.nativeapp.data.quality.MeasuredQuality.osdLabel(
                        c.quality,
                        liveMeasured ?: com.ultratv.tv.nativeapp.data.quality.MeasuredQualityStore.state[com.ultratv.tv.nativeapp.data.quality.MeasuredQualityStore.key(c.providerId, c.remoteId)],
                    )
                }, hdr = state.hdr ?: liveHdr ?: if (osdCurrentChannel?.let { it.flags and com.ultratv.tv.nativeapp.data.repo.ChannelNameParser.F_HDR != 0 } == true) "hdr" else null,
            ),
            ribbon = if (osdSchedule.isEmpty()) emptyList() else OsdRibbon.slots(osdSchedule, nowMs, EpgClock::hm, O.onAir),
            favorite = isFavNow, nowWord = O.now, favoriteWord = O.favoritePill, recentsShort = O.recentsShort,
            next = osdNext?.let { n -> OsdNextInfo(EpgClock.range(n.startMs, n.endMs), n.title, n.description?.trim()) },
            nextWord = X.thenWord, remindWord = D.remind, recordWord = D.pRecord,
            programme = OsdModel.programme(
                nowProg, osdNext, nowMs, X.thenWord,
                tsWindow = snap?.let { OsdProgress(EpgClock.wall(nowMs - it.windowSec * 1000L), EpgClock.wall(nowMs), it.fraction, directMark = X.directMark) }
                    ?: replayProg?.takeIf { it.endMs > it.startMs }?.let { rp ->
                        // Replay d'archive : bornes et avancement à l'heure réelle du programme.
                        OsdProgress(EpgClock.wall(rp.startMs), EpgClock.wall(rp.endMs), (replayPosMs.toFloat() / (rp.endMs - rp.startMs)).coerceIn(0f, 1f))
                    },
                remaining = O::remaining, hm = EpgClock::hm, range = EpgClock::range,
            ),
            badge = snap?.let { OsdBadge(X.delayed + " · " + com.ultratv.tv.nativeapp.ui.player.timeshift.behindLabel(it.behindSec), true) }
                ?: replayProg?.let { rp -> OsdBadge(D.replayTag + " · " + EpgClock.wall(com.ultratv.tv.nativeapp.data.replay.ReplayTransport.wallClockMs(rp.startMs, replayPosMs)), true) }
                ?: OsdBadge(D.live, false),
            clock = clock, actions = osdActions, recents = osdRecents, recentsTitle = O.recentChannels,
            expanded = controlsEngaged || touch, hint = O.bannerHint,
        )
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black).focusRequester(rootFocus).androidx_focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && scrub != null && (ev.key == Key.DirectionLeft || ev.key == Key.DirectionRight || ev.key == Key.MediaFastForward || ev.key == Key.MediaRewind))
                    { scrubKeyDown = false; scrub = scrub?.let { SeekScrubLogic.release(it, System.currentTimeMillis()) } }
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // Retour n'est JAMAIS consommé ici : c'est le BackHandler qui ferme ce qui est ouvert puis quitte le lecteur.
                // Avant, commandes masquées (film / épisode), Retour servait à les afficher : l'appui « Down » consommé, Android 11
                // et antérieurs ne déclenchaient jamais le retour ; la touche suivante masquait les commandes, et ainsi de suite
                // (impossible de quitter le lecteur, issue #30). Android 13+ rattrapait le cas au niveau de la fenêtre.
                if (ev.key == Key.Back || ev.key == Key.Escape) return@onPreviewKeyEvent false
                // Volume : toujours laissé à Android (sinon les boutons du téléphone n'avaient aucun effet en direct).
                if (com.ultratv.tv.nativeapp.ui.player.osd.LiveOsdLogic.isSystemPassThrough(ev.nativeKeyEvent.keyCode)) return@onPreviewKeyEvent false
                // Fenêtre de code ou fiche programme ouverte : elles gèrent leurs propres touches.
                if (pinPending != null || infoOpen) return@onPreviewKeyEvent false
                // Panneau d'erreur affiché : ses boutons (Réessayer, Chaîne suivante, Fermer) reçoivent les touches. Avant, le
                // direct les interceptait (Bas zappait, Gauche/Droite « engageaient » des commandes masquées, OK ouvrait la liste) :
                // aucun bouton n'était sélectionnable à la télécommande.
                if (state.phase == Phase.ERROR && panel == Panel.None && !drawerOpen) return@onPreviewKeyEvent false
                // Touches média de la télécommande.
                when (ev.key) {
                    Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> {
                        touch()
                        val eng = session.engine
                        val wantPause = ev.key == Key.MediaPause || (ev.key == Key.MediaPlayPause && eng?.isPlaying != false)
                        val wantPlay = ev.key == Key.MediaPlay || (ev.key == Key.MediaPlayPause && !wantPause)
                        if (wantPause) { if (isLive && replayProg == null && !tsActive) startTimeshift() else eng?.pause() }
                        else if (wantPlay && eng != null && !eng.isPlaying) eng.play()
                        return@onPreviewKeyEvent true
                    }
                    Key.MediaFastForward, Key.MediaRewind -> {
                        touch()
                        val fwd = ev.key == Key.MediaFastForward
                        if (tsActive) tsJump(if (fwd) 30 else -30)
                        else if (!isLive) {
                            // Film / épisode : même défilement accéléré que Droite / Gauche (touches média : sans changer le focus).
                            val hiddenNow = !overlayVisible && panel == Panel.None && !drawerOpen
                            if (hiddenNow) focusBarOnShow = true
                            vodScrubPress(fwd, ev.nativeKeyEvent.repeatCount > 0)
                        }
                        return@onPreviewKeyEvent true
                    }
                    Key.MediaNext, Key.MediaPrevious -> {
                        if (ev.nativeKeyEvent.repeatCount == 0) mediaSkip(ev.key == Key.MediaNext) else touch()
                        return@onPreviewKeyEvent true
                    }
                    Key.Info -> if (panel == Panel.None && !drawerOpen) { touch(); infoOpen = true; return@onPreviewKeyEvent true }
                    else -> Unit
                }
                // [B2·zapping] chiffres 0-9 / pavé numérique, OK valide la saisie.
                if (isLive && panel == Panel.None && !drawerOpen) {
                    com.ultratv.tv.nativeapp.ui.player.zap.NumberEntry.digitOfKeyCode(ev.nativeKeyEvent.keyCode)?.let { d -> zap.digit(d) { u -> currentUrl = u }; return@onPreviewKeyEvent true }
                    if (zap.isEntering && (ev.key == Key.Enter || ev.key == Key.DirectionCenter || ev.key == Key.NumPadEnter)) { zap.commitNow(); return@onPreviewKeyEvent true }
                }
                val hidden = !overlayVisible && panel == Panel.None && !drawerOpen
                val okKey = ev.key == Key.DirectionCenter || ev.key == Key.Enter || ev.key == Key.NumPadEnter || ev.key == Key.ButtonSelect || ev.key == Key.ButtonA
                // Bouton « Passer l'intro » affiché (commandes masquées) : OK l'exécute au lieu d'afficher les commandes.
                if (hidden && okKey && skipOffer != null) { doSkip(); return@onPreviewKeyEvent true }
                if (isLive && panel == Panel.None && !drawerOpen) {
                    val code = ev.nativeKeyEvent.keyCode
                    val osdKey = when {
                        code == android.view.KeyEvent.KEYCODE_LAST_CHANNEL -> OsdKey.LAST_CHANNEL
                        // Touche TV (télécommandes Google TV, ex. Mecool G10) : liste des chaînes.
                        code == android.view.KeyEvent.KEYCODE_TV || ev.key == Key.Guide -> OsdKey.GUIDE
                        ev.key == Key.ChannelUp || ev.key == Key.PageUp -> OsdKey.CHANNEL_UP
                        ev.key == Key.ChannelDown || ev.key == Key.PageDown -> OsdKey.CHANNEL_DOWN
                        okKey -> OsdKey.OK
                        ev.key == Key.DirectionUp -> OsdKey.UP
                        ev.key == Key.DirectionDown -> OsdKey.DOWN
                        ev.key == Key.DirectionLeft -> OsdKey.LEFT
                        ev.key == Key.DirectionRight -> OsdKey.RIGHT
                        ev.key == Key.Menu -> OsdKey.MENU
                        ev.key == Key.Info -> OsdKey.INFO
                        else -> OsdKey.OTHER
                    }
                    // Décision pure (LiveOsdLogic) : OSD fermé, OK / Bas l'ouvrent, Haut zappe ; OSD ouvert, le focus de Compose circule.
                    when (val d = LiveOsdLogic.decide(osdKey, osdOpen = controlsEngaged, controlsHidden = hidden, tsActive = tsActive, errorShown = state.phase == Phase.ERROR, zapVertical = zapVertical)) {
                        // Touche « chaîne précédente » : rappel de la dernière chaîne regardée (Retour, lui, quitte le lecteur).
                        OsdDecision.RecallPrevious -> {
                            if (zap.hasPrevious()) { touch(); zap.recallPrevious { currentUrl = it } }   // chaîne verrouillée : code demandé (ParentalGuard)
                            else if (osdKey == OsdKey.LEFT) Toaster.show(O.noPreviousChannel)   // Gauche : rien à rappeler, on le dit
                            return@onPreviewKeyEvent true
                        }
                        OsdDecision.OpenChannels -> { drawerOpen = true; return@onPreviewKeyEvent true }
                        // Touches chaîne +/- : zap, quel que soit l'état de la surcouche.
                        is OsdDecision.Zap -> {
                            touch(); if (d.closeOsd) controlsEngaged = false
                            scope.launch { vm.zap(d.forward)?.let { currentUrl = it } }; return@onPreviewKeyEvent true
                        }
                        is OsdDecision.TimeshiftJump -> { tsJump(d.seconds); touch(); return@onPreviewKeyEvent true }
                        OsdDecision.OpenOsd -> { touch(); controlsEngaged = true; return@onPreviewKeyEvent true }
                        OsdDecision.Consume -> { touch(); return@onPreviewKeyEvent true }
                        OsdDecision.Pass -> Unit
                    }
                }
                // Film / épisode (jamais le direct ni le timeshift) : défilement accéléré de la position (SeekScrubLogic).
                if (!isLive && !tsActive && panel == Panel.None && !drawerOpen) {
                    val scrubKey = when {
                        ev.key == Key.DirectionLeft -> if (rtlLayout) SeekScrubLogic.Key.FORWARD else SeekScrubLogic.Key.BACK
                        ev.key == Key.DirectionRight -> if (rtlLayout) SeekScrubLogic.Key.BACK else SeekScrubLogic.Key.FORWARD
                        okKey -> SeekScrubLogic.Key.OK
                        else -> SeekScrubLogic.Key.OTHER
                    }
                    when (val a = SeekScrubLogic.decide(scrubKey, mediaKey = false, hidden = hidden, barFocused = barFocused, scrubbing = scrub != null)) {
                        is SeekScrubLogic.Action.Scrub -> {
                            if (a.focusBar) { focusBarOnShow = true; if (!hidden) runCatching { barFocus.requestFocus() } }
                            vodScrubPress(a.forward, ev.nativeKeyEvent.repeatCount > 0)
                            return@onPreviewKeyEvent true
                        }
                        SeekScrubLogic.Action.CommitNow -> { commitScrub(); return@onPreviewKeyEvent true }
                        SeekScrubLogic.Action.Pass -> Unit
                    }
                }
                touch()
                if (!hidden) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionUp -> if (isLive) { scope.launch { vm.zap(false)?.let { currentUrl = it } }; true } else false
                    Key.DirectionDown -> if (isLive) { scope.launch { vm.zap(true)?.let { currentUrl = it } }; true } else false
                    Key.DirectionLeft -> if (tsActive) { tsJump(-30); true } else if (!isLive) { session.engine?.let { it.seekTo((it.positionMs - 10_000).coerceAtLeast(0)) }; true } else false
                    Key.DirectionRight -> if (tsActive) { tsJump(30); true } else if (!isLive) { session.engine?.let { it.seekTo(it.positionMs + 10_000) }; true } else false
                    else -> true      // OK (VOD) / Info / Menu / autres : on affiche la surcouche des commandes
                }
            },
    ) {
        if (touch) {
            val dpPx = androidx.compose.ui.platform.LocalDensity.current.density
            val progressNow = System.currentTimeMillis()
            val prog = vm.nowProgramme.collectAsState().value
            val liveProgress = isLive && !tsActive
            val fraction: Float; val startLabel: String; val endLabel: String
            val snapNow = tsSnap
            if (tsActive && snapNow != null) { fraction = snapNow.fraction; startLabel = EpgClock.hm(progressNow - snapNow.windowSec * 1000L); endLabel = X.directMark }
            else if (liveProgress) {
                val st = prog?.startMs; val en = prog?.endMs
                fraction = if (st != null && en != null && en > st) ((progressNow - st).toFloat() / (en - st)).coerceIn(0f, 1f) else 0f
                startLabel = st?.let { EpgClock.hm(it) }.orEmpty(); endLabel = en?.let { EpgClock.hm(it) }.orEmpty()
            } else { fraction = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f; startLabel = playerTime(pos); endLabel = if (dur > 0) playerTime(dur) else "" }
            // Direct : mêmes boutons que la barre de l'OSD (ordre et libellés de OsdActions), en pilules tactiles ; VOD inchangée.
            val pillList = buildList {
                if (isLive) {
                    // Portrait : la liste des chaînes est sous la vidéo et le bandeau a ses propres boutons lecture / sauts.
                    osdActions.filter { !portrait || it.id !in PORTRAIT_HIDDEN }
                        .forEach { a -> add(com.ultratv.tv.nativeapp.ui.mobile.ControlPill(listOfNotNull(a.label, a.detail).joinToString(" · "), a.icon, { onOsdAction(a.id) }, a.active, a.fillIcon)) }
                } else {
                    add(com.ultratv.tv.nativeapp.ui.mobile.ControlPill(M.tracks, "M4 6h16M4 12h10M4 18h6", { panel = Panel.Tracks }))
                    add(com.ultratv.tv.nativeapp.ui.mobile.ControlPill(X.subsPill, com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Subs, { panel = Panel.Subtitles }))
                    add(com.ultratv.tv.nativeapp.ui.mobile.ControlPill(X.sleepPill, com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Moon, { sleepMenu = true }, active = sleepPhase != com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.IDLE))
                    add(com.ultratv.tv.nativeapp.ui.mobile.ControlPill(M.pip, com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Pip, { if (!context.enterPip()) Toaster.show(M.pipUnavailable) }))
                    add(com.ultratv.tv.nativeapp.ui.mobile.ControlPill(D.pPlayer, "M3 5h18v12H3zM8 21h8M12 17v4", { panel = Panel.Options }))
                }
            }
            val nextProg by vm.nextProgramme.collectAsState()
            val thenLine = if (isLive && !tsActive) ProgrammeInfo.thenLine(X.thenWord, nextProg, EpgClock::hm) else null
            val headTitle = if (isLive) (prog?.title ?: item?.title ?: title) else (item?.title ?: title)
            val badge = if (isLive) com.ultratv.tv.nativeapp.ui.mobile.liveBadgeText(D.live, null, item?.title ?: title) else null
            val videoArea: @Composable () -> Unit = {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    AndroidView(factory = { container.also { v -> (v.parent as? android.view.ViewGroup)?.removeView(v) } }, modifier = Modifier.fillMaxSize())
                    if (!com.ultratv.tv.nativeapp.ui.mobile.PipState.active) {
                        com.ultratv.tv.nativeapp.ui.mobile.GestureLayer(
                            isLive = isLive, modifier = Modifier.fillMaxSize(),
                            onTap = { if (overlayVisible) overlayVisible = false else touch() },
                            onDoubleTap = { zone ->
                                val d = com.ultratv.tv.nativeapp.ui.mobile.doubleTapSeekMs(zone, isLive && !tsActive)
                                if (d != null) { session.engine?.let { it.seekTo(com.ultratv.tv.nativeapp.ui.mobile.seekTarget(it.positionMs, d, it.durationMs)) }; hud = com.ultratv.tv.nativeapp.ui.mobile.GestureHud.Seek(d > 0) }
                                else if (zone == com.ultratv.tv.nativeapp.ui.mobile.TapZone.CENTER) togglePlay()
                            },
                            onDragStart = { role -> dragStartLevel = when (role) { com.ultratv.tv.nativeapp.ui.mobile.DragRole.BRIGHTNESS -> levels.brightness(); com.ultratv.tv.nativeapp.ui.mobile.DragRole.VOLUME -> levels.volume(); else -> 0f } },
                            onDrag = { role, total, h ->
                                if (role == com.ultratv.tv.nativeapp.ui.mobile.DragRole.BRIGHTNESS || role == com.ultratv.tv.nativeapp.ui.mobile.DragRole.VOLUME) {
                                    val lv = com.ultratv.tv.nativeapp.ui.mobile.levelAfterDrag(dragStartLevel, total, h)
                                    if (role == com.ultratv.tv.nativeapp.ui.mobile.DragRole.BRIGHTNESS) levels.setBrightness(lv) else levels.setVolume(lv)
                                    hud = com.ultratv.tv.nativeapp.ui.mobile.GestureHud.Level(role, lv)
                                }
                            },
                            onDragEnd = { role, total ->
                                if (role == com.ultratv.tv.nativeapp.ui.mobile.DragRole.ZAP) com.ultratv.tv.nativeapp.ui.mobile.zapFor(total, 80f * dpPx)?.let { dir ->
                                    hud = com.ultratv.tv.nativeapp.ui.mobile.GestureHud.Zap(dir > 0)
                                    scope.launch { vm.zap(dir > 0)?.let { currentUrl = it } }
                                }
                            },
                            onPinch = { sc -> val next = com.ultratv.tv.nativeapp.ui.mobile.aspectAfterPinch(aspect, sc); if (next != aspect) { aspect = next; hud = com.ultratv.tv.nativeapp.ui.mobile.GestureHud.Aspect(next) } },
                        )
                        if (state.phase == Phase.LOADING) LoadingVisual(item?.poster, item?.title ?: title)
                        BufferingReload(session, D, rootFocus)
                        if (state.phase == Phase.ERROR) ErrorPanel(
                            kind = state.error ?: PlayErrorKind.UNKNOWN, http = state.errorHttp, canNext = isLive, D = D,
                            onRetry = { session.retry() }, onNext = { scope.launch { vm.zap(true)?.let { currentUrl = it } } }, onClose = leave,
                        )
                        if (overlayVisible && state.phase != Phase.ERROR && !drawerOpen && panel == Panel.None) run {
                            // Direct paysage : l'OSD (étage haut, récents, pilules défilantes) remplace les commandes habituelles.
                            if (osdState != null && !portrait) LiveOsd(
                                state = osdState, focus = osdFocus, onAction = onOsdAction, onRecent = onOsdRecent, onNextAction = onOsdNext,
                                backDescription = M.a11yBack, onBack = leave,
                                minimal = !osdMore, onMore = { osdMore = true; touch() }, moreLabel = M.moreInfo, previousLabel = M.previousChannel, nextLabel = M.nextChannel,
                                onZap = { fwd -> touch(); scope.launch { vm.zap(fwd)?.let { currentUrl = it } } },
                                topEnd = if (lockedLandscape) ({ com.ultratv.tv.nativeapp.ui.mobile.PlayerRoundButton(com.ultratv.tv.nativeapp.ui.mobile.MobileIcons.Fullscreen, M.rotateHint) { context.lockOrientation(false) } }) else null,
                            ) else MobileControls(
                                isLive = isLive && !tsActive, badge = badge, title = headTitle, subtitle = thenLine, playing = playing,
                                fraction = fraction, startLabel = startLabel, endLabel = endLabel, seekable = !isLive && dur > 0, compact = portrait,
                                onBack = leave, onTogglePlay = togglePlay,
                                onSeekBy = { d -> if (tsActive) { tsJump((d / 1000).toInt()) } else session.engine?.let { it.seekTo(com.ultratv.tv.nativeapp.ui.mobile.seekTarget(it.positionMs, d, it.durationMs)) }; touch() },
                                onSeekTo = { f -> if (dur > 0) session.engine?.seekTo((dur * f).toLong()); touch() },
                                onSettings = { panel = Panel.Options }, pills = pillList, jumpSec = if (tsActive) 30 else 10,
                                onFullscreen = if (portrait) ({ context.lockOrientation(true) }) else if (lockedLandscape) ({ context.lockOrientation(false) }) else null,
                            )
                        }
                        GestureHudView(hud)
                    }
                }
            }
            if (portrait && !com.ultratv.tv.nativeapp.ui.mobile.PipState.active) {
                val queueEntries by vm.queue.collectAsState()
                Column(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f)) { videoArea() }
                    com.ultratv.tv.nativeapp.ui.mobile.PortraitInfo(
                        live = isLive, liveLabel = D.live, title = headTitle, subtitle = if (isLive) item?.title else null, pills = pillList,
                        entries = queueEntries, channelsLabel = M.channels, thenLine = thenLine,
                        onPick = { ch -> scope.launch { vm.zapTo(ch)?.let { currentUrl = it } } }, modifier = Modifier.weight(1f),
                    )
                }
            } else videoArea()
        } else {
        // takeVideoView : la vue vidéo peut venir de l'aperçu du Direct (changement de parent sans recharger le flux).
        // Bords de l'écran (overscan) : la vidéo reste bord à bord, les bandeaux du lecteur respectent la marge.
        AndroidView(factory = { session.takeVideoView("player") }, modifier = Modifier.fillMaxSize().bleedScreenEdges())

        // Chargement : visuel de la chaîne avec anneau de progression.
        if (state.phase == Phase.LOADING) LoadingVisual(item?.poster, item?.title ?: title)
        BufferingReload(session, D, rootFocus)
        if (state.phase == Phase.ERROR) ErrorPanel(
            kind = state.error ?: PlayErrorKind.UNKNOWN, http = state.errorHttp, canNext = isLive, D = D,
            onRetry = { session.retry() },
            onNext = { scope.launch { vm.zap(true)?.let { currentUrl = it } } },
            onClose = leave,
        )

        // Titre et sur-titre : « Série · S02E04 · Titre » → sur-titre « SÉRIE · S02E04 », titre de l'épisode ; film → sur-titre « FILM ».
        val rawTitle = item?.title ?: title
        val titleParts = rawTitle.split(" · ")
        val isEpisode = item?.kind == "EPISODE" && titleParts.size >= 3
        val vodTitle = if (isEpisode) titleParts.drop(2).joinToString(" · ") else rawTitle
        val vodKicker = if (isEpisode) "${titleParts[0]} · ${titleParts[1]}".uppercase() else if (item?.kind == "MOVIE") D.typeMovie.uppercase() else ""
        if (overlayVisible && state.phase != Phase.ERROR && !drawerOpen && panel == Panel.None) {
            if (!isLive) VodOverlay(
                title = vodTitle, kicker = vodKicker, episode = item?.kind == "EPISODE", badges = badges, pos = { pos }, dur = { dur }, speed = speed,
                buffered = { session.engine?.loadProgress() ?: -1L }, marks = vodMarks,
                onRestart = { session.engine?.seekTo(0L); touch() }, onDisplay = { panel = Panel.Display },
                labels = remember(X, S, D) { vodLabels(X, S, D) },
                playing = playing, loading = state.phase == Phase.LOADING, hasPrev = epNav.first, hasNext = epNav.second, sleepActive = sleepPhase != com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.IDLE,
                pauseFocus = pauseFocus, barFocus = barFocus, onBarFocus = { barFocused = it },
                scrubTarget = { scrub?.let { (it.target * 1000).toLong() } ?: -1L }, scrubDelta = { scrub?.let { SeekScrubLogic.fmtDelta(it.deltaSec) }.orEmpty() },
                onPrev = { stepEpisode(-1) }, onSeek = { d -> session.engine?.let { it.seekTo((it.positionMs + d).coerceAtLeast(0)) }; touch() },
                onToggle = { session.engine?.let { if (it.isPlaying) it.pause() else it.play() }; touch() },
                onNext = { stepEpisode(1) },
                onSubs = { panel = Panel.Subtitles }, onSleep = { sleepMenu = true }, onOptions = { panel = Panel.Options }, onAudio = { panel = Panel.Tracks },
            ) else if (osdState != null) LiveOsd(
                state = osdState, focus = osdFocus, onAction = onOsdAction, onRecent = onOsdRecent, onNextAction = onOsdNext,
                initialStage = OsdStage.CONTROLS, onStage = { osdStage = it }, moreLabel = M.moreInfo,
            )
        }
        }
        // TV : visible seulement commandes masquées (non focalisable, OK l'exécute). Tactile : toujours, au doigt.
        // Carte « Épisode suivant dans N s » (bas à droite, au-dessus de la barre quand elle est affichée).
        val nextShown = nextSecs > 0 && !drawerOpen && panel == Panel.None && !sleepMenu && !touch
        if (nextShown) nextInfo?.let { ni ->
            NextEpisodeCard(
                tag = D.episodeShort(ni.number), label = "${X.nextEpisode.uppercase()} · $nextSecs s", title = "${ni.number}. ${ni.title}".trimEnd('.', ' '),
                summary = ni.summary, image = ni.image, fraction = 1f - nextSecs.toFloat() / NEXT_CARD_SECONDS,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 72.design, bottom = if (overlayVisible) 330.design else 72.design),
            )
        }
        // TV : visible seulement commandes masquées (non focalisable, OK l'exécute). Tactile : toujours, au doigt.
        if (skipOffer != null && !drawerOpen && panel == Panel.None && !sleepMenu && (touch || !overlayVisible || !isLive)) SkipChip(
            label = when {
                skipOffer.toNextEpisode -> X.nextEpisode
                skipOffer.kind == com.ultratv.tv.nativeapp.data.skip.SkipKind.RECAP -> X.skipRecap
                skipOffer.kind == com.ultratv.tv.nativeapp.data.skip.SkipKind.CREDITS -> X.skipCredits
                else -> X.skipIntro
            },
            okHint = !touch, onClick = doSkip,
            modifier = Modifier.align(Alignment.BottomEnd).padding(
                end = if (touch) 96.design else 72.design,
                bottom = (if (touch) 150.design else if (overlayVisible && !isLive) 330.design else 96.design) + (if (nextShown) 168.design else 0.design),
            ),
        )
        zapPreview?.let { pv ->
            com.ultratv.tv.nativeapp.ui.player.zap.ZapNumberBox(pv, X, Modifier.align(Alignment.TopEnd).padding(top = 54.design, end = 96.design))
            com.ultratv.tv.nativeapp.ui.player.zap.ZapRecentStrip(zapRecent, item?.remoteId, X, Modifier.align(Alignment.BottomStart))
        }
        recordChoice?.let { opts ->
            val Dr = com.ultratv.tv.nativeapp.i18n.LocalDs.current
            val hm = { ms: Long -> com.ultratv.tv.nativeapp.ui.common.EpgClock.hm(ms) }
            com.ultratv.tv.nativeapp.ui.design.ChoiceDialog(Dr.recChoose, opts.map { o ->
                o to when (o.kind) {
                    LiveRecordOption.Kind.PROGRAMME_END -> Dr.recUntilEndTemplate.format(hm(o.endMs))
                    LiveRecordOption.Kind.DURATION -> Dr.recForTemplate.format(liveRecordDurationLabel(o.minutes))
                    LiveRecordOption.Kind.UNTIL -> Dr.recUntilTemplate.format(hm(o.endMs))
                    LiveRecordOption.Kind.MANUAL -> Dr.recManual
                }
            }, null, { o ->
                recordChoice = null
                vm.recordLive(o.minutes, if (o.kind == LiveRecordOption.Kind.MANUAL) Dr.recManual else S.recordingQueuedTemplate.format(hm(o.endMs)), Dr.recSingleConnection)
            }, { recordChoice = null })
        }
        if (infoOpen) InfoCard(vm, session, isLive, item?.title ?: title, dur, X, X.thenWord, onClose = { infoOpen = false })
        pinPending?.let { pp ->
            com.ultratv.tv.nativeapp.ui.parental.PinPromptDialog(
                title = pp.channel.title,
                onUnlocked = { vm.guard.grant()?.let { currentUrl = it }; touch() },
                onCancel = { vm.guard.cancel() },
            )
        }
        if (sleepMenu) com.ultratv.tv.nativeapp.ui.player.sleep.SleepMenu(
            X, vm.nowProgramme.collectAsState().value?.endMs, sleepTimer.choice != null,
            onPick = { c -> if (c == null) sleepTimer.cancel() else sleepTimer.arm(c, System.currentTimeMillis()); sleepMenu = false; touch() }, onClose = { sleepMenu = false },
        )
        if (sleepPhase == com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.WARNING && !sleepMenu) com.ultratv.tv.nativeapp.ui.player.sleep.AreYouThereDialog(
            X, sleepLeft, onStay = { sleepTimer.confirmPresence(System.currentTimeMillis()); sleepPhase = com.ultratv.tv.nativeapp.ui.player.sleep.SleepPhase.IDLE },
            onStop = { sleepTimer.arm(com.ultratv.tv.nativeapp.ui.player.sleep.SleepChoice.Minutes(0), 0L) },
        )
        if (statsOpen) StatsCard(session, D, Modifier.align(Alignment.TopEnd).padding(top = 220.design, end = 96.design))
        if (drawerOpen && isLive) LiveDrawer(vm = vm, onPick = { ch -> scope.launch { vm.zapTo(ch)?.let { currentUrl = it }; drawerOpen = false } }, onDismiss = { drawerOpen = false })
        if (panel == Panel.Subtitles) {
            val eng = session.engine
            var subTracks by remember { mutableStateOf(eng?.subtitleTracks().orEmpty()) }
            androidx.compose.runtime.LaunchedEffect(eng) { while (true) { kotlinx.coroutines.delay(1_000); eng?.subtitleTracks()?.let { subTracks = it } } }
            var needsRestart by remember { mutableStateOf(false) }
            val closeSubs = { panel = Panel.None; if (needsRestart) session.retry() }     // VLC : le style se fixe à la création du moteur
            com.ultratv.tv.nativeapp.ui.player.subtitles.SubtitlePanel(
                X, subVm, subTracks, delaySupported = eng?.kind == EngineKind.VLC, isMovie = item?.kind == "MOVIE", movieTitle = item?.title ?: title, isLive = isLive,
                onSelectTrack = { id -> eng?.selectSubtitle(id); subVm.setAutoOn(id != null); subTracks = subTracks.map { it.copy(selected = it.id == id) } },
                onStyle = { st -> if (eng?.applySubtitleStyle(st) == false) needsRestart = true; eng?.setSubtitleDelay(st.delayMs) },
                onDownloaded = { path -> if (eng?.addExternalSubtitle(path) == true) Toaster.ok(X.subtitleAdded) },
                onClose = closeSubs,
            )
        }
        if (panel == Panel.Options || panel == Panel.Tracks || panel == Panel.Display) PlayerSidePanel(
            initial = when (panel) { Panel.Tracks -> SideTab.TRACKS; Panel.Display -> SideTab.DISPLAY; else -> SideTab.PLAYER },
            title = item?.title ?: title, p = p, vm = vm, session = session, state = state, aspect = aspect, speed = speed, isLive = isLive, statsOpen = statsOpen, sleepActive = sleepDeadline > 0, D = D,
            onAspect = { aspect = it }, onSpeed = { speed = it }, onStats = { statsOpen = !statsOpen },
            onSleep = { min -> sleepDeadline = if (min > 0) System.currentTimeMillis() + min * 60_000L else 0L },
            onSwitch = { c -> session.switchTo(c) }, onBuffer = { b -> session.setBufferPreset(b) },
            onExternal = { runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).apply { setDataAndType(Uri.parse(currentUrl), "video/*"); flags = Intent.FLAG_ACTIVITY_NEW_TASK }, S.recordingsOpenWith)) } },
            onClose = { panel = Panel.None }, onSubsChoice = { subVm.setAutoOn(it) },
            onVariant = { ch -> scope.launch { vm.switchVariant(ch)?.let { currentUrl = it }; panel = Panel.None } })
    }
}

private fun Modifier.androidx_focusable() = this.focusable()

/** Boutons de la barre du Direct absents de la barre de pilules du mode portrait (déjà couverts par la vidéo et la liste). */
private val PORTRAIT_HIDDEN = setOf(OsdActionId.CHANNELS, OsdActionId.HISTORY, OsdActionId.PLAY_PAUSE, OsdActionId.JUMP_BACK, OsdActionId.JUMP_FORWARD)

/** Bouton « Passer l'intro » (maquette : pastille claire de 64 px en bas à droite, au-dessus de la vidéo). */
@Composable
private fun SkipChip(label: String, okHint: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(64.design).clip(CircleShape).background(Color(0xFFF4F5F7)).clickable(onClick = onClick)
            .padding(horizontal = 28.design),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DIcon("M5 5l7 7-7 7M13 5l7 7-7 7", 22.design, Color(0xFF0A0C10), strokeWidth = 2.2f)
        Text(label, color = Color(0xFF0A0C10), fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 20.spx, maxLines = 1,
            modifier = Modifier.padding(start = 12.design))
        if (okHint) Text("OK", color = Color(0xFF0A0C10), fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 16.spx,
            modifier = Modifier.padding(start = 16.design).clip(RoundedCornerShape(6.design)).background(Color(0x1F0A0C10)).padding(horizontal = 8.design, vertical = 2.design))
    }
}

/** Durée (s) pendant laquelle la carte « Épisode suivant dans N s » est affichée, avant la fin de l'épisode. */
private const val NEXT_CARD_SECONDS = 15

// ───────────────────────── Surcouche ─────────────────────────

/** Position / durée du lecteur, « 1:05:22 » ou « 4:07 », chiffres latins quelle que soit la locale par défaut. */
internal fun playerTime(ms: Long): String { val s = ms / 1000; val h = s / 3600; val m = s % 3600 / 60; val sec = s % 60; return if (h > 0) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, sec) else String.format(java.util.Locale.ROOT, "%d:%02d", m, sec) }

/** Valeur décimale des statistiques et du diagnostic (« 4,3 Mb/s » en français), dans la langue de l'appli, chiffres latins. */
internal fun statDecimal(locale: java.util.Locale, format: String, value: Double): String = String.format(locale, format, value)

/**
 * Chargement : l'image du programme (ou le logo) en plein écran, floutée et assombrie, le visuel net au centre,
 * le titre et une fine barre animée — au lieu d'une petite vignette dans un cadre sur fond noir.
 */
@Composable
private fun LoadingVisual(logo: String?, name: String) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // Flou plein écran affiché à CHAQUE zap, au moment où le décodeur démarre : réservé aux appareils qui le
        // rendent vraiment (API 31+, hors low-RAM), comme BlurredFill ; ailleurs un simple fond.
        val richBackdrop = !com.ultratv.tv.nativeapp.ui.common.LocalLowRam.current && android.os.Build.VERSION.SDK_INT >= 31
        if (richBackdrop && !logo.isNullOrBlank()) {
            coil3.compose.AsyncImage(
                model = coil3.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current).data(logo).size(320, 180).build(),
                contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(48.dp).alpha(0.45f),
            )
        }
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x660A0A0C), Color(0xE60A0A0C)))))
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(36.design)) {
            LogoBox(logo, name, Modifier.width(360.design).height(240.design), radius = 28, pad = 20, bg = Color(0x33FFFFFF))
            Text(name, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 40.spx, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 1200.design))
            androidx.compose.material3.LinearProgressIndicator(
                color = Ux.Accent, trackColor = Color(0x33FFFFFF),
                modifier = Modifier.width(320.design).height(6.design).clip(RoundedCornerShape(3.design)),
            )
        }
    }
}

@Composable
internal fun ErrorPanel(kind: PlayErrorKind, canNext: Boolean, D: DesignStrings, http: Int? = null, onRetry: () -> Unit, onNext: () -> Unit, onClose: () -> Unit) {
    // Chaque cas a un titre (la cause) et une aide (quoi faire) : jamais d'écran d'erreur sans explication.
    val case = PlayErrorText.case(kind, http)
    val code = PlayErrorText.code(case, http)
    val (title, hint) = when (case) {
        PlayErrorCase.UNREACHABLE -> D.errNetwork to D.errNetworkHint
        PlayErrorCase.SERVER_DOWN -> D.errServerDown to D.errServerDownHint
        PlayErrorCase.TOO_MANY -> D.errTooMany to D.errTooManyHint
        PlayErrorCase.REJECTED -> D.errRejected to D.errGenericHint
        PlayErrorCase.REFUSED -> D.errRefused to D.errRefusedHint
        PlayErrorCase.NO_LINK -> D.errNoLink to D.errNoLinkHint
        PlayErrorCase.PORTAL_REFUSED -> D.errPortalRefused to D.errPortalRefusedHint
        PlayErrorCase.NOT_FOUND -> D.errNotFound to D.errNotFoundHint
        PlayErrorCase.FORMAT -> D.errFormat to D.errFormatHint
        PlayErrorCase.DECODER -> D.errDecoder to D.errDecoderHint
        PlayErrorCase.NO_PICTURE -> D.errNoPicture to D.errDecoderHint
        PlayErrorCase.START_TIMEOUT -> D.errStartTimeout to D.errStartTimeoutHint
        PlayErrorCase.DRM_UNSUPPORTED -> D.errDrmUnsupported to D.errDrmUnsupportedHint
        PlayErrorCase.DRM_LICENSE -> D.errDrmLicense to D.errDrmLicenseHint
        PlayErrorCase.DRM_INVALID -> D.errDrmInvalid to D.errDrmInvalidHint
        PlayErrorCase.NO_RESPONSE -> D.errNoResponse to D.errGenericHint
    }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    Box(Modifier.fillMaxSize().background(Color(0xE60A0A0C)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.design), modifier = Modifier.widthIn(max = 1000.design)) {
            Text(title, color = Ux.Text, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 52.spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(hint, color = Ux.Text2, fontFamily = Manrope, fontSize = 26.spx, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            code?.let { Text(it, color = Ux.Text3, fontFamily = Manrope, fontSize = 20.spx, maxLines = 1) }
            Row(horizontalArrangement = Arrangement.spacedBy(24.design)) {
                PillButton(LocalDs.current.retry, onRetry, bg = Ux.Cta, weight = FontWeight.Bold, modifier = Modifier.focusRequester(first))
                if (canNext) PillButton(D.nextChannel, onNext)
                PillButton(D.close, onClose)
            }
        }
    }
}

@Composable
private fun StatsCard(session: PlaybackSession, D: DesignStrings, modifier: Modifier) {
    var s by remember { mutableStateOf(session.engine?.stats()) }
    LaunchedEffect(Unit) { while (true) { s = session.engine?.stats(); delay(1_000) } }
    val st by session.state.collectAsState()
    Column(modifier.width(520.design).clip(RoundedCornerShape(20.design)).background(Color(0xE60F0F12)).padding(28.design), verticalArrangement = Arrangement.spacedBy(8.design)) {
        Text(D.statsLabel.uppercase(), color = Ux.Text3, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 22.spx, letterSpacing = 2.sp(), maxLines = 1)
        val x = s
        fun row(k: String, v: String?) { }
        listOf(
            D.engine to (if (st.combo.engine == EngineKind.EXO) D.engineExo else D.engineVlc),
            D.decoding to (if (x?.hardwareDecoding == true) D.hardware else D.software),
            "↔" to (x?.resolution ?: "—"), "▶" to (x?.videoCodec ?: "—") + (x?.frameRate?.let { statDecimal(LocalDs.current.locale, " · %.0f fps", it.toDouble()) } ?: ""),
            "♪" to (x?.audioCodec ?: "—") + (x?.audioChannels?.let { " · ${it}ch" } ?: ""),
            D.bufferMemory to (x?.bufferedSeconds?.let { "$it s" } ?: "—"),
            "kbps" to (x?.videoBitrateKbps?.toString() ?: "—"), "⚠" to (x?.droppedFrames?.toString() ?: "—"),
        ).forEach { (k, v) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Ux.Text3, fontFamily = Manrope, fontSize = 22.spx, maxLines = 1)
                Text(v, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.SemiBold, fontSize = 22.spx, maxLines = 1)
            }
        }
    }
}

private fun Int.sp() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

// ───────────────────────── Panneau de réglages (maquette LecteurReglages) ─────────────────────────

/** Ligne d'option de 64 px : composant partagé [com.ultratv.tv.nativeapp.ui.design.ChoiceRow] (actif = ✓ + accent, indépendant du focus). */
@Composable
private fun OptionRow(label: String, hint: String?, selected: Boolean, onClick: () -> Unit) =
    com.ultratv.tv.nativeapp.ui.design.ChoiceRow(label, selected, onClick, hint = hint)

@Composable
private fun OptionGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.design)) {
        Text(title.uppercase(), color = Ux.Text3, fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 22.spx, letterSpacing = 2.sp(), maxLines = 1)
        Column(verticalArrangement = Arrangement.spacedBy(8.design)) { content() }
    }
}

@Composable
private fun PlayerSidePanel(
    initial: SideTab, title: String, p: UserPrefs, vm: PlayerViewModel, session: PlaybackSession, state: com.ultratv.tv.nativeapp.ui.player.engine.SessionState,
    aspect: AspectMode, speed: Float, isLive: Boolean, statsOpen: Boolean, sleepActive: Boolean, D: DesignStrings,
    onAspect: (AspectMode) -> Unit, onSpeed: (Float) -> Unit, onStats: () -> Unit, onSleep: (Int) -> Unit, onSwitch: (Combo) -> Unit, onBuffer: (BufferPreset) -> Unit,
    onExternal: () -> Unit, onClose: () -> Unit, onSubsChoice: (Boolean) -> Unit = {},
    onVariant: (com.ultratv.tv.nativeapp.data.db.ChannelEntity) -> Unit = {},
) {
    var tab by remember { mutableStateOf(initial) }
    val e = session.engine
    // Les pistes se découvrent à l'analyse du flux (parfois après l'ouverture du panneau) : liste relue tant qu'il est ouvert.
    var audio by remember { mutableStateOf(e?.audioTracks().orEmpty()) }
    var subs by remember { mutableStateOf(e?.subtitleTracks().orEmpty()) }
    androidx.compose.runtime.LaunchedEffect(e) { while (true) { audio = e?.audioTracks().orEmpty(); subs = e?.subtitleTracks().orEmpty(); kotlinx.coroutines.delay(1_000) } }
    val labels = listOf(SideTab.TRACKS to D.pTracks, SideTab.DISPLAY to D.pDisplay, SideTab.PLAYER to D.pPlayer, SideTab.STATS to D.statsShort)
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    ModalFocusScope(onBack = onClose, modifier = Modifier.background(androidx.compose.ui.graphics.Color.Transparent), contentAlignment = Alignment.CenterEnd) {
        // Tactile : toucher à côté du panneau le ferme.
        if (touch) Box(Modifier.matchParentSize().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, onClick = onClose))
        Column(
            Modifier.fillMaxHeight().then(if (touch) Modifier.width(360.dp) else Modifier.width(640.design)).background(Ux.Rail).border(1.design, Ux.Surface2).padding(horizontal = 56.design, vertical = 54.design),
            verticalArrangement = Arrangement.spacedBy(22.design),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.design), modifier = if (touch) Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()) else Modifier) {
                labels.forEach { (t, l) ->
                    val sel = t == tab
                    // Onglet courant : fond surface + texte accent gras + soulignement accent ; focus : fond clair (comme partout).
                    // Avant, l'onglet courant ÉTAIT un fond clair : impossible de le distinguer de l'onglet focalisé.
                    FocusSurface(onClick = { tab = t }, shape = RoundedCornerShape(26.design), bg = if (sel) Ux.Surface2 else Ux.Surface, ringWidth = 4.design, focusedScale = 1f, modifier = Modifier.height(52.designT)) { f ->
                        Box(Modifier.height(52.designT).padding(horizontal = 18.design), contentAlignment = Alignment.Center) {
                            Text(l, color = if (f) Ux.TextOnLight else if (sel) Ux.AccentInk else Ux.Text2, fontFamily = Manrope, fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 22.spx, maxLines = 1)
                            if (sel) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.design).width(28.design).height(4.design).clip(RoundedCornerShape(2.design)).background(if (f) Ux.TextOnLight else Ux.Accent))
                        }
                    }
                }
            }
            Text(D.forThisChannel(title), color = Ux.Text3, fontFamily = Manrope, fontSize = 22.spx, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(22.design)) {
                when (tab) {
                    SideTab.TRACKS -> {
                        OptionGroup(D.audio) {
                            if (audio.isEmpty()) OptionRow("—", null, false) {}
                            audio.forEach { t -> OptionRow(t.label, null, t.selected) { session.selectAudio(t.id); onClose() } }
                        }
                        OptionGroup(D.subtitles) {
                            OptionRow(D.off, null, subs.none { it.selected }) { e?.selectSubtitle(null); onSubsChoice(false); onClose() }
                            subs.forEach { t -> OptionRow(t.label, null, t.selected) { e?.selectSubtitle(t.id); onSubsChoice(true); onClose() } }
                            // Direct sans aucune piste (ex. chaîne sans sous-titres codés) : on l'explique au lieu de laisser un « Off » seul.
                            if (isLive && subs.isEmpty()) Text(com.ultratv.tv.nativeapp.ui.player.playerExtras().liveNoSubtitles, color = Ux.Text3, fontFamily = Manrope, fontSize = 20.spx, lineHeight = 26.spx, maxLines = 5)
                        }
                    }
                    SideTab.DISPLAY -> {
                        OptionGroup(D.pDisplay) {
                            listOf(AspectMode.FIT to D.aspectFit, AspectMode.FILL to D.aspectFill, AspectMode.ZOOM to D.aspectZoom, AspectMode.R16_9 to "16:9", AspectMode.R4_3 to "4:3")
                                .forEach { (m, l) -> OptionRow(l, null, aspect == m) { onAspect(m) } }
                        }
                        if (!isLive) OptionGroup(D.speed) { listOf(0.5f, 1f, 1.25f, 1.5f, 2f).forEach { v -> OptionRow("${v}x", null, speed == v) { onSpeed(v) } } }
                        // La minuterie n'a rien à faire ici : elle a sa propre pilule « Veille » dans la barre du lecteur.
                    }
                    SideTab.PLAYER -> {
                        // Direct : les autres qualités de la chaîne en cours (#347).
                        val playing by vm.current.collectAsState()
                        val variants by androidx.compose.runtime.produceState(emptyList<com.ultratv.tv.nativeapp.data.db.ChannelEntity>(), playing?.remoteId) { value = if (isLive) vm.liveVariants() else emptyList() }
                        if (variants.size > 1) OptionGroup(D.otherQualities) {
                            val names = remember(variants) { com.ultratv.tv.nativeapp.ui.live.variantChoiceLabels(variants) }
                            variants.forEachIndexed { i, v -> val on = v.remoteId == playing?.remoteId; OptionRow(names[i], null, on) { if (!on) onVariant(v) } }
                        }
                        val engineName = if (state.combo.engine == EngineKind.EXO) D.engineExo else D.engineVlc
                        OptionGroup(D.engine) {
                            OptionRow(D.auto, if (p.playerEngine == "auto") engineName else null, p.playerEngine == "auto") { vm.setEngine("auto") }
                            OptionRow(D.engineExo, null, p.playerEngine == "exo") { vm.setEngine("exo"); onSwitch(Combo(EngineKind.EXO, state.combo.decoder)) }
                            if (!state.isProtected) OptionRow(D.engineVlc, D.vlcHint, p.playerEngine == "vlc") { vm.setEngine("vlc"); onSwitch(Combo(EngineKind.VLC, state.combo.decoder)) }
                        }
                        OptionGroup(D.decoding) {
                            OptionRow(D.auto, if (p.decoderMode == "auto") (if (state.combo.decoder == DecoderMode.SOFTWARE) D.software else D.hardware) else null, p.decoderMode == "auto") { vm.setDecoder("auto"); onSwitch(Combo(state.combo.engine, DecoderMode.AUTO)) }
                            OptionRow(D.hardware, null, p.decoderMode == "hw") { vm.setDecoder("hw"); onSwitch(Combo(state.combo.engine, DecoderMode.HARDWARE)) }
                            OptionRow(D.software, D.softwareHint, p.decoderMode == "sw") { vm.setDecoder("sw"); onSwitch(Combo(state.combo.engine, DecoderMode.SOFTWARE)) }
                        }
                        OptionGroup(D.bufferMemory) {
                            listOf(BufferPreset.AUTO to D.auto, BufferPreset.LOW_LATENCY to D.bufLow, BufferPreset.BALANCED to D.bufBalanced, BufferPreset.STABLE to D.bufStable)
                                .forEach { (b, l) -> OptionRow(l, null, state.bufferPreset == b) { onBuffer(b) } }
                        }
                        if (!state.isProtected) OptionRow(LocalStrings.current.playerExternal, null, false, onExternal)
                        // Reprise sur un autre appareil du compte : l'autre appareil demande confirmation avant de lancer quoi que ce soit.
                        val others = remember { vm.handoffDevices() }
                        if (others.isNotEmpty()) OptionGroup(D.handoffSend) {
                            others.forEach { dev ->
                                OptionRow(com.ultratv.tv.nativeapp.data.config.CloudSyncLogic.deviceDisplayName(dev), null, false) {
                                    vm.sendHandoff(dev, e?.positionMs ?: 0L) { r ->
                                        when (r) {
                                            is com.ultratv.tv.nativeapp.data.config.HandoffSend.Sent -> Toaster.ok(D.handoffSent(com.ultratv.tv.nativeapp.data.config.CloudSyncLogic.deviceDisplayName(dev)))
                                            is com.ultratv.tv.nativeapp.data.config.HandoffSend.NoSource -> Toaster.err(D.handoffNoSource)
                                            is com.ultratv.tv.nativeapp.data.config.HandoffSend.Failed -> Toaster.err(D.handoffFailed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    SideTab.STATS -> {
                        OptionRow(D.statsLabel + " · " + D.onVideo, null, statsOpen, onStats)
                        StatsRows(session, D)
                        StreamDiagnosticBlock(session, D)
                    }
                }
            }
            val backToAuto: () -> Unit = {
                vm.setEngine("auto"); vm.setDecoder("auto"); onBuffer(BufferPreset.AUTO)
                onSwitch(Combo(state.combo.engine, DecoderMode.AUTO))
            }
            if (tab == SideTab.PLAYER) PillButton(D.backToAuto, onClick = backToAuto, heightPx = 64, hPadPx = 36, fontPx = 22, weight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
            else PillButton(D.close, onClose, heightPx = 64, hPadPx = 36, fontPx = 22, weight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StatsRows(session: PlaybackSession, D: DesignStrings) {
    var s by remember { mutableStateOf(session.engine?.stats()) }
    LaunchedEffect(Unit) { while (true) { s = session.engine?.stats(); delay(1_000) } }
    val st by session.state.collectAsState()
    val x = s
    Column(verticalArrangement = Arrangement.spacedBy(10.design)) {
        listOf(
            D.engine to (if (st.combo.engine == EngineKind.EXO) D.engineExo else D.engineVlc),
            D.decoding to (if (x?.hardwareDecoding == true) D.hardware else D.software),
            D.statResolution to (x?.resolution ?: "—") + (x?.frameRate?.let { statDecimal(D.locale, " · %.0f", it.toDouble()) } ?: ""),
            D.statCodec to (x?.videoCodec ?: "—"),
            D.statAudio to (x?.audioCodec ?: "—") + (x?.audioChannels?.let { " · ${it}ch" } ?: ""),
            D.bufferMemory to (x?.bufferedSeconds?.let { "$it s" } ?: "—"),
            D.statBitrate to (x?.videoBitrateKbps?.let { statDecimal(D.locale, "%.1f Mb/s", it / 1000.0) } ?: "—"),
            D.statDropped to (x?.droppedFrames?.toString() ?: "—"),
        ).forEach { (k, v) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Ux.Text3, fontFamily = Manrope, fontSize = 22.spx, maxLines = 1)
                Text(v, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 22.spx, maxLines = 1)
            }
        }
    }
}

/**
 * Diagnostic du flux en cours : classement, cause probable, mesures et « Copier le rapport » (sans identifiants).
 * Lecture seule des mesures du lecteur, relues chaque seconde tant que l'onglet est ouvert : aucune requête réseau ajoutée.
 */
@Composable
private fun StreamDiagnosticBlock(session: PlaybackSession, D: DesignStrings) {
    val X = playerExtras()
    val ctx = LocalContext.current
    var d by remember { mutableStateOf(session.diagnosticInput()) }
    LaunchedEffect(Unit) { while (true) { d = session.diagnosticInput(); delay(1_000) } }
    val g = StreamDiagnostic.grade(d)
    val color = when (g) {
        StreamDiagnostic.Grade.GOOD -> androidx.compose.ui.graphics.Color(0xFF3DDC84)
        StreamDiagnostic.Grade.FAIR -> androidx.compose.ui.graphics.Color(0xFFFFB020)
        StreamDiagnostic.Grade.POOR -> Ux.Err
        StreamDiagnostic.Grade.UNKNOWN -> Ux.Text3
    }
    val top = d.variants.maxByOrNull { it.height }
    val low = d.variants.minByOrNull { it.height }
    val playedH = d.resolution?.substringAfter('×', "")?.toIntOrNull()
    Column(Modifier.padding(top = 18.design), verticalArrangement = Arrangement.spacedBy(10.design)) {
        Text(X.diagTitle.uppercase(), color = Ux.Text3, fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 22.spx, letterSpacing = 2.sp(), maxLines = 1)
        Text(X.diagGrade(g), color = color, fontFamily = Manrope, fontWeight = FontWeight.ExtraBold, fontSize = 30.spx, maxLines = 1)
        Text(X.diagCause(StreamDiagnostic.cause(d)), color = Ux.Text2, fontFamily = Manrope, fontSize = 22.spx)
        listOf(
            X.diagFirstFrame to (d.firstFrameMs?.let { statDecimal(D.locale, "%.1f s", it / 1000.0) } ?: "—"),
            X.diagThroughput to (StreamInfoFormat.bitrate(d.bandwidthKbps) ?: "—"),
            X.diagVariant to (if (top != null && low != null) "${playedH ?: "?"}p · ${low.height}p–${top.height}p" else (playedH?.let { "${it}p" } ?: "—")),
            X.diagRebuffers to "${d.rebufferCount} · " + statDecimal(D.locale, "%.1f s", d.rebufferTotalMs / 1000.0),
            X.diagErrors to (if (d.errors.isEmpty()) X.diagNone else d.errors.joinToString(", ") { it.kind.name + (it.http?.let { h -> " $h" } ?: "") }),
            D.engine to (d.engine + if (d.fellBack) " · " + X.diagFallback else ""),
        ).forEach { (k, v) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(k, color = Ux.Text3, fontFamily = Manrope, fontSize = 22.spx, maxLines = 1)
                Text(v, color = Ux.Text, fontFamily = Manrope, fontWeight = FontWeight.Bold, fontSize = 22.spx, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        PillButton(X.diagCopy, {
            val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("Ultra TV", StreamDiagnostic.report(session.diagnosticInput(), com.ultratv.tv.nativeapp.BuildConfig.VERSION_NAME)))
            Toaster.ok(X.diagCopied)
        }, heightPx = 64, hPadPx = 36, fontPx = 22, weight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
    }
}

/** Masquage de la surcouche sans touche : bandeau (et VOD) / OSD complet du direct. */
private const val OSD_HIDE_BANNER_MS = 5_000L
private const val OSD_HIDE_FULL_MS = 8_000L


/** Durée d'un enregistrement du direct (pure, testée) : fin du programme + 10 min, bornée à [15 ; 360] ; sans guide, 240. */
internal fun liveRecordMinutes(nowMs: Long, programmeEndMs: Long?): Int =
    if (programmeEndMs == null || programmeEndMs <= nowMs) 240
    else (((programmeEndMs - nowMs) / 60_000L).toInt() + 10).coerceIn(15, 360)

/** Choix proposé avant d'enregistrer le direct. [endMs] = heure de fin affichée ; [minutes] = durée transmise à l'enregistreur. */
internal data class LiveRecordOption(val kind: Kind, val minutes: Int, val endMs: Long) {
    enum class Kind { PROGRAMME_END, DURATION, UNTIL, MANUAL }
}

/** Arrêt manuel : plafond de sécurité (le stockage ne doit pas se remplir si on oublie d'arrêter). */
internal const val LIVE_RECORD_MANUAL_MAX_MIN = 480

/**
 * Options d'enregistrement du direct (pure, testée) : fin du programme (guide connu), 30 min, 1 h, 2 h, 3 h, jusqu'aux trois
 * prochaines heures pleines, puis arrêt manuel.
 */
internal fun liveRecordOptions(nowMs: Long, programmeEndMs: Long?, zone: java.util.TimeZone = java.util.TimeZone.getDefault()): List<LiveRecordOption> {
    val out = ArrayList<LiveRecordOption>()
    if (programmeEndMs != null && programmeEndMs > nowMs) {
        val m = liveRecordMinutes(nowMs, programmeEndMs)
        out += LiveRecordOption(LiveRecordOption.Kind.PROGRAMME_END, m, programmeEndMs)
    }
    for (m in intArrayOf(30, 60, 120, 180)) out += LiveRecordOption(LiveRecordOption.Kind.DURATION, m, nowMs + m * 60_000L)
    val hour = 3_600_000L
    val offset = zone.getOffset(nowMs).toLong()
    // Prochaine heure pleine locale au moins 15 min plus tard, puis les deux suivantes.
    var t = ((nowMs + offset) / hour + 1) * hour - offset
    if (t - nowMs < 15 * 60_000L) t += hour
    repeat(3) { out += LiveRecordOption(LiveRecordOption.Kind.UNTIL, ((t - nowMs + 59_999) / 60_000L).toInt(), t); t += hour }
    out += LiveRecordOption(LiveRecordOption.Kind.MANUAL, LIVE_RECORD_MANUAL_MAX_MIN, nowMs + LIVE_RECORD_MANUAL_MAX_MIN * 60_000L)
    return out
}

/** « 30 min », « 1 h », « 2 h »… */
internal fun liveRecordDurationLabel(minutes: Int): String = if (minutes < 60) "$minutes min" else if (minutes % 60 == 0) "${minutes / 60} h" else "${minutes / 60} h ${minutes % 60}"

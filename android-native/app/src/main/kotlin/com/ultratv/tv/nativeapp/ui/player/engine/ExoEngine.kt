package com.ultratv.tv.nativeapp.ui.player.engine

import android.app.Activity
import android.content.Context
import android.view.View
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

/** Client des flux quand un DNS personnalisé est choisi : partagé (pool de connexions), redirections http↔https suivies. */
private val streamClient: okhttp3.OkHttpClient by lazy {
    okhttp3.OkHttpClient.Builder()
        .dns(com.ultratv.tv.nativeapp.data.net.dns.AppDns)
        .followRedirects(true).followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
}

/** Moteur Media3 / ExoPlayer. Décodage : matériel (extensions OFF), logiciel (FFmpeg audio + codecs logiciels), auto. */
@UnstableApi
class ExoEngine(private val ctx: Context, override val config: EngineConfig) : PlayerEngine {
    override val kind = EngineKind.EXO
    private val _events = MutableSharedFlow<EngineEvent>(extraBufferCapacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val events: Flow<EngineEvent> = _events

    /** Mesureur de débit du lecteur (diagnostic du flux : débit réellement reçu). */
    private var bandwidthMeter: androidx.media3.exoplayer.upstream.BandwidthMeter? = null

    /** Octets reçus du réseau et sauts d'horodatage du flux : signaux fiables de la détection de gel du direct. */
    private val bytesIn = java.util.concurrent.atomic.AtomicLong(0L)
    private val jumps = java.util.concurrent.atomic.AtomicLong(0L)
    private val transferCounter = object : androidx.media3.datasource.TransferListener {
        override fun onTransferInitializing(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
        override fun onTransferStart(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
        override fun onBytesTransferred(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean, bytesTransferred: Int) {
            if (isNetwork) bytesIn.addAndGet(bytesTransferred.toLong())
        }
        override fun onTransferEnd(source: androidx.media3.datasource.DataSource, dataSpec: androidx.media3.datasource.DataSpec, isNetwork: Boolean) {}
    }

    private val player: ExoPlayer
    // TextureView : le type de surface d'une PlayerView ne se règle qu'à l'inflation (attribut app:surface_type).
    private val playerView: PlayerView = (
        if (config.textureView) android.view.LayoutInflater.from(ctx).inflate(com.ultratv.tv.nativeapp.R.layout.exo_texture_player_view, null) as PlayerView
        else PlayerView(ctx)
    ).apply { useController = false; setKeepContentOnPlayerReset(false) }
    override val view: View get() = playerView

    private val hardwareFirst = MediaCodecSelector { mime, secure, tunneling ->
        val all = MediaCodecUtil.getDecoderInfos(mime, secure, tunneling)
        val hw = all.filter { !it.softwareOnly }
        if (hw.isNotEmpty()) hw else all
    }
    private val softwareFirst = MediaCodecSelector { mime, secure, tunneling ->
        MediaCodecUtil.getDecoderInfos(mime, secure, tunneling).sortedBy { if (it.softwareOnly) 0 else 1 }
    }

    /** Écouteur gardé en champ : retiré AVANT la libération (aucun événement d'un lecteur en cours de destruction). */
    /** Voies CC (CEA-608/708) dont des données ont réellement été reçues : seules celles-ci sont proposées. */
    private val ccProbe = LiveCaptions.CcProbe()

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            when (state) {
                Player.STATE_BUFFERING -> _events.tryEmit(EngineEvent.Buffering)
                Player.STATE_READY -> _events.tryEmit(EngineEvent.Ready)
                Player.STATE_ENDED -> _events.tryEmit(EngineEvent.Ended)
            }
        }
        override fun onRenderedFirstFrame() { firstFrameRendered = true; _events.tryEmit(EngineEvent.FirstFrame); applyFrameRate() }
        override fun onPlayerError(error: PlaybackException) {
            val status = (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode
            val cur = player.currentMediaItem?.localConfiguration
            val u = lastUrl
            if (u != null && HlsRetry.shouldRetry(error.errorCode, cur?.mimeType, hlsRetried)) {
                hlsRetried = true
                // Même position (film déjà avancé) et même état lecture / pause qu'au moment de l'erreur.
                val keepPlaying = player.playWhenReady
                val at = if (config.isLive) lastStartMs else maxOf(lastStartMs, player.currentPosition)
                com.ultratv.tv.nativeapp.UtvLog.i(com.ultratv.tv.nativeapp.UtvLog.PLAY, "conteneur inconnu : nouvel essai en HLS url=${com.ultratv.tv.nativeapp.UtvLog.maskUrl(u)}")
                openItem(MediaItem.Builder().setUri(u).setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8).apply {
                    if (config.isLive) setLiveConfiguration(MediaItem.LiveConfiguration.Builder().setTargetOffsetMs(config.buffer.liveOffsetMs).build())
                }.build(), at, keepPlaying)
                return
            }
            com.ultratv.tv.nativeapp.UtvLog.e(com.ultratv.tv.nativeapp.UtvLog.PLAY, "erreur lecture moteur=exo code=${error.errorCodeName} http=${status ?: "-"} cause=${error.cause?.javaClass?.simpleName ?: "-"} url=${com.ultratv.tv.nativeapp.UtvLog.maskUrl(player.currentMediaItem?.localConfiguration?.uri?.toString())} vidéo=${player.videoFormat?.sampleMimeType ?: "-"} audio=${player.audioFormat?.sampleMimeType ?: "-"}")
            _events.tryEmit(EngineEvent.Error(PlaybackPlanner.classifyExo(error.errorCode, status), status))
        }
        override fun onVideoSizeChanged(videoSize: VideoSize) { applyFrameRate() }   // sans effet avant la première image rendue
        // Les pistes ne sont connues qu'une fois le conteneur analysé (et peuvent arriver plus tard) : le choix
        // automatique se refait à chaque changement, tant que l'utilisateur n'a rien choisi à la main.
        override fun onTracksChanged(tracks: androidx.media3.common.Tracks) { autoSelectTracks(); forceHighestVideo(); detectHdr(tracks) }
    }

    /** Hauteur choisie appliquée à toute la zone des sous-titres (marge basse de la vue, voir CaptionSpec.areaLiftFraction). */
    private var subLiftFraction = 0f
    private val subLiftOnLayout = View.OnLayoutChangeListener { v, _, top, _, bottom, _, oldTop, _, oldBottom ->
        if (bottom - top != oldBottom - oldTop) liftSubtitles(v)
    }

    init {
        val b = config.buffer
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(b.minMs, b.maxMs.coerceAtLeast(b.minMs), b.startMs, b.rebufferMs)
            .setTargetBufferBytes(b.maxBytes)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        // Direct : délais courts — une chaîne morte ou un serveur qui ne répond plus est détecté vite, puis la
        // session se reconnecte toute seule (avant : 10 s + 1,5 s + 10 s avant l'écran d'erreur).
        val connectMs = if (config.isLive) 6_000 else 10_000
        val readMs = if (config.isLive) 8_000 else 15_000
        // DNS personnalisé (Réglages › Lecture › Réseau) : les flux passent par OkHttp avec ce DNS. DNS du système :
        // DefaultHttpDataSource, inchangé. Les deux lèvent les mêmes InvalidResponseCodeException (classement des erreurs).
        val http: androidx.media3.datasource.DataSource.Factory =
            if (com.ultratv.tv.nativeapp.data.net.dns.AppDns.settings.value.mode != com.ultratv.tv.nativeapp.data.net.dns.DnsMode.SYSTEM) {
                androidx.media3.datasource.okhttp.OkHttpDataSource.Factory(
                    streamClient.newBuilder()
                        .connectTimeout(connectMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
                        .readTimeout(readMs.toLong(), java.util.concurrent.TimeUnit.MILLISECONDS)
                        .build(),
                ).setUserAgent(config.userAgent).setDefaultRequestProperties(config.headers).setTransferListener(transferCounter)
            } else {
                DefaultHttpDataSource.Factory().setUserAgent(config.userAgent).setDefaultRequestProperties(config.headers).setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(connectMs).setReadTimeoutMs(readMs).setTransferListener(transferCounter)
            }
        // En-têtes propres au flux protégé en cours (user-agent / referrer de la playlist), ajoutés à chaque requête.
        val dataSources = androidx.media3.datasource.ResolvingDataSource.Factory(
            androidx.media3.datasource.DefaultDataSource.Factory(ctx, http),
        ) { spec -> val h = streamHeaders; if (h.isEmpty()) spec else spec.withAdditionalHeaders(h) }
        val defaultDrm = androidx.media3.exoplayer.drm.DefaultDrmSessionManagerProvider()
        // Extracteurs : MPEG-TS avec sous-titres codés (CEA-608) déclarés et sondés — voir [LiveCaptions].
        val mediaSources = DefaultMediaSourceFactory(ctx, LiveCaptions.extractorsFactory(ccProbe)).setDataSourceFactory(dataSources)
            .setDrmSessionManagerProvider { item ->
                // ClearKey à clés locales : réponse de licence construite sur l'appareil, aucune requête réseau de licence.
                val local = item.localConfiguration?.tag as? LocalClearKey
                if (local != null) androidx.media3.exoplayer.drm.DefaultDrmSessionManager.Builder()
                    .setUuidAndExoMediaDrmProvider(C.CLEARKEY_UUID, androidx.media3.exoplayer.drm.FrameworkMediaDrm.DEFAULT_PROVIDER)
                    .build(androidx.media3.exoplayer.drm.LocalMediaDrmCallback(local.licenseJson))
                else defaultDrm.get(item)
            }
        val renderers = AudioOnlyFfmpegRenderersFactory(ctx).apply {
            setEnableDecoderFallback(true)
            when (config.decoder) {
                // « Matériel » ne concerne que la VIDÉO : l'audio garde FFmpeg (AC-3, E-AC-3, MP2…), comme en logiciel. Avec FFmpeg
                // coupé, l'audio partait au décodeur du système ; sur certains boîtiers (Google TV Streamer) il bloquait l'horloge :
                // une seconde d'image puis gel, alors que le mode Logiciel jouait.
                DecoderMode.HARDWARE -> { setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER); setMediaCodecSelector(hardwareFirst) }
                DecoderMode.SOFTWARE -> { setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER); setMediaCodecSelector(softwareFirst) }
                DecoderMode.AUTO -> setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            }
        }
        // Débit initial : ExoPlayer démarre à ~1-2 Mb/s sans mesure (donc la variante la plus basse, 240p-360p) ; voir [TrackPolicy].
        val bandwidth = androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.Builder(ctx)
            .setInitialBitrateEstimate(TrackPolicy.initialBitrateEstimate(config.maxVideoBitrateBps, config.maxQuality)).build()
        bandwidthMeter = bandwidth
        // Montée de qualité plus tôt (4 s de tampon au lieu de 10 s) ; le reste de l'adaptation est celui de Media3.
        val trackSelector = androidx.media3.exoplayer.trackselection.DefaultTrackSelector(
            ctx, androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection.Factory(TrackPolicy.MIN_INCREASE_BUFFER_MS, 25_000, 25_000, 0.7f),
        )
        player = ExoPlayer.Builder(ctx, renderers).setLoadControl(loadControl).setMediaSourceFactory(mediaSources)
            .setBandwidthMeter(bandwidth).setTrackSelector(trackSelector)
            // Libération : le fil principal n'attend plus (500 ms par défaut) que le fil de lecture d'ExoPlayer ait détruit
            // les décodeurs — voir [release].
            .setReleaseTimeoutMs(RELEASE_WAIT_MS)
            // Flux média explicite (le volume du casque / des touches s'applique) ; le focus audio reste géré comme avant.
            .setAudioAttributes(androidx.media3.common.AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), false)
            // Casque débranché / Bluetooth coupé : pause au lieu de continuer sur le haut-parleur.
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
            playWhenReady = true
            addListener(listener)
            // HDR annoncé tard (paramètres de séquence lus après la sélection des pistes, flux TS / HLS) : format d'entrée
            // de la vidéo, puis format réellement sorti par le décodeur (transfert ST 2084 / HLG), en plus des pistes.
            addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
                override fun onVideoInputFormatChanged(
                    eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime, format: androidx.media3.common.Format,
                    decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
                ) { signalHdr(HdrOutput.contentKind(format.colorInfo?.colorTransfer, format.sampleMimeType)) }
                // Horodatages du flux qui sautent (fournisseur qui relance son flux) : compté pour la détection de gel
                // (ce n'en est pas un) et journalisé une ligne par saut, sans adresse. Voir [JumpTolerantAudioSink].
                override fun onAudioSinkError(eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime, audioSinkError: Exception) {
                    val d = audioSinkError as? androidx.media3.exoplayer.audio.AudioSink.UnexpectedDiscontinuityException ?: return
                    val n = jumps.incrementAndGet()
                    android.util.Log.i("UltraPlay", TimestampJumpLog.line(d.expectedPresentationTimeUs, d.actualPresentationTimeUs, n, config.isLive))
                }
            })
            setVideoFrameMetadataListener { presentationTimeUs, _, format, mediaFormat ->
                // Cadence réelle (AFR) : horodatages des images rendues, tant qu'aucune mesure n'est prête.
                if (config.autoFrameRate && !fpsMeasured) {
                    fpsEstimator.add(presentationTimeUs)
                    if (fpsEstimator.estimate() != null) { fpsMeasured = true; mainHandler.post { applyFrameRate() } }
                }
                if (hdrSignalled) return@setVideoFrameMetadataListener
                val transfer = mediaFormat?.takeIf { it.containsKey(android.media.MediaFormat.KEY_COLOR_TRANSFER) }
                    ?.getInteger(android.media.MediaFormat.KEY_COLOR_TRANSFER)
                // MediaFormat.COLOR_TRANSFER_ST2084 = 6, COLOR_TRANSFER_HLG = 7 : mêmes valeurs que Media3 (HdrOutput).
                signalHdr(HdrOutput.contentKind(transfer ?: format.colorInfo?.colorTransfer, format.sampleMimeType))
            }
        }
        playerView.player = player
        playerView.subtitleView?.apply { setApplyEmbeddedStyles(false); setApplyEmbeddedFontSizes(false); addOnLayoutChangeListener(subLiftOnLayout) }
        applySubtitleStyle(config.subtitleStyle)
        // Choix automatique des pistes : listes ordonnées de langues préférées (la première disponible l'emporte).
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguages(*config.preferredAudio.flatMap { languageVariants(it) }.distinct().toTypedArray())
            .setPreferredTextLanguages(*config.preferredText.flatMap { languageVariants(it) }.distinct().toTypedArray())
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, config.textOff)
            // Qualité « Maximale » : variante du plus haut débit dès le départ, sans plafond (la piste est ensuite forcée, voir [forceHighestVideo]).
            .setForceHighestSupportedBitrate(config.maxQuality)
            .build()
        // Lecture tunnelisée : le décodeur reçoit audio et vidéo synchronisés par le matériel (utile sur Google TV / Fire TV).
        // Paramètre propre au sélecteur par défaut (absent des paramètres génériques) ; voir [TrackPolicy.tunnelingEffective].
        trackSelector.setParameters(trackSelector.buildUponParameters().setTunnelingEnabled(TrackPolicy.tunnelingEffective(config.tunneling, config.textureView, config.decoder)))
    }

    /** « fr » → fr, fra, fre : les flux étiquettent en 639-1, 639-2/T ou 639-2/B. */
    private fun languageVariants(code: String): List<String> {
        val c = com.ultratv.tv.nativeapp.data.subtitles.TrackChoice.normalizeLanguage(code) ?: return emptyList()
        val t = runCatching { java.util.Locale(c).isO3Language }.getOrNull()
        val b = when (c) { "fr" -> "fre"; "de" -> "ger"; "nl" -> "dut"; "zh" -> "chi"; "cs" -> "cze"; "el" -> "gre"; "ro" -> "rum"; "sk" -> "slo"; "fa" -> "per"; else -> null }
        return listOfNotNull(c, t, b)
    }

    /** HDR déjà signalé pour le flux en cours (réarmé à chaque ouverture). */
    @Volatile private var hdrSignalled = false

    /** Signale le HDR une seule fois par flux (appelé aussi depuis le fil de lecture). */
    private fun signalHdr(kind: String?) {
        if (kind == null || hdrSignalled) return
        hdrSignalled = true
        _events.tryEmit(EngineEvent.HdrDetected(kind))
    }

    /** Piste vidéo sélectionnée en HDR10 / HLG / Dolby Vision : signalé une seule fois par flux. */
    private fun detectHdr(tracks: androidx.media3.common.Tracks) {
        if (hdrSignalled) return
        for (g in tracks.groups) {
            if (g.type != C.TRACK_TYPE_VIDEO) continue
            for (i in 0 until g.length) {
                if (!g.isTrackSelected(i)) continue
                val f = g.getTrackFormat(i)
                val kind = HdrOutput.contentKind(f.colorInfo?.colorTransfer, f.sampleMimeType) ?: continue
                signalHdr(kind)
                return
            }
        }
    }

    /** Qualité « Maximale » : piste vidéo la plus haute déjà forcée pour le flux en cours (réarmé à chaque ouverture). */
    private var videoForced = false

    /** Qualité « Maximale » : force la piste vidéo de plus haute résolution / débit prise en charge (une fois par flux). */
    private fun forceHighestVideo() {
        if (!config.maxQuality || videoForced) return
        val flat = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }.flatMap { g ->
            (0 until g.length).map { ti -> val f = g.getTrackFormat(ti); Triple(g, ti, TrackPolicy.VideoCandidate(f.width.coerceAtLeast(0), f.height.coerceAtLeast(0), f.bitrate.coerceAtLeast(0), g.isTrackSupported(ti))) }
        }
        if (flat.size < 2) return   // une seule piste : rien à forcer (les pistes d'un HLS arrivent parfois en deux temps)
        val best = TrackPolicy.highestIndex(flat.map { it.third })?.let { flat[it] } ?: return
        videoForced = true
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(best.first.mediaTrackGroup, best.second)).build()
    }

    private var audioManual = false
    private var textManual = false
    private var lastAutoAudio: String? = null
    private var lastAutoText: String? = null

    private data class Flat(val gi: Int, val ti: Int, val group: androidx.media3.common.Tracks.Group, val cand: com.ultratv.tv.nativeapp.data.subtitles.TrackChoice.Candidate)

    private fun flat(type: Int): List<Flat> = player.currentTracks.groups.withIndex().filter { it.value.type == type }.flatMap { (gi, g) ->
        (0 until g.length).filter { g.isTrackSupported(it) && ccProbe.isVisible(g.getTrackFormat(it).sampleMimeType, g.getTrackFormat(it).accessibilityChannel) }.map { ti -> val f = g.getTrackFormat(ti); Flat(gi, ti, g, com.ultratv.tv.nativeapp.data.subtitles.TrackChoice.Candidate(f.language, f.label)) }
    }

    /**
     * Media3 ne compare que la balise de langue : une piste sans balise (« und ») mais nommée « French » / « VFF »
     * lui échappe. On complète donc par le nom, sans jamais écraser un choix manuel.
     */
    private fun autoSelectTracks() {
        val tc = com.ultratv.tv.nativeapp.data.subtitles.TrackChoice
        if (!audioManual && config.preferredAudio.isNotEmpty()) {
            val a = flat(C.TRACK_TYPE_AUDIO)
            if (a.size > 1) tc.bestIndex(a.map { it.cand }, config.preferredAudio)?.let { a[it] }?.takeIf { !it.group.isTrackSelected(it.ti) && lastAutoAudio != "${it.gi}:${it.ti}" }?.let {
                lastAutoAudio = "${it.gi}:${it.ti}"
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(it.group.mediaTrackGroup, it.ti)).build()
            }
        }
        if (!textManual && !config.textOff && config.preferredText.isNotEmpty()) {
            val t = flat(C.TRACK_TYPE_TEXT)
            if (t.isNotEmpty()) tc.bestIndex(t.map { it.cand }, config.preferredText)?.let { t[it] }?.takeIf { !it.group.isTrackSelected(it.ti) && lastAutoText != "${it.gi}:${it.ti}" }?.let {
                lastAutoText = "${it.gi}:${it.ti}"
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(it.group.mediaTrackGroup, it.ti)).build()
            }
        }
    }

    override fun applySubtitleStyle(style: com.ultratv.tv.nativeapp.data.subtitles.SubtitleStyle): Boolean {
        val c = com.ultratv.tv.nativeapp.data.subtitles.SubtitleStyleMapper.toCaption(style)
        playerView.subtitleView?.apply {
            setStyle(androidx.media3.ui.CaptionStyleCompat(c.foregroundArgb, c.backgroundArgb, android.graphics.Color.TRANSPARENT, c.edgeType, c.edgeArgb, null))
            setFractionalTextSize(c.textSizeFraction)
            setBottomPaddingFraction(c.bottomPaddingFraction)
            subLiftFraction = c.areaLiftFraction
            liftSubtitles(this)
        }
        return true
    }

    private fun liftSubtitles(v: View) {
        val pad = (v.height * subLiftFraction).toInt()
        if (v.paddingBottom != pad) v.setPadding(v.paddingLeft, v.paddingTop, v.paddingRight, pad)
    }

    override fun addExternalSubtitle(path: String): Boolean {
        val cur = player.currentMediaItem ?: return false
        val sub = MediaItem.SubtitleConfiguration.Builder(android.net.Uri.fromFile(java.io.File(path)))
            .setMimeType(androidx.media3.common.MimeTypes.APPLICATION_SUBRIP).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
        val pos = player.currentPosition
        textManual = true
        player.setMediaItem(cur.buildUpon().setSubtitleConfigurations(listOf(sub)).build(), pos)
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).build()
        player.prepare()
        return true
    }

    override val reusable: Boolean get() = true
    override val supportsProtected: Boolean get() = true

    @Volatile private var streamHeaders: Map<String, String> = emptyMap()
    /** Nouvel essai en HLS d'un lien sans extension (voir [HlsRetry]) : URL et reprise du dernier [open]. */
    private var lastUrl: String? = null
    private var lastStartMs = 0L
    private var hlsRetried = false

    override fun load(url: String, startPositionMs: Long) = open(url, startPositionMs, null)
    override fun loadProtected(url: String, startPositionMs: Long, props: com.ultratv.tv.nativeapp.data.m3u.StreamProps) = open(url, startPositionMs, props)

    private fun open(url: String, startPositionMs: Long, props: com.ultratv.tv.nativeapp.data.m3u.StreamProps?) {
        if (released) return
        streamHeaders = props?.let { DrmMedia.streamHeaders(it) } ?: emptyMap()
        // Flux précédent arrêté et libéré AVANT d'ouvrir le suivant (connexion unique du fournisseur).
        audioManual = false; textManual = false; lastAutoAudio = null; lastAutoText = null; hdrSignalled = false; videoForced = false
        firstFrameRendered = false; fpsMeasured = false; afrFps = null; fpsEstimator.reset()
        ccProbe.clear()   // chaîne suivante : les CC vus sur la précédente ne comptent plus
        if (player.mediaItemCount > 0) {
            player.stop()
            // Moteur réutilisé (zap) : les choix de pistes faits à la main sur la chaîne précédente ne la suivent pas.
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .clearOverrides()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, config.textOff)
                .build()
        }
        val item = if (props?.isProtected == true) DrmMedia.mediaItem(url, props, if (config.isLive) config.buffer.liveOffsetMs else null)
        else MediaItem.Builder().setUri(url).apply {
            if (config.isLive) setLiveConfiguration(MediaItem.LiveConfiguration.Builder().setTargetOffsetMs(config.buffer.liveOffsetMs).build())
        }.build()
        lastUrl = if (props?.isProtected == true) null else url
        lastStartMs = startPositionMs
        hlsRetried = false
        com.ultratv.tv.nativeapp.UtvLog.i(com.ultratv.tv.nativeapp.UtvLog.PLAY, "ouverture moteur=exo live=${config.isLive} protégé=${props?.isProtected == true} reprise=${startPositionMs / 1000}s url=${com.ultratv.tv.nativeapp.UtvLog.maskUrl(url)}")
        openItem(item, startPositionMs)
    }

    private fun openItem(item: MediaItem, startPositionMs: Long, play: Boolean = true) {
        player.setMediaItem(item)
        player.prepare()
        if (startPositionMs > 5_000) player.seekTo(startPositionMs)
        if (play) player.play() else player.pause()
    }

    override fun play() = player.play()
    override fun pause() = player.pause()
    override fun seekTo(ms: Long) = player.seekTo(ms)
    override fun liveWindow(): com.ultratv.tv.nativeapp.data.timeshift.DvrWindow? {
        if (!player.isCurrentMediaItemLive || !player.isCurrentMediaItemSeekable) return null
        val d = player.duration
        if (d == C.TIME_UNSET || d <= 0) return null
        return com.ultratv.tv.nativeapp.data.timeshift.DvrWindow(d, player.currentPosition.coerceIn(0, d))
    }
    override fun seekToLiveEdge() = player.seekToDefaultPosition()
    override val isPlaying get() = player.isPlaying
    override val positionMs get() = player.currentPosition
    override fun renderedFrames(): Long = player.videoDecoderCounters?.let { c ->
        c.ensureUpdated(); (c.renderedOutputBufferCount + c.skippedOutputBufferCount + c.droppedBufferCount).toLong()
    } ?: -1L
    override val durationMs get() = if (player.duration == C.TIME_UNSET) -1L else player.duration
    override fun colorDebug(): String? = runCatching {
        val v = player.videoFormat ?: return@runCatching null
        val ci = v.colorInfo
        "mime=${v.sampleMimeType} codecs=${v.codecs} transfer=${ci?.colorTransfer} space=${ci?.colorSpace} range=${ci?.colorRange} static=${ci?.hdrStaticInfo != null}"
    }.getOrNull()

    private fun tracks(type: Int): List<TrackInfo> = player.currentTracks.groups.withIndex().filter { it.value.type == type }.flatMap { (gi, g) ->
        (0 until g.length).filter { ccProbe.isVisible(g.getTrackFormat(it).sampleMimeType, g.getTrackFormat(it).accessibilityChannel) }.map { ti ->
            val f = g.getTrackFormat(ti)
            val tc = com.ultratv.tv.nativeapp.data.subtitles.TrackChoice
            val label = tc.humanLabel(
                f.language, f.label ?: if (type == C.TRACK_TYPE_TEXT) LiveCaptions.ccLabel(f.sampleMimeType, f.accessibilityChannel) else null, if (type == C.TRACK_TYPE_AUDIO) tc.codecLabel(f.sampleMimeType) else null, if (type == C.TRACK_TYPE_AUDIO) f.channelCount else 0,
                forced = f.selectionFlags and C.SELECTION_FLAG_FORCED != 0, index = ti + 1, ui = java.util.Locale(config.uiLanguage),
            )
            TrackInfo("$gi:$ti", label, g.isTrackSelected(ti), tc.normalizeLanguage(f.language) ?: tc.languageFromLabel(f.label))
        }
    }
    override fun audioTracks() = tracks(C.TRACK_TYPE_AUDIO)
    override fun subtitleTracks() = tracks(C.TRACK_TYPE_TEXT)

    private fun select(id: String, type: Int, enableText: Boolean = false) {
        val (gi, ti) = id.split(':').map { it.toInt() }
        val group = player.currentTracks.groups.getOrNull(gi) ?: return
        // Ne toucher à l'état des sous-titres que pour une piste de sous-titres (choisir un audio ne doit pas les réactiver).
        val b = player.trackSelectionParameters.buildUpon()
        if (type == C.TRACK_TYPE_TEXT) b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !enableText)
        player.trackSelectionParameters = b
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, ti)).build()
    }
    override fun selectAudio(id: String) { audioManual = true; select(id, C.TRACK_TYPE_AUDIO) }
    override fun selectSubtitle(id: String?) {
        textManual = true
        if (id == null) player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
        else select(id, C.TRACK_TYPE_TEXT, enableText = true)
    }

    override fun setAspect(mode: AspectMode) {
        playerView.resizeMode = when (mode) {
            AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
            AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            AspectMode.R16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
            AspectMode.R4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
        }
    }
    override fun setSpeed(speed: Float) { player.playbackParameters = PlaybackParameters(speed) }
    // PlayerView suit seule la destruction / recréation de sa surface au changement de parent : rien d'autre à faire.
    override fun refreshVideoSurface() {
        if (released) return
        val v = playerView.videoSurfaceView ?: return
        // Débranchement (surface factice de Media3), puis rebranchement de la surface de la vue : même séquence que celle qui
        // débloquait l'image sur la box après ~30 s.
        player.clearVideoSurface()
        mainHandler.postDelayed({
            if (released) return@postDelayed
            when (v) {
                is android.view.SurfaceView -> player.setVideoSurfaceView(v)
                is android.view.TextureView -> player.setVideoTextureView(v)
            }
        }, REFRESH_SURFACE_GAP_MS)
    }
    override fun setMuted(muted: Boolean) { player.volume = if (muted) 0f else 1f }
    override val hasVideo get() = player.currentTracks.groups.any { it.type == C.TRACK_TYPE_VIDEO && it.length > 0 }
    override fun limitQuality(maxHeight: Int, maxBitrateBps: Int?) {
        if (config.maxQuality) return   // qualité « Maximale » : aucun plafond, même après des remises en mémoire tampon
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(Int.MAX_VALUE, maxHeight.coerceAtLeast(240))
            .setMaxVideoBitrate(maxBitrateBps ?: Int.MAX_VALUE)
            .build()
    }

    override fun loadProgress(): Long = runCatching { player.bufferedPosition }.getOrDefault(-1L)
    override fun bytesReceived(): Long = bytesIn.get()
    override fun timestampJumps(): Long = jumps.get()
    /** Variantes vidéo du flux (HLS / DASH) : (hauteur, kb/s), sans doublon, formats lisibles seulement. */
    private fun videoVariants(): List<com.ultratv.tv.nativeapp.ui.player.StreamDiagnostic.Variant> = runCatching {
        player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_VIDEO }.flatMap { g ->
            (0 until g.length).map { g.getTrackFormat(it) }
        }.filter { it.height > 0 && it.bitrate > 0 }
            .map { com.ultratv.tv.nativeapp.ui.player.StreamDiagnostic.Variant(it.height, it.bitrate / 1000) }.distinct()
    }.getOrDefault(emptyList())

    override fun stats(): EngineStats {
        val v = player.videoFormat; val a = player.audioFormat
        val counters = player.videoDecoderCounters
        val hw = v?.sampleMimeType?.let { true }
        return EngineStats(
            resolution = (v?.takeIf { it.width > 0 && it.height > 0 }?.let { "${it.width}×${it.height}" } ?: player.videoSize.takeIf { it.width > 0 && it.height > 0 }?.let { "${it.width}×${it.height}" }), videoCodec = v?.sampleMimeType?.substringAfter('/'),
            frameRate = v?.frameRate?.takeIf { it > 0 }, videoBitrateKbps = v?.bitrate?.takeIf { it > 0 }?.div(1000),
            audioCodec = a?.sampleMimeType?.substringAfter('/'), audioChannels = a?.channelCount?.takeIf { it > 0 },
            bufferedSeconds = ((player.bufferedPosition - player.currentPosition).coerceAtLeast(0) / 1000).toInt(),
            droppedFrames = counters?.let { it.maxConsecutiveDroppedBufferCount.let { _ -> it.droppedBufferCount } },
            hardwareDecoding = hw?.let { config.decoder != DecoderMode.SOFTWARE },
            hdrKind = v?.let { HdrOutput.contentKind(it.colorInfo?.colorTransfer, it.sampleMimeType) },
            bandwidthKbps = bandwidthMeter?.bitrateEstimate?.takeIf { it > 0 }?.div(1000)?.toInt(),
            variants = videoVariants(),
        )
    }

    /** Première image rendue du flux en cours : le format est alors réellement décodé (pas seulement annoncé). */
    @Volatile private var firstFrameRendered = false
    /** Mesure de cadence prête (assez d'images rendues) ; vrai une seule fois par flux. */
    @Volatile private var fpsMeasured = false
    private val fpsEstimator = FrameRateEstimator()
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    /** Cadence pour laquelle un changement de mode a déjà été évalué (évite de redemander le même mode à chaque événement). */
    private var afrFps: Float? = null

    /**
     * Cadence réelle du flux, arrondie aux cadences usuelles ([FrameRatePolicy.snap]), ou null si inconnue.
     * Jamais avant la première image rendue. La mesure sur les images rendues l'emporte sur la cadence déclarée (manifeste
     * HLS faux, MPEG-TS sans cadence) ; sans mesure, on prend la cadence du format décodé.
     */
    private fun detectedFrameRate(): Float? {
        if (!firstFrameRendered) return null
        // Direct : cadence DÉCLARÉE seulement (comportement d'avant la mesure, 1.3.4x). Mesurer puis basculer l'écran en
        // pleine lecture, à chaque chaîne, figeait l'image sur certains écrans (sortie vidéo perdue jusqu'au zapping).
        if (!config.isLive) FrameRatePolicy.snap(fpsEstimator.estimate())?.let { return it }
        return FrameRatePolicy.snap(player.videoFormat?.frameRate?.takeIf { it > 0f })
    }

    /** Adapte la fréquence de l'écran à celle de la vidéo (24/25/50 ips…), si l'option est active et la cadence connue. */
    private fun applyFrameRate() {
        if (!config.autoFrameRate || released || !DisplayModeGate.fullscreen) return   // aperçu du Direct : jamais de bascule
        val act = (ctx as? Activity) ?: return
        val fps = detectedFrameRate() ?: return   // inconnue : on ne change rien
        if (fps == afrFps) return
        afrFps = fps
        @Suppress("DEPRECATION") val display = act.windowManager.defaultDisplay ?: return
        val cur = display.mode ?: return
        // Fréquence actuelle déjà compatible (multiple entier, ex. 50 Hz pour 25 i/s) : pas de bascule HDMI — elle coûte
        // 1 à 3 s d'écran noir. Résolution inchangée : voir [FrameRatePolicy.chooseMode].
        fun info(m: android.view.Display.Mode) = DisplayModeInfo(m.modeId, m.refreshRate, m.physicalWidth, m.physicalHeight)
        val id = FrameRatePolicy.chooseMode(fps, info(cur), display.supportedModes.map(::info)) ?: return
        val lp = act.window.attributes
        if (lp.preferredDisplayModeId != id) { lp.preferredDisplayModeId = id; act.window.attributes = lp; DisplayModeGate.noteSwitch() }
    }

    @Volatile private var released = false

    /** Aperçu passé en plein écran : la cadence déjà connue est appliquée maintenant (sinon rien ne la redemanderait). */
    private val gateListener: () -> Unit = { mainHandler.post { afrFps = null; applyFrameRate() } }
    init { DisplayModeGate.addListener(gateListener) }

    /**
     * Libération au zapping (moteur recréé) et en quittant le lecteur. Avant : `playerView.player = null` PUIS
     * `player.release()`, tous deux BLOQUANTS sur le fil principal — le détachement de la surface attend que le fil de
     * lecture ait débranché (voire recréé) le décodeur (`blockUntilDelivered`, jusqu'à 2 s), puis release() attend la
     * destruction des décodeurs (jusqu'à 500 ms) : blocages > 1 s au zapping.
     *
     * ExoPlayer interdit tout appel hors de son fil d'application (IllegalStateException en 1.5 : `throwsWhenUsingWrongThread`
     * vrai par défaut), on ne peut donc pas appeler release() depuis un fil à nous comme VlcEngine. Le travail natif part
     * de toute façon sur un fil dédié : le fil de lecture d'ExoPlayer, qui détruit décodeurs et tampons puis s'arrête
     * seul. Le fil principal (1) retire nos écouteurs, (2) lance release() sans attendre plus de [RELEASE_WAIT_MS],
     * (3) détache la vue — devenu instantané : release() a déjà débranché la surface. Un nouvel ExoPlayer (son propre
     * fil de lecture) peut être créé aussitôt ; sur une box à un seul décodeur matériel, le repli de décodeur
     * (setEnableDecoderFallback) couvre le cas où l'ancien n'est pas encore rendu.
     */
    override fun release() {
        if (released) return
        released = true
        DisplayModeGate.removeListener(gateListener)
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { player.removeListener(listener) }
        runCatching { player.release() }
        runCatching { playerView.subtitleView?.removeOnLayoutChangeListener(subLiftOnLayout) }
        runCatching { playerView.player = null }
    }

    private companion object {
        /** Attente maximale de la destruction des décodeurs sur le fil principal (le reste se termine en arrière-plan). */
        const val RELEASE_WAIT_MS = 50L
    }
}

/**
 * Le décodeur FFmpeg LGPL (libs/media3-decoder-ffmpeg-lgpl.aar) contient aussi `ExperimentalFfmpegVideoRenderer`, que
 * DefaultRenderersFactory charge tout seul. Compilé sans décodeur vidéo, il refusait les images (« Invalid data ») et le
 * lecteur restait bloqué, sans image ni son (1.2.87). FFmpeg ne sert ici qu'à l'audio (AC-3, E-AC-3, DTS…) : la vidéo
 * reste aux décodeurs matériels / logiciels de MediaCodec.
 */
@UnstableApi
/** Écart entre le débranchement et le rebranchement de la surface ([ExoEngine.refreshVideoSurface]). */
private const val REFRESH_SURFACE_GAP_MS = 150L

/** Valeur de Media3 (DefaultRenderersFactory.MAX_DROPPED_VIDEO_FRAME_COUNT_TO_NOTIFY). */
private const val MAX_DROPPED_FRAMES_TO_NOTIFY = 50

private class AudioOnlyFfmpegRenderersFactory(ctx: android.content.Context) : DefaultRenderersFactory(ctx) {
    /** Sortie audio de Media3, avec le recul de position des flux aux horodatages qui repartent en arrière (voir [JumpTolerantAudioSink]). */
    override fun buildAudioSink(context: android.content.Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean): androidx.media3.exoplayer.audio.AudioSink? =
        super.buildAudioSink(context, enableFloatOutput, enableAudioOutputPlaybackParams)?.let { JumpTolerantAudioSink(it) }

    override fun buildVideoRenderers(
        context: android.content.Context,
        extensionRendererMode: Int,
        mediaCodecSelector: androidx.media3.exoplayer.mediacodec.MediaCodecSelector,
        enableDecoderFallback: Boolean,
        eventHandler: android.os.Handler,
        eventListener: androidx.media3.exoplayer.video.VideoRendererEventListener,
        allowedVideoJoiningTimeMs: Long,
        out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
    ) {
        super.buildVideoRenderers(context, extensionRendererMode, mediaCodecSelector, enableDecoderFallback, eventHandler, eventListener, allowedVideoJoiningTimeMs, out)
        out.removeAll { it.javaClass.name.contains("FfmpegVideoRenderer") }
        // Rendu MediaCodec remplacé par [HostSurfaceVideoRenderer] (mêmes paramètres que Media3) : le décodeur vidéo n'est
        // jamais configuré sur la surface factice avant la première vraie surface (image absente ~30 s sur Amlogic).
        val i = out.indexOfFirst { it.javaClass == androidx.media3.exoplayer.video.MediaCodecVideoRenderer::class.java }
        if (i >= 0) out[i] = HostSurfaceVideoRenderer(
            androidx.media3.exoplayer.video.MediaCodecVideoRenderer.Builder(context)
                .setCodecAdapterFactory(codecAdapterFactory)
                .setMediaCodecSelector(mediaCodecSelector)
                .setAllowedJoiningTimeMs(allowedVideoJoiningTimeMs)
                .setEnableDecoderFallback(enableDecoderFallback)
                .setEventHandler(eventHandler)
                .setEventListener(eventListener)
                .setMaxDroppedFramesToNotify(MAX_DROPPED_FRAMES_TO_NOTIFY),
        )
    }
}

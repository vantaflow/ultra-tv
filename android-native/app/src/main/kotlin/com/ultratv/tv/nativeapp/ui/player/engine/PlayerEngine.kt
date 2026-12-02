package com.ultratv.tv.nativeapp.ui.player.engine

import android.view.View
import kotlinx.coroutines.flow.Flow

/** Moteur de lecture. `AUTO` n'existe que comme préférence : une session tourne toujours sur EXO ou VLC. */
enum class EngineKind { EXO, VLC }
enum class EngineChoice { AUTO, EXO, VLC }
enum class DecoderMode { AUTO, HARDWARE, SOFTWARE }

/** Format d'image (pilule « Affichage »). */
enum class AspectMode { FIT, FILL, ZOOM, R16_9, R4_3 }

/** Classes d'erreurs de lecture, indépendantes du moteur. Jamais de message brut : il pourrait contenir l'URL. */
enum class PlayErrorKind {
    NETWORK,        // réseau coupé, délai dépassé, serveur 5xx
    REFUSED,        // 401 / 403 : identifiants refusés ou connexion unique déjà utilisée
    PORTAL_REFUSED, // portail Stalker : lecture refusée (403 / 458), MAC peut-être utilisée sur un autre appareil
    NO_LINK,        // portail Stalker : aucun lien de lecture fourni pour la chaîne (create_link vide ou sans cmd)
    NOT_FOUND,      // 404 / 410 : la chaîne n'existe plus
    FORMAT,         // conteneur illisible / non pris en charge
    DECODER,        // décodeur absent ou en échec
    NO_PICTURE,     // le son passe mais aucune image
    BEHIND_LIVE,    // fenêtre du direct dépassée : on se recale
    DRM_UNSUPPORTED, // flux protégé : système (Widevine / ClearKey) ou niveau de sécurité absent de l'appareil
    DRM_LICENSE,    // flux protégé : licence refusée, expirée ou injoignable
    DRM_INVALID,    // flux protégé : propriétés de la playlist incomplètes ou illisibles
    START_TIMEOUT,  // aucun progrès de chargement ni image dans le délai de démarrage (flux muet, segments qui ne viennent pas)
    UNKNOWN,
}

sealed interface EngineEvent {
    data object Buffering : EngineEvent
    data object Ready : EngineEvent
    data object FirstFrame : EngineEvent
    data object Ended : EngineEvent
    /** Contenu HDR détecté (format vidéo connu) : [kind] = « hdr10 », « hlg » ou « dv ». */
    data class HdrDetected(val kind: String) : EngineEvent
    data class Error(val kind: PlayErrorKind, val httpStatus: Int? = null) : EngineEvent
}

/** [language] : code ISO 639-1 normalisé si connu (sert à mémoriser le choix manuel par titre). */
data class TrackInfo(val id: String, val label: String, val selected: Boolean, val language: String? = null)

data class EngineStats(
    val resolution: String? = null,
    val videoCodec: String? = null,
    val frameRate: Float? = null,
    val videoBitrateKbps: Int? = null,
    val audioCodec: String? = null,
    val audioChannels: Int? = null,
    val bufferedSeconds: Int? = null,
    val droppedFrames: Int? = null,
    val hardwareDecoding: Boolean? = null,
    /** « hdr10 », « hlg » ou « dv » si le flux est HDR ; null sinon / inconnu. */
    val hdrKind: String? = null,
    /** Débit réellement reçu (estimation du moteur), kb/s ; null si le moteur ne l'expose pas (LibVLC). */
    val bandwidthKbps: Int? = null,
    /** Variantes vidéo proposées par le flux adaptatif (hauteur, kb/s) ; vide si inconnues ou flux unique. */
    val variants: List<com.ultratv.tv.nativeapp.ui.player.StreamDiagnostic.Variant> = emptyList(),
)

/** Paramètres communs à tous les moteurs. */
data class EngineConfig(
    val decoder: DecoderMode,
    val buffer: BufferParams,
    val isLive: Boolean,
    val autoFrameRate: Boolean,
    val userAgent: String,
    /** Apparence des sous-titres (lot B2). */
    val subtitleStyle: com.ultratv.tv.nativeapp.data.subtitles.SubtitleStyle = com.ultratv.tv.nativeapp.data.subtitles.SubtitleStyle.DEFAULT,
    /** Langues préférées, ordonnées (codes ISO 639-1) : choix automatique de la piste audio / sous-titres. */
    val preferredAudio: List<String> = emptyList(),
    val preferredText: List<String> = emptyList(),
    /** Aucune piste de sous-titres choisie automatiquement (même marquée « par défaut » dans le flux). */
    val textOff: Boolean = false,
    /** Langue de l'interface (ISO 639-1) : noms de langues des pistes affichés dans cette langue. */
    val uiLanguage: String = java.util.Locale.getDefault().language,
    /** Vidéo dans une TextureView (intégrée à l'interface) au lieu d'une SurfaceView (couche séparée). */
    val textureView: Boolean = false,
    /** En-têtes de requête ajoutés à chaque requête du flux (portail Stalker : Cookie mac, Bearer…). */
    val headers: Map<String, String> = emptyMap(),
    /** Qualité « Maximale » (Réglages › Lecture) : piste vidéo la plus haute forcée, aucun plafond de résolution ni de débit. */
    val maxQuality: Boolean = false,
    /** Plafond de débit vidéo (bits/s) en qualité automatique : sert à l'estimation initiale du débit d'ExoPlayer. */
    val maxVideoBitrateBps: Int? = null,
    /** Lecture tunnelisée demandée (Media3 seulement ; voir [TrackPolicy.tunnelingEffective]). */
    val tunneling: Boolean = false,
)

/**
 * Rendu vidéo effectif. La couche SurfaceView de la vidéo peut rester invisible sous l'interface (son sans image) :
 * NVIDIA Shield (issue #7) et certains smartphones (Samsung Galaxy A30s). TextureView par défaut sur NVIDIA et sur
 * smartphone / tablette ([touch]) ; SurfaceView sur les autres box TV (plus économe en 4K).
 */
fun useTextureView(pref: String, touch: Boolean, manufacturer: String = android.os.Build.MANUFACTURER ?: ""): Boolean = when (pref) {
    "texture" -> true
    "surface" -> false
    else -> touch || manufacturer.equals("NVIDIA", ignoreCase = true)
}

/**
 * Interface commune des moteurs (Media3 / LibVLC). UN SEUL moteur est instancié à la fois : le fournisseur
 * n'autorise le plus souvent qu'une connexion, donc `release()` précède toujours l'ouverture suivante.
 */
interface PlayerEngine {
    val kind: EngineKind
    val config: EngineConfig
    /** Vue vidéo à placer dans la hiérarchie. */
    val view: View
    val events: Flow<EngineEvent>

    fun load(url: String, startPositionMs: Long = 0)
    /** Vrai si [load] peut enchaîner un autre flux sur le MÊME moteur (zapping sans recréer lecteur, vue et décodeurs). */
    val reusable: Boolean get() = false
    /** Vrai si le moteur sait lire un flux protégé (Media3 seulement : jamais LibVLC). */
    val supportsProtected: Boolean get() = false
    /** Ouvre un flux protégé (Widevine / ClearKey) ; sans effet sur les moteurs qui ne le gèrent pas. */
    fun loadProtected(url: String, startPositionMs: Long, props: com.ultratv.tv.nativeapp.data.m3u.StreamProps) {}
    fun play()
    fun pause()
    fun seekTo(ms: Long)
    /**
     * Fenêtre de retour arrière du direct exposée par le flux (HLS / DASH avec DVR) ; null si le flux n'en a pas ou si
     * le moteur ne sait pas la lire (LibVLC). Lecture d'état seulement, fil principal (comme [positionMs]).
     */
    fun liveWindow(): com.ultratv.tv.nativeapp.data.timeshift.DvrWindow? = null
    /** Retour au bord du direct dans la fenêtre DVR. */
    fun seekToLiveEdge() {}

    val isPlaying: Boolean
    val positionMs: Long
    /** -1 si inconnue (direct). */
    val durationMs: Long

    fun audioTracks(): List<TrackInfo>
    fun subtitleTracks(): List<TrackInfo>
    fun selectAudio(id: String)
    /** null = sous-titres désactivés. */
    fun selectSubtitle(id: String?)
    fun setAspect(mode: AspectMode)
    fun setSpeed(speed: Float)
    /** Vrai si le flux contient une piste vidéo (sinon : radio, pas d'alerte « aucune image »). */
    val hasVideo: Boolean
    /** Plafonne la qualité (adaptation au réseau et à l'écran) — sans effet sur les moteurs qui ne le permettent pas. */
    fun limitQuality(maxHeight: Int, maxBitrateBps: Int?)
    fun stats(): EngineStats
    /** Progression du chargement (position tamponnée, ms) ; -1 si le moteur ne l'expose pas. Sert à ne pas couper un démarrage lent mais vivant. */
    fun loadProgress(): Long = -1L
    /** Images vidéo sorties du décodeur (rendues, sautées ou perdues) depuis l'ouverture ; -1 si le moteur ne l'expose pas. */
    fun renderedFrames(): Long = -1L
    /** Octets du flux reçus du réseau depuis la création du moteur ; -1 si le moteur ne l'expose pas (détection de gel). */
    fun bytesReceived(): Long = -1L
    /** Sauts d'horodatage du flux signalés par la sortie audio depuis la création du moteur (0 si non exposé). */
    fun timestampJumps(): Long = 0L
    /** Signalisation couleur brute de la vidéo (type, codecs, transfert, espace, plage) pour le journal ; jamais d'adresse. */
    fun colorDebug(): String? = null

    /** Applique le style de sous-titres. Vrai = pris en compte tout de suite ; faux = au prochain démarrage du moteur. */
    fun applySubtitleStyle(style: com.ultratv.tv.nativeapp.data.subtitles.SubtitleStyle): Boolean = false
    /** Décale les sous-titres ; faux si le moteur ne sait pas (Media3). */
    fun setSubtitleDelay(ms: Int): Boolean = false
    /** Ajoute un fichier de sous-titres (SRT) à la lecture en cours et l'active ; faux si non pris en charge. */
    fun addExternalSubtitle(path: String): Boolean = false
    /** Coupe / rétablit le son (aperçu du Direct muet) sans toucher au flux. */
    fun setMuted(muted: Boolean) {}
    /**
     * La vue vidéo va changer de parent (aperçu du Direct ↔ plein écran) : sa surface sera détruite puis recréée.
     * Media3 (PlayerView) suit seul la nouvelle surface ; LibVLC doit couper sa sortie vidéo avant et la relancer après.
     */
    fun onVideoDetaching() {}
    /** La vue vidéo est rattachée à son nouveau parent (après la création de la nouvelle surface). */
    fun onVideoReattached() {}
    /**
     * Rebranche la sortie vidéo sur la surface de la vue (débranchement puis rebranchement, sans recharger le flux) : filet
     * de sécurité quand le son avance sans aucune image alors que la vue est à l'écran. Sans effet par défaut (LibVLC).
     */
    fun refreshVideoSurface() {}
    /** Vue vidéo à l'écran avec une surface de rendu créée (voir [FrameProbe.surfaceReady]). */
    val surfaceReady: Boolean get() = FrameProbe.surfaceReady(view)
    fun release()
}

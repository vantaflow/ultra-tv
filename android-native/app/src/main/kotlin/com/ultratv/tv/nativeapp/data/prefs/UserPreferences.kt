package com.ultratv.tv.nativeapp.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPrefsDs by preferencesDataStore(name = "user_prefs")

enum class SidebarPosition { LEFT, TOP }
enum class AppTheme {
    DARK, LIGHT, AUTO, OLED,
    /** Thèmes de couleur complets (fond, surfaces, focus et accent propres). SAND est clair, les autres sombres. */
    MIDNIGHT, FOREST, PLUM, SAND, CONTRAST, TEAL;

    companion object {
        /** Tolérant : une valeur inconnue (autre appareil, version future) retombe sur Sombre, jamais d'erreur. */
        fun parse(raw: String?): AppTheme = when (raw?.uppercase()) {
            "LIGHT" -> LIGHT
            "AUTO", "SYSTEM" -> AUTO
            "OLED", "AMOLED" -> OLED
            "MIDNIGHT" -> MIDNIGHT
            "FOREST" -> FOREST
            "PLUM" -> PLUM
            "SAND" -> SAND
            "CONTRAST" -> CONTRAST
            "TEAL" -> TEAL
            else -> DARK
        }
    }
}
enum class DefaultPlayer { INTERNAL, EXTERNAL }

data class UserPrefs(
    val sidebarPosition: SidebarPosition = SidebarPosition.LEFT,
    val theme: AppTheme = AppTheme.DARK,
    val defaultPlayer: DefaultPlayer = DefaultPlayer.INTERNAL,
    val autoSyncOnLaunch: Boolean = true,
    val showChannelNumbers: Boolean = true,
    /** Logos des chaînes (Direct, Guide, aperçus) : faux = numéro et nom seulement. Par profil. */
    val showChannelLogos: Boolean = true,
    /** Largeur de la colonne des noms du Guide : "narrow" | "normal" | "wide" (voir GuideNameWidth). Par profil. */
    val guideNameWidth: String = "normal",
    /** Numérotation des chaînes : "auto" | "source" | "continuous" (voir ChannelNumberMode). Par profil. */
    val channelNumbering: String = "auto",
    /** Tri des chaînes du Direct : "source" | "number" | "az" | "recent" (voir ChannelSort). Par profil. */
    val channelSort: String = "source",
    val hideAdultCategories: Boolean = false,
    val resumePlayback: Boolean = true,
    val autoPlayNextEpisode: Boolean = true,
    /** Launch the app automatically once Android TV finishes booting. */
    val launchAtBoot: Boolean = false,
    /** On app start, automatically open the most recently watched item. */
    val autoPlayLastOnLaunch: Boolean = false,
    /** Minimum hours between auto-syncs; 0 = sync on every launch. Only used
     *  when [autoSyncOnLaunch] is true. */
    val syncIntervalHours: Int = 0,
    /** Last successful auto-sync timestamp (ms). Internal; not user-visible. */
    val lastSyncAtMs: Long = 0L,
    /** Cloudflare Worker base URL used by "Sync from cloud". Empty until the
     *  user enters their own — never hard-coded in source. */
    val workerBaseUrl: String = "",
    /** Suppresses the onboarding wizard. Flipped to `true` when the user
     *  dismisses or completes it. */
    val hasSeenOnboarding: Boolean = false,
    /**
     * Niveau des réglages, par appareil (voir SettingsLevel) : « simple » pour une installation neuve, « expert » pour un
     * utilisateur existant ; remplace l'ancien « Afficher les réglages avancés » (clé show_advanced, lue pour la reprise).
     */
    val settingsLevel: String = "simple",
    /** UI language code: "system", "en", "fr", "es", "ar". */
    val language: String = "system",
    /** Fuseau horaire de l'horloge et du guide : "" = celui du système, sinon un identifiant (« GMT », « Africa/Casablanca »…). */
    val timeZone: String = "",
    /** Format de l'heure : "auto" (système / langue) | "12" | "24" (voir TimeFormatPref). Local à l'appareil, non synchronisé. */
    val timeFormat: String = "auto",
    /** Barre du bas (mobile) : rubriques entre Accueil et Plus, « live,guide,movies » ; vide = barre d'origine. */
    val bottomTabs: String = "",
    /** Menu latéral (TV, tablette) : rubriques masquées, « guide,recordings » ; vide = menu complet. Local à l'appareil. */
    val hiddenMenu: String = "",
    /** Direct sur tablette : catégories en colonne à gauche au lieu des étiquettes en haut. Local à l'appareil. */
    val liveCatsSide: Boolean = false,
    /** Direct : une seule ligne par chaîne dans une catégorie, les autres qualités dans son menu et dans le lecteur. Local à l'appareil. */
    val groupVariants: Boolean = false,
    /** Étendue du guide (GuideSpan) : "normal", "3" ou "7". Local à l'appareil (place et débit de chacun). */
    val guideSpan: String = "normal",
    /** Guide complémentaire (XMLTV) pour les chaînes que la source ne couvre pas : URL, "" = désactivé. */
    val extraEpg: String = com.ultratv.tv.nativeapp.data.xmltv.ExtraEpg.DEFAULT,
    /** Le guide complémentaire a été choisi par l'utilisateur (clé enregistrée) : faux = valeur par défaut jamais touchée. */
    val extraEpgChosen: Boolean = false,
    /** Per-MAC password used when fetching config from the worker. Optional —
     *  empty for unprotected entries. Persists across launches; never logged. */
    val configPassword: String = "",
    /** Telemetry opt-in. When false, RemoteLog drops every event/crash POST
     *  silently. Defaults to true because the app surfaces this in Settings
     *  and the diagnostic flow is what keeps the redesign honest; flipping
     *  it off stops the dashboard cold for that install. */
    val telemetryEnabled: Boolean = true,
    /** Partage des langues et catégories affichées avec les autres appareils du compte cloud. */
    val syncDisplayPrefs: Boolean = true,

    // Playback / TV-quality knobs — exposed in Settings.
    /** Buffer target in seconds. Media3's default is 15 s, which is decent but
     *  too tight for shaky IPTV providers. We expose 8/15/30/60 chips. */
    val bufferSeconds: Int = 30,
    /** Auto-switch the TV's refresh rate to match the stream's frame rate
     *  (24/25/29.97/30/50/59.94/60). Avoids judder on motion. */
    val autoFrameRate: Boolean = true,
    /** Qualité vidéo : "auto" (adaptative, plafonnée selon l'appareil et le réseau) ou "max" (piste la plus haute forcée, sans plafond). */
    val videoQuality: String = "auto",
    /** Plafond de résolution : "auto" (selon l'écran, le décodeur et le réseau) ou une hauteur fixe ("2160", "1080", "720", "480"). */
    val maxHeight: String = "auto",
    /** Lecture tunnelisée Media3 (désactivée par défaut : certains décodeurs la gèrent mal). Sans effet sur VLC. */
    val tunneledPlayback: Boolean = false,
    /** Direct plein écran : faux = Gauche / Droite zappent et Haut / Bas affichent les infos (défaut) ; vrai = l'inverse. */
    val zapVertical: Boolean = false,
    /** Rendu vidéo : "auto" (TextureView sur NVIDIA Shield, SurfaceView ailleurs), "surface" ou "texture". */
    val videoSurface: String = "auto",
    /** Prefer the software (FFmpeg / libavcodec via system) decoder over the
     *  hardware one. Useful for channels with codec quirks the hardware
     *  refuses (e.g. HEVC main10 on cheap boxes). */
    val preferSoftwareDecoder: Boolean = false,
    /** EPG times shifted by ± N minutes. Some providers ship EPG at UTC while
     *  channels stream in local time; this lets the user nudge it. */
    val epgTimeOffsetMin: Int = 0,
    /** Optional SAF tree URI for a folder of local channel logos that override
     *  whatever the provider ships. Empty = no override. */
    val localLogosFolderUri: String = "",
    // ── Lecture : « auto » partout par défaut ; tout choix manuel est PRIORITAIRE sur l'automatique. ──
    /** "auto" | "exo" | "vlc" */
    val playerEngine: String = "auto",
    /** "auto" | "hw" | "sw" */
    val decoderMode: String = "auto",
    /** "auto" | "low_latency" | "balanced" | "stable" | "custom" */
    val bufferPreset: String = "auto",
    val bufMinSec: Int = 5,
    val bufMaxSec: Int = 30,
    val bufStartSec: Int = 2,
    val bufRebufferSec: Int = 3,
    val bufMaxMb: Int = 32,
    // ── Langues des contenus (CSV de codes ; vide = toutes) ──
    val languages: String = "",
    val includeMulti: Boolean = true,
    /** Qualité préférée des chaînes disponibles en plusieurs qualités : "auto" | "4k" | "fhd" | "hd" | "sd". */
    val preferredQuality: String = "auto",
    val includeUnknownLang: Boolean = true,
    // ── Synchronisation ──
    /** "auto" | "launch" | "scheduled" | "manual" */
    val syncMode: String = "auto",
    val syncHour: Int = 3,
    val syncLive: Boolean = true,
    val syncEpg: Boolean = true,
    val syncVod: Boolean = true,
    val syncSeries: Boolean = true,
    val syncUnmeteredOnly: Boolean = true,
    // ── Personnalisation (Réglages › Affichage) ──
    /** Couleur d'accent : "red" (défaut) | "blue" | "violet" | "green" | "orange" | "pink" (voir AccentChoice). */
    val accent: String = "red",
    /** Taille du texte : "normal" | "large" | "xlarge" (voir TextSize). */
    val textSize: String = "normal",
    /** Taille de l'interface : "small" | "normal" | "large" | "xlarge" (voir UiSize). */
    val uiSize: String = "normal",
    /** Bords de l'écran (overscan TV) : "none" | "small" (défaut, 2,5 %) | "medium" | "large" (voir ScreenEdges). */
    val screenEdges: String = "small",
    /** Taille de l'affichage du mode simple (petite / normale / grande) : propre à l'appareil (dépend de l'écran). */
    val simpleSize: String = "normal",
    /** Animations : "auto" (profil de l'appareil) | "off" | "subtle" | "normal" (voir AnimationLevel). */
    val animations: String = "auto",
    /** Ordre des rangées de l'accueil (CSV de HomeBlock) ; vide = ordre par défaut. */
    val homeOrder: String = "",
    /** Rangées de l'accueil masquées (CSV de HomeBlock). */
    val homeHidden: String = "",
    /** Écran d'ouverture : "" (= hérité de « Reprendre au lancement »), "home", "live", "movies", "series", "guide", "last". */
    val startScreen: String = "",
    /** Dernière rubrique ouverte (pour « Ouvrir sur › Dernier écran »). */
    val lastScreen: String = "",
    /** Rubrique Sport (entrée de menu + rangée d'accueil « Sport en direct ») : désactivée par défaut, activée dans Réglages › Affichage. */
    val sportSection: Boolean = false,
    /** Chaînes de l'écran d'accueil Android TV (voir TvChannelsChoice) ; null = choix par défaut (les 3 historiques). */
    val tvHomeChannels: String? = null,
    /** Mode simple : grandes tuiles à la place de l'accueil (surchargé PAR PROFIL, voir ProfilePrefs.simpleMode). */
    val simpleMode: Boolean = false,
    // ── Écrans Films / Séries ──
    /** Source des catégories : "genres" (genres automatiques) | "provider" (catégories du fournisseur). */
    // Films et Séries s'ouvrent sur les catégories du fournisseur ; les genres automatiques restent au choix.
    val catalogSource: String = "provider",
    /** Affichage : "split" (liste de catégories + grille) | "rows" (rangées par catégorie). */
    val catalogLayout: String = "split",
    /** Colonnes de la grille : 0 = auto, sinon 4 / 5 / 6. */
    val catalogColumns: Int = 0,
    /** Tri : code de CatalogFilter.Sort (0 fournisseur, 1 ajouts récents, 2 mieux notés). */
    val catalogSort: Int = 0,
)

@Singleton
class UserPreferencesStore @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
) {
    companion object {
        /** Niveau des réglages lu dans les préférences (clé settings_level, sinon reprise de show_advanced, sinon neuf / existant). */
        internal fun settingsLevelFrom(p: androidx.datastore.preferences.core.Preferences, hasProviders: Boolean = false): com.ultratv.tv.nativeapp.ui.settings.SettingsLevel =
            com.ultratv.tv.nativeapp.ui.settings.SettingsLevels.resolve(
                p[Keys.settingsLevel], p[Keys.showAdvanced], p[Keys.seenOnboarding] ?: false, hasProviders,
                chosen = p[Keys.settingsLevelChosen] ?: false, migrated = p[Keys.settingsLevelMigrated] ?: false,
            )

        /** Fige le niveau une fois (voir [SettingsLevels.resolve]) ; un niveau choisi ou déjà fixé n'est jamais touché. */
        internal fun fixSettingsLevel(p: androidx.datastore.preferences.core.MutablePreferences, hasProviders: Boolean) {
            if ((p[Keys.settingsLevelChosen] == true || p[Keys.settingsLevelMigrated] == true) &&
                com.ultratv.tv.nativeapp.ui.settings.SettingsLevel.parse(p[Keys.settingsLevel]) != null) return
            p[Keys.settingsLevel] = settingsLevelFrom(p, hasProviders).key
            p[Keys.settingsLevelMigrated] = true
        }
    }

    private object Keys {
        val sidebar = stringPreferencesKey("sidebar_position")
        val theme = stringPreferencesKey("theme")
        val player = stringPreferencesKey("default_player")
        val autoSync = booleanPreferencesKey("auto_sync_on_launch")
        val channelNums = booleanPreferencesKey("show_channel_numbers")
        val channelLogos = booleanPreferencesKey("show_channel_logos")
        val guideNameWidth = stringPreferencesKey("guide_name_width")
        val channelNumbering = stringPreferencesKey("channel_numbering")
        val channelSort = stringPreferencesKey("channel_sort")
        val hideAdult = booleanPreferencesKey("hide_adult")
        val resume = booleanPreferencesKey("resume_playback")
        val autoPlayNext = booleanPreferencesKey("auto_play_next")
        val launchAtBoot = booleanPreferencesKey("launch_at_boot")
        val autoPlayLast = booleanPreferencesKey("auto_play_last_on_launch")
        val syncInterval = intPreferencesKey("sync_interval_hours")
        val lastSyncAt = longPreferencesKey("last_sync_at_ms")
        val workerBase = stringPreferencesKey("worker_base_url")
        val seenOnboarding = booleanPreferencesKey("has_seen_onboarding")
        /** Ancien interrupteur S1 (1.3.73) : lu seulement pour fixer le niveau la première fois, jamais effacé. */
        val showAdvanced = booleanPreferencesKey("show_advanced")
        val settingsLevel = stringPreferencesKey("settings_level")
        /** Niveau choisi par l'utilisateur dans le sélecteur (jamais écrit automatiquement). */
        val settingsLevelChosen = booleanPreferencesKey("settings_level_chosen")
        /** Niveau fixé par la reprise au démarrage (les valeurs écrites automatiquement par rc8 / rc9 / 1.3.73 ne valent pas choix). */
        val settingsLevelMigrated = booleanPreferencesKey("settings_level_migrated")
        val language = stringPreferencesKey("language")
        val timeZone = stringPreferencesKey("time_zone")
        val timeFormat = stringPreferencesKey("time_format")
        val bottomTabs = stringPreferencesKey("bottom_tabs")
        val hiddenMenu = stringPreferencesKey("hidden_menu")
        val liveCatsSide = booleanPreferencesKey("live_cats_side")
        val groupVariants = booleanPreferencesKey("group_variants")
        val guideSpan = stringPreferencesKey("guide_span")
        val extraEpg = stringPreferencesKey("extra_epg")
        val configPassword = stringPreferencesKey("config_password")
        val telemetry = booleanPreferencesKey("telemetry_enabled")
        val syncDisplayPrefs = booleanPreferencesKey("sync_display_prefs")
        val bufferSec = intPreferencesKey("buffer_seconds")
        val autoFrameRate = booleanPreferencesKey("auto_frame_rate")
        val videoQuality = stringPreferencesKey("video_quality")
        val maxHeight = stringPreferencesKey("max_video_height")
        val tunneledPlayback = booleanPreferencesKey("tunneled_playback")
        val zapVertical = booleanPreferencesKey("zap_vertical")
        val videoSurface = stringPreferencesKey("video_surface")
        val preferSwDec = booleanPreferencesKey("prefer_software_decoder")
        val epgOffsetMin = intPreferencesKey("epg_offset_min")
        val localLogosUri = stringPreferencesKey("local_logos_uri")
        val playerEngine = stringPreferencesKey("player_engine")
        val decoderMode = stringPreferencesKey("decoder_mode")
        val bufferPreset = stringPreferencesKey("buffer_preset")
        val bufMin = intPreferencesKey("buf_min_sec")
        val bufMax = intPreferencesKey("buf_max_sec")
        val bufStart = intPreferencesKey("buf_start_sec")
        val bufRebuffer = intPreferencesKey("buf_rebuffer_sec")
        val bufMb = intPreferencesKey("buf_max_mb")
        val languages = stringPreferencesKey("languages")
        val syncMode = stringPreferencesKey("sync_mode")
        val syncHour = intPreferencesKey("sync_hour")
        val syncLive = booleanPreferencesKey("sync_live")
        val syncEpg = booleanPreferencesKey("sync_epg")
        val syncVod = booleanPreferencesKey("sync_vod")
        val syncSeries = booleanPreferencesKey("sync_series")
        val syncUnmetered = booleanPreferencesKey("sync_unmetered_only")
        val includeMulti = booleanPreferencesKey("include_multi")
        val preferredQuality = stringPreferencesKey("preferred_quality")
        val includeUnknown = booleanPreferencesKey("include_unknown_lang")
        val accent = stringPreferencesKey("accent")
        val textSize = stringPreferencesKey("text_size")
        val uiSize = stringPreferencesKey("ui_size")
        val screenEdges = stringPreferencesKey("screen_edges")
        val simpleSize = stringPreferencesKey("simple_size")
        val animations = stringPreferencesKey("animations")
        val homeOrder = stringPreferencesKey("home_order")
        val homeHidden = stringPreferencesKey("home_hidden")
        val startScreen = stringPreferencesKey("start_screen")
        val lastScreen = stringPreferencesKey("last_screen")
        val sportSection = booleanPreferencesKey("sport_section")
        val tvHomeChannels = stringPreferencesKey("tv_home_channels")
        val catalogSource = stringPreferencesKey("catalog_source")
        val catalogLayout = stringPreferencesKey("catalog_layout")
        val catalogColumns = intPreferencesKey("catalog_columns")
        val catalogSort = intPreferencesKey("catalog_sort")
    }

    /** Préférences EFFECTIVES : globales, surchargées par celles du profil courant (voir ProfilePrefs). */
    val flow: Flow<UserPrefs> = kotlinx.coroutines.flow.combine(globalFlow(), profiles.currentPrefs, profiles.current) { g, pp, prof ->
        pp.applyTo(g, isKids = prof?.isKids == true)
    }

    private fun globalFlow(): Flow<UserPrefs> = ctx.userPrefsDs.data.map { p ->
        UserPrefs(
            sidebarPosition = enumValueOf<SidebarPosition>(p[Keys.sidebar] ?: SidebarPosition.LEFT.name),
            theme = AppTheme.parse(p[Keys.theme]),
            defaultPlayer = enumValueOf<DefaultPlayer>(p[Keys.player] ?: DefaultPlayer.INTERNAL.name),
            autoSyncOnLaunch = p[Keys.autoSync] ?: true,
            showChannelNumbers = p[Keys.channelNums] ?: true,
            showChannelLogos = p[Keys.channelLogos] ?: true,
            guideNameWidth = p[Keys.guideNameWidth] ?: "normal",
            channelNumbering = p[Keys.channelNumbering] ?: "auto",
            channelSort = p[Keys.channelSort] ?: "source",
            hideAdultCategories = p[Keys.hideAdult] ?: false,
            resumePlayback = p[Keys.resume] ?: true,
            autoPlayNextEpisode = p[Keys.autoPlayNext] ?: true,
            launchAtBoot = p[Keys.launchAtBoot] ?: false,
            autoPlayLastOnLaunch = p[Keys.autoPlayLast] ?: false,
            syncIntervalHours = p[Keys.syncInterval] ?: 0,
            lastSyncAtMs = p[Keys.lastSyncAt] ?: 0L,
            workerBaseUrl = p[Keys.workerBase] ?: "",
            hasSeenOnboarding = p[Keys.seenOnboarding] ?: false,
            settingsLevel = settingsLevelFrom(p).key,
            language = p[Keys.language] ?: "system",
            timeZone = p[Keys.timeZone] ?: "",
            timeFormat = com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.parse(p[Keys.timeFormat]).key,
            bottomTabs = p[Keys.bottomTabs] ?: "",
            hiddenMenu = p[Keys.hiddenMenu] ?: "",
            liveCatsSide = p[Keys.liveCatsSide] ?: false,
            groupVariants = p[Keys.groupVariants] ?: false,
            guideSpan = p[Keys.guideSpan] ?: "normal",
            extraEpg = p[Keys.extraEpg] ?: com.ultratv.tv.nativeapp.data.xmltv.ExtraEpg.DEFAULT,
            extraEpgChosen = p[Keys.extraEpg] != null,
            configPassword = p[Keys.configPassword] ?: "",
            telemetryEnabled = p[Keys.telemetry] ?: true,   // active par défaut ; le choix de l'utilisateur est respecté
            syncDisplayPrefs = p[Keys.syncDisplayPrefs] ?: true,
            bufferSeconds = p[Keys.bufferSec] ?: 30,
            autoFrameRate = p[Keys.autoFrameRate] ?: true,
            videoQuality = p[Keys.videoQuality] ?: "auto",
            maxHeight = p[Keys.maxHeight] ?: "auto",
            tunneledPlayback = p[Keys.tunneledPlayback] ?: false,
            zapVertical = p[Keys.zapVertical] ?: false,
            videoSurface = p[Keys.videoSurface] ?: "auto",
            preferSoftwareDecoder = p[Keys.preferSwDec] ?: false,
            epgTimeOffsetMin = p[Keys.epgOffsetMin] ?: 0,
            localLogosFolderUri = p[Keys.localLogosUri] ?: "",
            playerEngine = p[Keys.playerEngine] ?: "auto",
            // Ancienne case « décodeur logiciel » : respectée tant que rien n'a été choisi dans le nouveau réglage.
            decoderMode = p[Keys.decoderMode] ?: if (p[Keys.preferSwDec] == true) "sw" else "auto",
            bufferPreset = p[Keys.bufferPreset] ?: "auto",
            bufMinSec = p[Keys.bufMin] ?: 5, bufMaxSec = p[Keys.bufMax] ?: 30, bufStartSec = p[Keys.bufStart] ?: 2,
            bufRebufferSec = p[Keys.bufRebuffer] ?: 3, bufMaxMb = p[Keys.bufMb] ?: 32,
            syncMode = p[Keys.syncMode] ?: "auto", syncHour = p[Keys.syncHour] ?: 3, syncLive = p[Keys.syncLive] ?: true, syncEpg = p[Keys.syncEpg] ?: true,
            syncVod = p[Keys.syncVod] ?: true, syncSeries = p[Keys.syncSeries] ?: true, syncUnmeteredOnly = p[Keys.syncUnmetered] ?: true,
            languages = p[Keys.languages] ?: "", includeMulti = p[Keys.includeMulti] ?: true, preferredQuality = p[Keys.preferredQuality] ?: "auto", includeUnknownLang = p[Keys.includeUnknown] ?: true,
            accent = p[Keys.accent] ?: "red", textSize = p[Keys.textSize] ?: "normal", uiSize = p[Keys.uiSize] ?: "normal", screenEdges = p[Keys.screenEdges] ?: "small", simpleSize = p[Keys.simpleSize] ?: "normal", animations = p[Keys.animations] ?: "auto",
            homeOrder = p[Keys.homeOrder] ?: "", homeHidden = p[Keys.homeHidden] ?: "", startScreen = p[Keys.startScreen] ?: "", lastScreen = p[Keys.lastScreen] ?: "",
            sportSection = p[Keys.sportSection] ?: false,
            tvHomeChannels = p[Keys.tvHomeChannels],
            catalogSource = p[Keys.catalogSource] ?: "provider", catalogLayout = p[Keys.catalogLayout] ?: "split",
            catalogColumns = p[Keys.catalogColumns] ?: 0, catalogSort = p[Keys.catalogSort] ?: 0,
        )
    }

    suspend fun setSidebar(pos: SidebarPosition) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.SIDEBAR, pos.name)
    suspend fun setTheme(t: AppTheme) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.THEME, t.name)
    suspend fun setDefaultPlayer(p: DefaultPlayer) = update { it[Keys.player] = p.name }
    suspend fun setAutoSync(v: Boolean) = update { it[Keys.autoSync] = v }
    suspend fun setShowChannelNumbers(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.CHANNEL_NUMBERS, v.toString())
    suspend fun setShowChannelLogos(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.CHANNEL_LOGOS, v.toString())
    suspend fun setChannelNumbering(key: String) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.CHANNEL_NUMBERING, key)
    suspend fun setChannelSort(key: String) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.CHANNEL_SORT, key)
    suspend fun setGuideNameWidth(key: String) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.GUIDE_NAME_WIDTH, key)
    suspend fun setHideAdult(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.HIDE_ADULT, v.toString())
    suspend fun setResumePlayback(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.RESUME, v.toString())
    suspend fun setAutoPlayNext(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.AUTOPLAY_NEXT, v.toString())
    suspend fun setLaunchAtBoot(v: Boolean) = update { it[Keys.launchAtBoot] = v }
    suspend fun setAutoPlayLast(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.AUTOPLAY_LAST, v.toString())
    suspend fun setSyncInterval(hours: Int) = update { it[Keys.syncInterval] = hours }
    suspend fun setLastSyncAt(ms: Long) = update { it[Keys.lastSyncAt] = ms }
    suspend fun setWorkerBase(url: String) = update { it[Keys.workerBase] = url.trim() }
    suspend fun markOnboardingSeen() = update { it[Keys.seenOnboarding] = true }
    suspend fun setSettingsLevel(level: com.ultratv.tv.nativeapp.ui.settings.SettingsLevel) = update {
        it[Keys.settingsLevel] = level.key
        it[Keys.settingsLevelChosen] = true
    }
    /**
     * Fige au démarrage le niveau des réglages : Expert pour un utilisateur existant (assistant passé ou sources déjà
     * présentes), Simple pour une installation neuve. Un niveau choisi dans le sélecteur est gardé.
     */
    suspend fun initSettingsLevel(hasProviders: Boolean) = update { fixSettingsLevel(it, hasProviders) }
    /** Langue de l'interface : celle du PROFIL (partagée entre appareils) ; la valeur de l'appareil sert aux profils sans choix. */
    suspend fun setLanguage(code: String) {
        update { it[Keys.language] = code }
        profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.UI_LANGUAGE, code)
    }
    suspend fun setTimeZone(id: String) = update { it[Keys.timeZone] = id }
    suspend fun setBottomTabs(routes: List<String>) = update { it[Keys.bottomTabs] = routes.joinToString(",") }
    suspend fun setHiddenMenu(routes: Set<String>) = update { it[Keys.hiddenMenu] = routes.joinToString(",") }
    suspend fun setLiveCatsSide(on: Boolean) = update { it[Keys.liveCatsSide] = on }
    suspend fun setGroupVariants(on: Boolean) = update { it[Keys.groupVariants] = on }
    suspend fun setGuideSpan(key: String) = update { it[Keys.guideSpan] = key }
    suspend fun setTimeFormat(key: String) = update { it[Keys.timeFormat] = com.ultratv.tv.nativeapp.ui.common.TimeFormatPref.parse(key).key }
    suspend fun setExtraEpg(url: String) = update { it[Keys.extraEpg] = url }
    suspend fun setConfigPassword(pwd: String) = update { it[Keys.configPassword] = pwd }
    suspend fun setTelemetry(on: Boolean) = update { it[Keys.telemetry] = on }
    suspend fun setSyncDisplayPrefs(on: Boolean) = update { it[Keys.syncDisplayPrefs] = on }
    suspend fun setBufferSeconds(v: Int) = update { it[Keys.bufferSec] = v.coerceIn(5, 300) }
    suspend fun setAutoFrameRate(v: Boolean) = update { it[Keys.autoFrameRate] = v }
    suspend fun setZapVertical(v: Boolean) = update { it[Keys.zapVertical] = v }
    suspend fun setTunneledPlayback(v: Boolean) = update { it[Keys.tunneledPlayback] = v }
    suspend fun setVideoQuality(v: String) = update { it[Keys.videoQuality] = v }
    suspend fun setMaxHeight(v: String) = update { it[Keys.maxHeight] = v }
    suspend fun setVideoSurface(v: String) = update { it[Keys.videoSurface] = v }
    suspend fun setPreferSoftwareDecoder(v: Boolean) = update { it[Keys.preferSwDec] = v }
    suspend fun setEpgTimeOffsetMin(v: Int) = update { it[Keys.epgOffsetMin] = v.coerceIn(-720, 720) }
    suspend fun setLocalLogosFolderUri(uri: String) = update { it[Keys.localLogosUri] = uri }

    suspend fun setLanguages(csv: String) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.LANGUAGES, csv)
    suspend fun setPreferredQuality(v: String) = update { it[Keys.preferredQuality] = v }
    suspend fun setIncludeMulti(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.INCLUDE_MULTI, v.toString())
    suspend fun setIncludeUnknownLang(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.INCLUDE_UNKNOWN, v.toString())
    suspend fun setSyncMode(v: String) = update { it[Keys.syncMode] = v }
    suspend fun setSyncHour(v: Int) = update { it[Keys.syncHour] = v.coerceIn(0, 23) }
    suspend fun setSyncPart(part: String, on: Boolean) = update {
        when (part) { "live" -> it[Keys.syncLive] = on; "epg" -> it[Keys.syncEpg] = on; "vod" -> it[Keys.syncVod] = on; "series" -> it[Keys.syncSeries] = on }
    }
    suspend fun setSyncUnmeteredOnly(v: Boolean) = update { it[Keys.syncUnmetered] = v }
    suspend fun setAccent(key: String) = update { it[Keys.accent] = key }
    suspend fun setTextSize(key: String) = update { it[Keys.textSize] = key }
    suspend fun setUiSize(key: String) = update { it[Keys.uiSize] = key }
    suspend fun setScreenEdges(key: String) = update { it[Keys.screenEdges] = key }
    suspend fun setSimpleSize(key: String) = update { it[Keys.simpleSize] = key }
    suspend fun setAnimations(key: String) = update { it[Keys.animations] = key }
    /** Ordre et rangées masquées de l'accueil, écrits ensemble (une seule émission du flux). */
    suspend fun setHomeLayout(orderCsv: String, hiddenCsv: String) = update { it[Keys.homeOrder] = orderCsv; it[Keys.homeHidden] = hiddenCsv }
    suspend fun setStartScreen(key: String) = update { it[Keys.startScreen] = key }
    suspend fun setLastScreen(route: String) = update { it[Keys.lastScreen] = route }
    /** Mode simple du profil COURANT. */
    suspend fun setSimpleMode(v: Boolean) = profiles.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.SIMPLE_MODE, v.toString())
    suspend fun setSportSection(v: Boolean) = update { it[Keys.sportSection] = v }
    suspend fun setTvHomeChannels(v: String) = update { it[Keys.tvHomeChannels] = v }
    suspend fun setCatalogSource(v: String) = update { it[Keys.catalogSource] = v }
    suspend fun setCatalogLayout(v: String) = update { it[Keys.catalogLayout] = v }
    suspend fun setCatalogColumns(v: Int) = update { it[Keys.catalogColumns] = v }
    suspend fun setCatalogSort(v: Int) = update { it[Keys.catalogSort] = v }
    suspend fun setPlayerEngine(v: String) = update { it[Keys.playerEngine] = v }
    suspend fun setDecoderMode(v: String) = update { it[Keys.decoderMode] = v }
    suspend fun setBufferPreset(v: String) = update { it[Keys.bufferPreset] = v }
    suspend fun setCustomBuffer(minSec: Int, maxSec: Int, startSec: Int, rebufferSec: Int, maxMb: Int) = update {
        it[Keys.bufMin] = minSec.coerceIn(1, 120); it[Keys.bufMax] = maxSec.coerceIn(2, 300); it[Keys.bufStart] = startSec.coerceIn(1, 30)
        it[Keys.bufRebuffer] = rebufferSec.coerceIn(1, 60); it[Keys.bufMb] = maxMb.coerceIn(4, 256)
    }
    /** « Revenir en automatique » : efface tous les choix manuels de lecture. */
    suspend fun resetPlaybackToAuto() = update {
        it[Keys.playerEngine] = "auto"; it[Keys.decoderMode] = "auto"; it[Keys.bufferPreset] = "auto"; it[Keys.preferSwDec] = false; it[Keys.maxHeight] = "auto"
    }

    private suspend inline fun update(crossinline block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        ctx.userPrefsDs.edit { block(it) }
    }
}

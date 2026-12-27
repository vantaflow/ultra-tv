package com.ultratv.tv.nativeapp

import com.ultratv.tv.nativeapp.ui.mobile.navigateTopLevel
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.common.design
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import com.ultratv.tv.nativeapp.data.prefs.SidebarPosition
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.repo.HistoryRepository
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.sync.SyncScheduler
import com.ultratv.tv.nativeapp.nav.Routes
import com.ultratv.tv.nativeapp.ui.AppViewModel
import com.ultratv.tv.nativeapp.ui.categories.CategoriesScreen
import com.ultratv.tv.nativeapp.ui.common.ScreenFocusHost
import com.ultratv.tv.nativeapp.ui.components.SidebarNav
import com.ultratv.tv.nativeapp.ui.favorites.FavoritesScreen
import com.ultratv.tv.nativeapp.ui.guide.GuideGridScreen
import com.ultratv.tv.nativeapp.ui.home.HomeScreen
import com.ultratv.tv.nativeapp.ui.live.LiveScreen
import com.ultratv.tv.nativeapp.ui.movies.MovieDetailScreen
import com.ultratv.tv.nativeapp.ui.player.PlayerScreen
import com.ultratv.tv.nativeapp.ui.search.SearchScreen
import com.ultratv.tv.nativeapp.ui.series.SeriesDetailScreen
import com.ultratv.tv.nativeapp.ui.settings.SettingsScreen
import com.ultratv.tv.nativeapp.ui.theme.UltraTvTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Carries a one-shot "open this URL+title in the player as soon as the
 * Composition is up" intent. Set by [MainActivity.kickoffStartupTasks] when
 * `autoPlayLastOnLaunch` is enabled; consumed by [UltraTvAppRoot] once.
 */
object StartupNav {
    data class Pending(val url: String, val title: String)
    val pending = MutableStateFlow<Pending?>(null)
    /** Route à ouvrir une fois l'application affichée (ex. « Regarder le direct » depuis le chargement). */
    val pendingRoute = MutableStateFlow<String?>(null)
    /** Catégorie du direct demandée par lien (`ultratv://live?category=…`) : consommée une fois par l'écran Direct. */
    val liveCategory = MutableStateFlow<String?>(null)
    /** Écran d'ouverture déjà décidé : avant, l'accueil affiché au démarrage aurait écrasé le « Dernier écran » mémorisé. */
    val startupDecided = MutableStateFlow(false)
    /** Premier écran (« Qui regarde ? », assistant ou accueil) affiché : la synchro de démarrage attend ce signal (plafond 20 s). */
    val firstScreenShown = MutableStateFlow(false)
    /** Débogage uniquement : rubrique de Réglages à ouvrir. */
    val debugRub = MutableStateFlow<Int?>(null)
    /** Demande d'appairage cloud depuis un autre écran (accueil vide) : Réglages › Sources la consomme. */
    val cloudPairRequest = MutableStateFlow(false)
    /** Demande d'envoi depuis le téléphone (accueil vide) : Réglages › Sources ouvre la fenêtre « Depuis le téléphone ». */
    val phoneSendRequest = MutableStateFlow(false)
    /** Demande d'ouverture de la Recherche (touche Recherche / micro de la télécommande), depuis n'importe quel écran. */
    val searchRequest = MutableStateFlow(0)
    /** Build debug : requête préremplie (Recherche) et thème forcé (captures). */
    val debugQuery = MutableStateFlow<String?>(null)
    val debugTheme = MutableStateFlow<String?>(null)
    /** Accueil vide (tactile) : ouvrir Réglages et lancer l'appairage cloud. */
    val startPairing = MutableStateFlow(false)
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private companion object { const val REQ_CHANNEL_BROWSABLE = 4107 }

    // Tout ce qui ne sert qu'en tâche de fond est injecté en Lazy et résolu sur Dispatchers.IO : avant, l'injection de
    // l'activité construisait sur le thread principal ProviderRepository (OkHttp + clients), CloudSyncManager (lectures
    // synchrones de préférences), RemindersScheduler (canal de notification, Binder), RecordingScheduler… avant setContent.
    @Inject lateinit var prefsStore: dagger.Lazy<UserPreferencesStore>
    @Inject lateinit var providerRepo: dagger.Lazy<ProviderRepository>
    @Inject lateinit var historyRepo: dagger.Lazy<HistoryRepository>
    @Inject lateinit var playback: PlaybackContext
    @Inject lateinit var syncCoordinator: dagger.Lazy<com.ultratv.tv.nativeapp.data.sync.SyncCoordinator>
    @Inject lateinit var deepLinks: dagger.Lazy<com.ultratv.tv.nativeapp.nav.DeepLinkHandler>
    @Inject lateinit var recordingScheduler: dagger.Lazy<com.ultratv.tv.nativeapp.data.recording.RecordingScheduler>
    @Inject lateinit var cloudSync: dagger.Lazy<com.ultratv.tv.nativeapp.data.config.CloudSyncManager>
    @Inject lateinit var remindersScheduler: dagger.Lazy<com.ultratv.tv.nativeapp.data.reminders.RemindersScheduler>
    @Inject lateinit var groupKeyBackfill: dagger.Lazy<com.ultratv.tv.nativeapp.data.repo.GroupKeyBackfill>
    @Inject lateinit var vpn: dagger.Lazy<com.ultratv.tv.nativeapp.data.net.vpn.VpnManager>
    @Inject lateinit var googleTv: dagger.Lazy<com.ultratv.tv.nativeapp.data.tv.GoogleTvSync>
    @Inject lateinit var phoneRemote: dagger.Lazy<com.ultratv.tv.nativeapp.data.remote.RemoteController>
    @Inject lateinit var remoteBus: com.ultratv.tv.nativeapp.data.remote.RemoteBus

    override fun onStop() {
        super.onStop()
        com.ultratv.tv.nativeapp.ui.common.AppForeground.visible = false
        com.ultratv.tv.nativeapp.perf.PerfTelemetry.setTracking(false)
        // Passage en arrière-plan : les journaux en attente partent en un seul envoi groupé.
        RemoteLog.flushNow()
        // Télécommande sur le téléphone : le serveur local s'arrête quand l'appli quitte le premier plan.
        lifecycleScope.launch(Dispatchers.IO) { runCatching { phoneRemote.get().onForeground(false) } }
    }

    override fun onStart() {
        super.onStart()
        com.ultratv.tv.nativeapp.ui.common.AppForeground.visible = true
        // Réglage « 24 heures » du système changé pendant que l'appli était en arrière-plan.
        com.ultratv.tv.nativeapp.ui.common.EpgClock.system24 = android.text.format.DateFormat.is24HourFormat(this)
        com.ultratv.tv.nativeapp.perf.PerfTelemetry.setTracking(true)
        lifecycleScope.launch(Dispatchers.IO) { runCatching { phoneRemote.get().onForeground(true) } }
        // Retour sur l'appli (sortie de veille comprise) : guide rechargé s'il est périmé — l'appli reste en mémoire
        // des jours sur une box et le guide ne couvre que les 24 h suivant sa synchro.
        // Démarrage à froid : attend le premier écran (plafond 20 s). La purge du guide (DELETE sur toute la table epg) et
        // son import tenaient la connexion d'écriture de Room ; or chaque flux Room qui démarre (sources, profils,
        // préférences du profil) doit l'obtenir pour poser ses déclencheurs : le premier écran attendait jusqu'à 30-50 s
        // sur les box lentes. Au retour sur l'appli (premier écran déjà affiché), aucune attente.
        lifecycleScope.launch(Dispatchers.IO) {
            com.ultratv.tv.nativeapp.ui.startup.StartupSyncGate.awaitFirstScreen(StartupNav.firstScreenShown)
            providerRepo.get().refreshEpgIfStale()
        }
        // Appareil révoqué depuis le tableau de bord : vu au retour sur l'appli (sources du cloud retirées aussitôt).
        lifecycleScope.launch(Dispatchers.IO) {
            com.ultratv.tv.nativeapp.ui.startup.StartupSyncGate.awaitFirstScreen(StartupNav.firstScreenShown)
            runCatching { cloudSync.get().syncOnForeground() }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // SplashScreen API : affiche le thème de lancement tout de suite et évite
        // l'écran noir pendant l'init Hilt/Room.
        installSplashScreen()
        com.ultratv.tv.nativeapp.ui.startup.StartupTraceLog.mark("activity")
        super.onCreate(savedInstanceState)
        // Réglage caché de mesure du Guide (extra d'intent au lancement, voir GuideDebug) : faux pour un lancement normal.
        com.ultratv.tv.nativeapp.ui.guide.GuideDebug.readFrom(intent)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (!com.ultratv.tv.nativeapp.ui.common.isTelevision(this)) {
            // Téléphone / tablette : barres système transparentes (le contenu passe dessous, les marges viennent des insets).
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (android.os.Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        }
        RemoteLog.info("activity", "onCreate restoredState=${savedInstanceState != null}")
        handleDebugIntent(intent)
        handleDeepLink(intent)
        // Ré-arme rappels et enregistrements programmés (alarmes perdues après une mise à jour ou un arrêt forcé).
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { remindersScheduler.get().rescheduleAll() }
            runCatching { recordingScheduler.get().rearmAll() }
        }
        // Dernier recours (enregistré AVANT la navigation et les dialogues, donc appelé seulement si aucun ne gère Retour) :
        // un appui court ne ferme plus l'appli, il rappelle comment la quitter (appui long).
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            private var lastPress = 0L
            override fun handleOnBackPressed() {
                // Téléphone / tablette : le Retour est souvent un geste, impossible à maintenir → deux appuis rapprochés.
                val tv = com.ultratv.tv.nativeapp.ui.common.isTelevision(this@MainActivity)
                val now = android.os.SystemClock.uptimeMillis()
                if (!tv && com.ultratv.tv.nativeapp.ui.common.BackHold.isSecondPress(now, lastPress)) { finish(); return }
                lastPress = now
                RemoteLog.info("keys", "back at root: stay")
                lifecycleScope.launch {
                    val lang = com.ultratv.tv.nativeapp.i18n.AppLang.fromCode(runCatching { prefsStore.get().flow.first().language }.getOrDefault(""))
                    val msg = if (tv) R.string.back_hold_to_exit else R.string.back_again_to_exit
                    // Bandeau de l'appli plutôt qu'un Toast système : sur Android 7.1, un Toast affiché alors que l'activité
                    // se ferme lève BadTokenException hors de notre code (plantage vu sur box rockchip).
                    com.ultratv.tv.nativeapp.ui.common.Toaster.show(com.ultratv.tv.nativeapp.i18n.I18n.string(lang, msg))
                }
            }
        })
        setContent { Root() }
        com.ultratv.tv.nativeapp.ui.startup.StartupTraceLog.mark("content")
        // Télécommande sur le téléphone : flèches / OK / Retour injectés DANS l'appli (aucune permission système).
        lifecycleScope.launch {
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                remoteBus.actions.collect { a -> if (a is com.ultratv.tv.nativeapp.data.remote.RemoteAction.Key) injectKey(a.key) }
            }
        }
        com.ultratv.tv.nativeapp.perf.PerfTelemetry.attach(this)
        // Android 12+ : le geste « accueil » entre en image dans l'image sans passer par onUserLeaveHint, tant que le lecteur est affiché.
        if (android.os.Build.VERSION.SDK_INT >= 31 && !com.ultratv.tv.nativeapp.ui.common.isTelevision(this)) {
            lifecycleScope.launch {
                androidx.compose.runtime.snapshotFlow { com.ultratv.tv.nativeapp.ui.design.Ux.playerActive }.collect { shown ->
                    runCatching {
                        setPictureInPictureParams(
                            android.app.PictureInPictureParams.Builder().setAspectRatio(android.util.Rational(16, 9)).setAutoEnterEnabled(shown).build(),
                        )
                    }
                }
            }
        }
        kickoffStartupTasks(coldStart = savedInstanceState == null)
        // Google TV : invite système « Afficher la chaîne Nouveautés sur l'accueil ? », une seule fois, quand la chaîne
        // existe sans être affichée. Après l'accueil (30 s), jamais pendant une lecture ni appli en arrière-plan.
        lifecycleScope.launch {
            kotlinx.coroutines.delay(45_000)
            if (!com.ultratv.tv.nativeapp.ui.common.AppForeground.visible || com.ultratv.tv.nativeapp.ui.design.Ux.playerActive) return@launch
            runCatching {
                val intent = kotlinx.coroutines.withContext(Dispatchers.IO) { googleTv.get().browsableRequest() } ?: return@runCatching
                @Suppress("DEPRECATION") startActivityForResult(intent, REQ_CHANNEL_BROWSABLE)
            }
        }
        // Chaîne d'accueil activée dans Réglages : invite système « Afficher sur l'accueil ? » dès sa publication, tant que
        // l'appli est au premier plan. Rien sur un appareil qui n'est pas une TV.
        if (com.ultratv.tv.nativeapp.ui.common.isTelevision(this)) lifecycleScope.launch {
            kotlinx.coroutines.delay(10_000)
            val sync = runCatching { kotlinx.coroutines.withContext(Dispatchers.IO) { googleTv.get() } }.getOrNull() ?: return@launch
            repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                sync.browsablePrompts.collect { intent ->
                    runCatching { @Suppress("DEPRECATION") startActivityForResult(intent, REQ_CHANNEL_BROWSABLE) }
                }
            }
        }
        // Auto-update flow: query GitHub Releases on launch and, if a newer
        // version is found, download + fire the system install Intent without
        // asking the user first. They still get the OS's "Install this app?"
        // prompt — that one can't be skipped without device-owner privileges.
        lifecycleScope.launch {
            // Pas pendant le démarrage : on laisse l'interface devenir interactive d'abord
            // (et l'invite système d'installation ne vole pas le focus au lancement).
            kotlinx.coroutines.delay(30_000)
            val info = com.ultratv.tv.nativeapp.update.UpdateChecker.checkForUpdate()
                ?: return@launch
            com.ultratv.tv.nativeapp.RemoteLog.info(
                "update",
                "auto-installing ${info.tag}",
            )
            runCatching {
                com.ultratv.tv.nativeapp.update.UpdateChecker
                    .downloadAndInstall(this@MainActivity, info)
            }.onFailure {
                com.ultratv.tv.nativeapp.RemoteLog.warn(
                    "update",
                    "auto-install failed: ${it.javaClass.simpleName} ${it.message}",
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CHANNEL_BROWSABLE) runCatching { googleTv.get().onBrowsableResult(resultCode == RESULT_OK) }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleDebugIntent(intent)
        handleDeepLink(intent)
    }

    /** Lien profond `ultratv://…` (notification de rappel, Google TV) : résolu dans le catalogue local. */
    private fun handleDeepLink(intent: android.content.Intent?) {
        // Recherche vocale : ACTION_SEARCH + requête ; sinon lien profond ultratv://… (VIEW).
        val voiceQuery = if (intent?.action == android.content.Intent.ACTION_SEARCH) intent.getStringExtra(android.app.SearchManager.QUERY)?.trim()?.takeIf { it.isNotEmpty() } else null
        val link = voiceQuery?.let { com.ultratv.tv.nativeapp.nav.DeepLink.Search(it) }
            ?: com.ultratv.tv.nativeapp.nav.DeepLink.resolve(intent?.data?.toString()) ?: return
        lifecycleScope.launch(Dispatchers.IO) { runCatching { deepLinks.get().handle(link) } }
    }

    /** Build debug seulement : `am start --es debug_route settings --ei debug_rub 1` ouvre un écran précis (captures, tests). */
    private fun handleDebugIntent(intent: android.content.Intent?) {
        if (!BuildConfig.DEBUG || intent == null) return
        intent.getStringExtra("debug_route")?.let { StartupNav.pendingRoute.value = it }
        intent.getStringExtra("debug_query")?.let { StartupNav.debugQuery.value = it }
        intent.getStringExtra("debug_theme")?.let { StartupNav.debugTheme.value = it }
        com.ultratv.tv.nativeapp.ui.common.DebugConnectivity.forceOffline = intent.getBooleanExtra("debug_offline", false)
        if (intent.hasExtra("debug_rub")) StartupNav.debugRub.value = intent.getIntExtra("debug_rub", 0)
        // Mesures (debug) : moteur (auto|exo|vlc), décodage (auto|hw|sw) et préréglage de tampon.
        if (intent.hasExtra("debug_simple")) intent.getBooleanExtra("debug_simple", false).let { v -> lifecycleScope.launch(Dispatchers.IO) { prefsStore.get().setSimpleMode(v) } }
        intent.getStringExtra("debug_lang")?.let { v -> lifecycleScope.launch(Dispatchers.IO) { prefsStore.get().setLanguage(v) } }
        intent.getStringExtra("debug_engine")?.let { v -> lifecycleScope.launch(Dispatchers.IO) { prefsStore.get().setPlayerEngine(v) } }
        intent.getStringExtra("debug_decoder")?.let { v -> lifecycleScope.launch(Dispatchers.IO) { prefsStore.get().setDecoderMode(v) } }
        intent.getStringExtra("debug_buffer")?.let { v -> lifecycleScope.launch(Dispatchers.IO) { prefsStore.get().setBufferPreset(v) } }
        // Captures d'écran automatiques (CI, émulateur) : source Xtream « url|utilisateur|mot de passe » ajoutée, choisie
        // par défaut et synchronisée, seulement s'il n'y a encore aucune source (jamais en release : BuildConfig.DEBUG).
        intent.getStringExtra("debug_xtream")?.split('|')?.takeIf { it.size == 3 }?.let { (url, user, pass) ->
            lifecycleScope.launch(Dispatchers.IO) {
                val repo = providerRepo.get()
                if (repo.firstActive() != null) return@launch
                val id = repo.addXtream("Démo", url, user, pass)
                repo.setDefault(id)
                syncCoordinator.get().request(id, force = true)
            }
        }
    }

    /** Activité gardée pendant le changement (configChanges) : même réapplication que l'Application, au cas où elle passe après. */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        com.ultratv.tv.nativeapp.i18n.I18n.onConfigurationChanged(if (newConfig.locales.isEmpty) null else newConfig.locales[0])
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        com.ultratv.tv.nativeapp.ui.mobile.PipState.active = isInPictureInPictureMode
    }

    /**
     * When the user presses Home while a stream is playing, enter PiP so the
     * stream keeps going in a corner. Falls back silently on devices that
     * don't support it (some TV firmwares).
     */
    /** Touches Recherche et micro de la télécommande : ouvrent la Recherche par-dessus l'écran courant (Retour y revient). */
    private val keyGuard = com.ultratv.tv.nativeapp.ui.common.KeyGuard { RemoteLog.info("keys", it) }

    /** Appui long sur Retour en cours : l'appli se ferme, le relâchement est avalé (pas de retour arrière en plus). */
    private var backLongFired = false

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.keyCode == android.view.KeyEvent.KEYCODE_BACK) {
            val long = event.isLongPress || com.ultratv.tv.nativeapp.ui.common.BackHold.isLong(event.eventTime, event.downTime)
            if (event.action == android.view.KeyEvent.ACTION_DOWN) {
                if (event.repeatCount == 0) backLongFired = false
                else if (!backLongFired && long) { backLongFired = true; RemoteLog.info("keys", "back long press: exit"); finish(); return true }
                if (backLongFired) return true
            } else if (event.action == android.view.KeyEvent.ACTION_UP) {
                if (backLongFired) { backLongFired = false; return true }
                // Télécommandes qui n'envoient pas de répétitions : la durée se lit au relâchement.
                if (long) { RemoteLog.info("keys", "back long press (up): exit"); finish(); return true }
            }
        }
        if (event.action != android.view.KeyEvent.ACTION_MULTIPLE && keyGuard.shouldDrop(
                event.keyCode, event.action == android.view.KeyEvent.ACTION_DOWN, event.repeatCount,
                event.eventTime, android.os.SystemClock.uptimeMillis(), event.downTime,
            )) return true
        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
            com.ultratv.tv.nativeapp.ui.common.InputClock.lastKeyCode = event.keyCode
            com.ultratv.tv.nativeapp.ui.common.InputClock.lastKeyMs = android.os.SystemClock.uptimeMillis()
        }
        if (event.keyCode == android.view.KeyEvent.KEYCODE_SEARCH || event.keyCode == android.view.KeyEvent.KEYCODE_VOICE_ASSIST) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN && event.repeatCount == 0) StartupNav.searchRequest.value += 1
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    /** Envoie une touche (appui + relâchement) au contenu de l'activité, comme une vraie télécommande. */
    private fun injectKey(k: com.ultratv.tv.nativeapp.data.remote.RemoteKey) {
        val code = when (k) {
            com.ultratv.tv.nativeapp.data.remote.RemoteKey.UP -> android.view.KeyEvent.KEYCODE_DPAD_UP
            com.ultratv.tv.nativeapp.data.remote.RemoteKey.DOWN -> android.view.KeyEvent.KEYCODE_DPAD_DOWN
            com.ultratv.tv.nativeapp.data.remote.RemoteKey.LEFT -> android.view.KeyEvent.KEYCODE_DPAD_LEFT
            com.ultratv.tv.nativeapp.data.remote.RemoteKey.RIGHT -> android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            com.ultratv.tv.nativeapp.data.remote.RemoteKey.OK -> android.view.KeyEvent.KEYCODE_DPAD_CENTER
            com.ultratv.tv.nativeapp.data.remote.RemoteKey.BACK -> android.view.KeyEvent.KEYCODE_BACK
        }
        val t = android.os.SystemClock.uptimeMillis()
        window.decorView.dispatchKeyEvent(android.view.KeyEvent(t, t, android.view.KeyEvent.ACTION_DOWN, code, 0))
        window.decorView.dispatchKeyEvent(android.view.KeyEvent(t, t + 40, android.view.KeyEvent.ACTION_UP, code, 0))
    }

    override fun onSearchRequested(): Boolean { StartupNav.searchRequest.value += 1; return true }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
        if (playback.current.value == null) return
        // TV : jamais d'image dans l'image. Beaucoup de box l'« acceptent » sans rien afficher : le son continuait
        // après avoir quitté l'application. Le lecteur se met en pause à l'arrêt de l'activité (PlayerScreen).
        if (com.ultratv.tv.nativeapp.ui.common.isTelevision(this)) return
        // Téléphone / tablette : image dans l'image seulement depuis l'écran du lecteur (jamais depuis l'accueil).
        if (!com.ultratv.tv.nativeapp.ui.mobile.shouldEnterPip(hasPlayback = true, playerShown = com.ultratv.tv.nativeapp.ui.design.Ux.playerActive)) return
        runCatching {
            val params = android.app.PictureInPictureParams.Builder()
                .setAspectRatio(android.util.Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    /**
     * Best-effort startup tasks. Both are gated by user prefs.
     *
     *  1. Auto-sync providers if `autoSyncOnLaunch` is on AND the configured
     *     [UserPrefs.syncIntervalHours] interval has elapsed since the last
     *     successful sync. Interval 0 means "every launch".
     *  2. Auto-play the most recently watched item by emitting a Pending
     *     entry on [StartupNav.pending], which the NavGraph picks up.
     */
    private fun kickoffStartupTasks(coldStart: Boolean) {
        lifecycleScope.launch(Dispatchers.IO) {
            val prefs = prefsStore.get().flow.first()
            // Écran d'ouverture (Réglages › Affichage) : seulement au vrai lancement (pas après une rotation ni une
            // recréation), et jamais par-dessus un lien profond déjà en attente. Tout de suite, avant le délai qui suit.
            val target = com.ultratv.tv.nativeapp.ui.simple.SimpleHome.startupTarget(com.ultratv.tv.nativeapp.ui.simple.simpleModeApplies(prefs.simpleMode, touch = !com.ultratv.tv.nativeapp.ui.common.isTelevision(this@MainActivity)), com.ultratv.tv.nativeapp.nav.StartScreen.parse(prefs.startScreen, prefs.autoPlayLastOnLaunch), prefs.lastScreen)
            val deepLinkPending = StartupNav.pending.value != null || StartupNav.pendingRoute.value != null
            if (coldStart && !deepLinkPending && target is com.ultratv.tv.nativeapp.nav.StartupTarget.Route) StartupNav.pendingRoute.value = target.route
            StartupNav.startupDecided.value = true
            if (coldStart && !deepLinkPending && target == com.ultratv.tv.nativeapp.nav.StartupTarget.LastChannel) {
                // Source ACTIVE (celle de l'accueil et de son historique), pas la première créée : avec plusieurs sources,
                // « Ouvrir sur la dernière chaîne » relançait une chaîne d'une autre source que celle regardée.
                val firstProvider = providerRepo.get().observeProviders().first().let { ps -> ps.firstOrNull { it.active } ?: ps.firstOrNull() }
                if (firstProvider != null) {
                    // Dernière CHAÎNE regardée ; à défaut (aucune chaîne dans l'historique), le dernier élément regardé.
                    val last = historyRepo.get().recentByKind(firstProvider.id, "LIVE", 1).first().firstOrNull()
                        ?: historyRepo.get().recent(firstProvider.id, 1).first().firstOrNull()
                    if (last != null) {
                        playback.set(PlaybackContext.Item(
                            providerId = last.providerId, kind = last.kind, remoteId = last.remoteId,
                            title = last.title, poster = last.poster, streamUrl = last.streamUrl,
                            parentRemoteId = last.parentRemoteId,
                        ))
                        StartupNav.pending.value = StartupNav.Pending(last.streamUrl, last.title)
                    }
                }
            }

            // Synchro cloud, catalogue, rappels… attendent que le premier écran soit affiché (plafond 20 s) : leurs écritures
            // longues retardaient la première émission des flux Room du premier écran sur les box lentes.
            val shownInTime = com.ultratv.tv.nativeapp.ui.startup.StartupSyncGate.awaitFirstScreen(StartupNav.firstScreenShown)
            if (!shownInTime) RemoteLog.warn("startup", "synchro de démarrage lancée sans premier écran (plafond ${com.ultratv.tv.nativeapp.ui.startup.StartupSyncGate.CAP_MS} ms)")
            // Marge après l'affichage : laisse l'accueil faire son premier rendu.
            if (shownInTime) kotlinx.coroutines.delay(1_500)

            // VPN de l'appli (Réglages › Réseau › VPN) rallumé s'il était activé, avant la synchro (qui doit passer par le
            // tunnel) mais après le premier écran. Attente plafonnée : un serveur VPN lent ne bloque pas la suite.
            val vpnStart = launch { runCatching { vpn.get().connectAtStartup() } }
            kotlinx.coroutines.withTimeoutOrNull(10_000) { vpnStart.join() }

            // Versions d'un titre : clés de regroupement des copies remplies en tâche de fond, par lots, APRÈS le premier écran
            // (sans effet une fois fait ; reprise au lancement suivant si interrompue). Le remplissage lui-même attend encore quelques secondes.
            runCatching { groupKeyBackfill.get().ensure(delayMs = 5_000) }

            // (Re-)apply the background sync schedule from the stored prefs
            // every time the app starts so a re-install / OS restart picks up
            // where we left off.
            // Une seule décision par mode (avant : posé puis annulé à chaque lancement en mode manuel).
            SyncScheduler.schedule(this@MainActivity, if (prefs.syncMode == "auto" || prefs.syncMode == "scheduled") prefs.syncIntervalHours else 0)
            // Sources du compte cloud : à l'ouverture, puis toutes les 6 h (travail périodique).
            com.ultratv.tv.nativeapp.data.config.CloudSyncWorker.schedule(this@MainActivity)
            cloudSync.get().watchDisplayPrefs()
            cloudSync.get().watchSharedState()
            runCatching { cloudSync.get().sync() }

            // Synchro incrémentale : le TTL (par partie du catalogue) décide de ce qui est rechargé ;
            // une source jamais synchronisée ou vide l'est TOUJOURS, même si la synchro auto est coupée.
            val all = providerRepo.get().observeProviders().first()
            // Mode : auto (TTL selon l'appareil/le réseau) · à chaque lancement · planifiée (travail périodique) · manuelle.
            all.forEach { p -> if (p.lastLiveSyncAt == 0L || (prefs.syncMode != "manual" && prefs.syncMode != "scheduled" && prefs.autoSyncOnLaunch)) syncCoordinator.get().request(p.id) }
            if (prefs.syncMode == "scheduled") SyncScheduler.scheduleDaily(this@MainActivity, prefs.syncHour, prefs.syncUnmeteredOnly)

        }
    }
}

@androidx.tv.material3.ExperimentalTvMaterial3Api
@Composable
private fun Root(vm: AppViewModel = hiltViewModel()) {
    val prefs by vm.prefs.collectAsState()
    val numbering by vm.numbering.collectAsState()
    val ctxForDevice = androidx.compose.ui.platform.LocalContext.current
    val lang = com.ultratv.tv.nativeapp.i18n.AppLang.fromCode(prefs.language)
    // Chiffres et heures dans la langue de l'appli, pas celle de l'appareil (avant toute mise en forme de ce rendu).
    androidx.compose.runtime.remember(lang) { com.ultratv.tv.nativeapp.i18n.I18n.applyDefaultLocale(lang); lang }
    val strings = com.ultratv.tv.nativeapp.i18n.stringsFor(lang)
    // « Système » résout la langue de l'appareil : un téléphone en arabe doit aussi passer en RTL.
    val resolvedLang = if (lang == com.ultratv.tv.nativeapp.i18n.AppLang.System &&
        androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0)?.language == "ar")
        com.ultratv.tv.nativeapp.i18n.AppLang.Arabic else lang
    val direction = if (resolvedLang == com.ultratv.tv.nativeapp.i18n.AppLang.Arabic)
        androidx.compose.ui.unit.LayoutDirection.Rtl
    else
        androidx.compose.ui.unit.LayoutDirection.Ltr
    val adaptiveVm: com.ultratv.tv.nativeapp.adaptive.AdaptiveViewModel = hiltViewModel()
    val adaptive by adaptiveVm.state.collectAsState()
    // Interface allégée (box LOW ou classe « 2 Go ») : fonds flous, fondus et animation d'ouverture réduits.
    val lowRam = adaptive.auto.lightUi
    androidx.compose.runtime.CompositionLocalProvider(
        com.ultratv.tv.nativeapp.ui.common.LocalLowRam provides lowRam,
        com.ultratv.tv.nativeapp.adaptive.LocalAdaptive provides adaptive,
        com.ultratv.tv.nativeapp.i18n.LocalStrings provides strings,
        com.ultratv.tv.nativeapp.i18n.LocalDs provides com.ultratv.tv.nativeapp.i18n.designStringsFor(lang),
        com.ultratv.tv.nativeapp.ui.mobile.LocalMobileStrings provides com.ultratv.tv.nativeapp.ui.mobile.mobileStringsFor(lang),
        com.ultratv.tv.nativeapp.ui.sport.LocalSportEnabled provides prefs.sportSection,
        com.ultratv.tv.nativeapp.ui.mobile.LocalBottomTabs provides prefs.bottomTabs,
        com.ultratv.tv.nativeapp.ui.guide.LocalGuideSpan provides com.ultratv.tv.nativeapp.data.repo.GuideSpan.parse(prefs.guideSpan),
        com.ultratv.tv.nativeapp.ui.components.LocalHiddenMenu provides androidx.compose.runtime.remember(prefs.hiddenMenu) { com.ultratv.tv.nativeapp.ui.components.hiddenMenuRoutes(prefs.hiddenMenu) },
        com.ultratv.tv.nativeapp.ui.common.LocalChannelDisplay provides com.ultratv.tv.nativeapp.ui.common.ChannelDisplay(prefs.showChannelLogos, com.ultratv.tv.nativeapp.ui.common.GuideNameWidth.NORMAL, prefs.showChannelNumbers, numbering),   // réglage retiré : largeur normale pour tous
        androidx.compose.ui.platform.LocalLayoutDirection provides direction,
        com.ultratv.tv.nativeapp.ui.design.LocalAnimations provides com.ultratv.tv.nativeapp.ui.design.Animations.resolve(
            com.ultratv.tv.nativeapp.ui.design.AnimationLevel.parse(prefs.animations), adaptive.auto.uiEffects,
        ),
    ) {
        val dbgTheme by StartupNav.debugTheme.collectAsState()
        com.ultratv.tv.nativeapp.ui.theme.ApplyUxTheme(
            dbgTheme?.let { com.ultratv.tv.nativeapp.data.prefs.AppTheme.parse(it) } ?: prefs.theme,
            accent = com.ultratv.tv.nativeapp.ui.design.AccentChoice.parse(prefs.accent),
            textSize = com.ultratv.tv.nativeapp.ui.design.TextSize.parse(prefs.textSize),
            uiSize = com.ultratv.tv.nativeapp.ui.design.UiSize.parse(prefs.uiSize),
            screenEdges = com.ultratv.tv.nativeapp.ui.design.ScreenEdges.parse(prefs.screenEdges),
        )
        com.ultratv.tv.nativeapp.ui.common.ProvideUiScale {
        UltraTvTheme {
            // L'assistant de premier lancement REMPLACE l'application au lieu de
            // se superposer : avant, l'accueil restait composé derrière (premier
            // focalisable = barre latérale), donc la télécommande pilotait un
            // écran invisible et « Suivant » ne recevait jamais le focus.
            val onboarding: com.ultratv.tv.nativeapp.ui.onboarding.OnboardingViewModel = hiltViewModel()
            val showOnboarding by onboarding.show.collectAsState()
            val profileGate: com.ultratv.tv.nativeapp.ui.profile.ProfileGateViewModel = hiltViewModel()
            val askProfile by profileGate.needsSelection.collectAsState()
            // Premier écran affiché : journal si lent, et feu vert à la synchro de démarrage.
            androidx.compose.runtime.LaunchedEffect(askProfile != null && showOnboarding != null) {
                if (askProfile != null && showOnboarding != null) {
                    com.ultratv.tv.nativeapp.ui.startup.StartupTraceLog.firstScreen()
                    StartupNav.firstScreenShown.value = true
                }
            }
            when {
                askProfile == null -> com.ultratv.tv.nativeapp.ui.startup.StartupGateWait { StartupLoading() }
                askProfile == true && showOnboarding == false -> com.ultratv.tv.nativeapp.ui.profile.WhoIsWatchingScreen()
                else -> when (showOnboarding) {
                null -> com.ultratv.tv.nativeapp.ui.startup.StartupGateWait { StartupLoading() }
                true -> {
                    // L'assistant est hors de la racine qui fournit l'OverlayHost : sans le sien,
                    // ses modales (appairage cloud, formulaires) étaient composées DANS le volet
                    // de l'étape, sous son en-tête — logo en double, boutons écrasés.
                    val onboardingOverlays = androidx.compose.runtime.remember { com.ultratv.tv.nativeapp.ui.common.OverlayHost() }
                    Box(Modifier.fillMaxSize()) {
                        androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.common.LocalOverlayHost provides onboardingOverlays) {
                            com.ultratv.tv.nativeapp.ui.onboarding.OnboardingWizard(
                                onOpenSettings = { /* user can re-enter Settings via sidebar */ },
                                vm = onboarding,
                            )
                        }
                        com.ultratv.tv.nativeapp.ui.common.OverlayLayer(onboardingOverlays)
                    }
                }
                false -> {
                    val first: com.ultratv.tv.nativeapp.ui.sync.FirstSyncViewModel = hiltViewModel()
                    val firstState by first.state.collectAsState()
                    val ui = firstState?.ui
                    when {
                        // Jamais d'écran noir muet : sur une box lente en pleine écriture du catalogue,
                        // la première réponse de la base peut prendre plusieurs secondes.
                        firstState == null -> StartupLoading()
                        ui != null -> com.ultratv.tv.nativeapp.ui.sync.FirstSyncScreen(
                            ui,
                            onWatchLive = { StartupNav.pendingRoute.value = Routes.LIVE; first.leaveToLive() },
                            onRetry = { first.retry(ui.providerId) },
                            onFixSource = { StartupNav.pendingRoute.value = Routes.SETTINGS; first.dismiss() },
                        )
                        else -> Box(Modifier.fillMaxSize()) { UltraTvAppRoot(prefs.sidebarPosition, com.ultratv.tv.nativeapp.ui.simple.homeKindFor(prefs, touch = !com.ultratv.tv.nativeapp.ui.common.isTelevision(androidx.compose.ui.platform.LocalContext.current)) == com.ultratv.tv.nativeapp.ui.simple.HomeKind.SIMPLE, com.ultratv.tv.nativeapp.ui.simple.SimpleSize.parse(prefs.simpleSize).scale) }
                    }
                }
                }
            }
            // Horaires de visionnage et temps d'écran du profil : blocage et avertissement par-dessus tout, sauf pendant « Qui regarde ? » et l'assistant.
            com.ultratv.tv.nativeapp.ui.screentime.ScreenTimeOverlay(active = askProfile == false && showOnboarding == false)
        }
        // Animation d'ouverture (700 ms) : posée AU-DESSUS de l'application, déjà en cours de chargement derrière.
        com.ultratv.tv.nativeapp.ui.design.StartupAnimation()
        }
    }
}

@androidx.tv.material3.ExperimentalTvMaterial3Api
@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
private fun UltraTvAppRoot(sidebarPosition: SidebarPosition, simpleHome: Boolean, simpleScale: Float = 1f) {
    val nav = rememberNavController()
    // Le lecteur reste sombre : état DÉRIVÉ des destinations visibles (écrit avant NavHost, donc
    // avant toute lecture des jetons par le lecteur ; aucun compteur à tenir à jour).
    val visibleEntries by nav.visibleEntries.collectAsState()
    val playerShown = com.ultratv.tv.nativeapp.ui.theme.isPlayerShown(visibleEntries.map { it.destination.route })
    if (com.ultratv.tv.nativeapp.ui.design.Ux.playerActive != playerShown) com.ultratv.tv.nativeapp.ui.design.Ux.playerActive = playerShown
    val touch = com.ultratv.tv.nativeapp.ui.mobile.LocalTouch.current
    val layout = com.ultratv.tv.nativeapp.ui.mobile.navLayoutFor(
        tv = !touch,
        widthDp = com.ultratv.tv.nativeapp.ui.common.LocalUiWidthDp.current,
        heightDp = com.ultratv.tv.nativeapp.ui.mobile.LocalUiHeightDp.current,
    )
    // Barres système : icônes sombres sur fond clair (thème clair), toujours claires dans le lecteur.
    if (touch) {
        val view = androidx.compose.ui.platform.LocalView.current
        val lightBars = com.ultratv.tv.nativeapp.ui.theme.isLightEffective(com.ultratv.tv.nativeapp.ui.design.Ux.themeLight, playerShown)
        androidx.compose.runtime.SideEffect {
            val w = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = lightBars
            c.isAppearanceLightNavigationBars = lightBars
        }
    }

    // One-shot: as soon as we have a NavController, consume any pending
    // auto-play request set during startup.
    val pending by StartupNav.pending.collectAsState()
    val pendingRoute by StartupNav.pendingRoute.collectAsState()
    LaunchedEffect(pendingRoute) {
        val r = pendingRoute ?: return@LaunchedEffect
        // Rubrique ouverte par lien (Kairo) : pas d'empilement du même écran à chaque appel.
        nav.navigate(r) { if (com.ultratv.tv.nativeapp.nav.DeepLink.isSectionRoute(r)) launchSingleTop = true }
        StartupNav.pendingRoute.value = null
    }
    val searchReq by StartupNav.searchRequest.collectAsState()
    LaunchedEffect(searchReq) {
        if (searchReq > 0 && nav.currentBackStackEntry?.destination?.route != Routes.SEARCH) nav.navigate(Routes.SEARCH) { launchSingleTop = true }
    }
    LaunchedEffect(pending) {
        val p = pending ?: return@LaunchedEffect
        // Lecture demandée depuis le téléphone pendant que le lecteur est ouvert : on le remplace, on n'en empile pas un second.
        if (nav.currentBackStackEntry?.destination?.route?.startsWith("player") == true) nav.popBackStack()
        nav.navigate(Routes.player(p.url, p.title))
        StartupNav.pending.value = null
    }

    val overlays = androidx.compose.runtime.remember { com.ultratv.tv.nativeapp.ui.common.OverlayHost() }
    // Session du Direct partagée entre l'aperçu de la liste et le lecteur plein écran (OK sans rechargement du flux).
    val liveScope = androidx.compose.runtime.rememberCoroutineScope()
    val sharedLive = androidx.compose.runtime.remember { com.ultratv.tv.nativeapp.ui.player.engine.SharedLiveSession(liveScope) }
    androidx.compose.runtime.DisposableEffect(sharedLive) { onDispose { sharedLive.stop() } }
    // Mémoire au plus bas (niveau critique / onLowMemory) : l'aperçu vidéo de la liste est fermé (jamais le plein écran).
    androidx.compose.runtime.DisposableEffect(sharedLive) {
        val reg = com.ultratv.tv.nativeapp.data.memory.MemoryPressure.register(com.ultratv.tv.nativeapp.data.memory.MemoryPressure.Severity.CRITICAL) { sharedLive.stopPreview() }
        onDispose { reg.close() }
    }
    val openSearch: () -> Unit = { nav.navigate(Routes.SEARCH) { launchSingleTop = true } }
    val navBack: () -> Unit = { nav.popBackStack() }
    Surface(
        modifier = Modifier.fillMaxSize(),
        colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
    ) {
      // Entrée « Replay » des menus : seulement si la source active a au moins une chaîne avec archive.
      val replayMenu: com.ultratv.tv.nativeapp.ui.replay.ReplayMenuViewModel = hiltViewModel()
      val replayOn by replayMenu.available.collectAsState()
      androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.replay.LocalReplayEnabled provides replayOn, com.ultratv.tv.nativeapp.ui.common.LocalOverlayHost provides overlays, com.ultratv.tv.nativeapp.ui.mobile.LocalOpenSearch provides openSearch, com.ultratv.tv.nativeapp.ui.mobile.LocalNavBack provides navBack, com.ultratv.tv.nativeapp.ui.player.engine.LocalSharedLive provides sharedLive) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        val backEntryRoute by nav.currentBackStackEntryAsState()
        // « Ouvrir sur › Dernier écran » : la dernière rubrique ouverte est mémorisée (fiches, lecteur et réglages ignorés).
        val rememberRoute = com.ultratv.tv.nativeapp.nav.rememberableScreen(backEntryRoute?.destination?.route)
        val appVm: com.ultratv.tv.nativeapp.ui.AppViewModel = hiltViewModel()
        val decided by StartupNav.startupDecided.collectAsState()
        androidx.compose.runtime.LaunchedEffect(rememberRoute, decided) { if (decided && rememberRoute != null) appVm.setLastScreen(rememberRoute) }
        val onPlayer = com.ultratv.tv.nativeapp.ui.mobile.isFullscreenRoute(backEntryRoute?.destination?.route)
        // Menu latéral de la TV : Retour l'ouvre (RailBackHandler, en fin de racine).
        val railMenu = androidx.compose.runtime.remember { com.ultratv.tv.nativeapp.ui.components.RailMenuState() }
        when (layout) {
            com.ultratv.tv.nativeapp.ui.mobile.NavLayout.BOTTOM_TABS, com.ultratv.tv.nativeapp.ui.mobile.NavLayout.SIDE_RAIL -> {
                val profileVm: com.ultratv.tv.nativeapp.ui.profile.ProfileViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                val prof by profileVm.current.collectAsState()
                com.ultratv.tv.nativeapp.ui.mobile.MobileScaffold(
                    layout = layout, navController = nav, fullscreen = onPlayer,
                    profile = prof?.let { com.ultratv.tv.nativeapp.ui.mobile.ProfileChip(it.initial, it.color) },
                    onProfile = { profileVm.requestSwitch() },
                    banner = { com.ultratv.tv.nativeapp.ui.common.SyncStatusBanner(onFixSource = { nav.navigate(Routes.SETTINGS) }) },
                ) { ScaledForSimple(simpleHome, simpleScale) { NavGraph(nav, simpleHome) } }
            }
            com.ultratv.tv.nativeapp.ui.mobile.NavLayout.TV_RAIL -> Column(Modifier.fillMaxSize()) {
                com.ultratv.tv.nativeapp.ui.common.SyncStatusBanner(onFixSource = { nav.navigate(Routes.SETTINGS) })
                // Le contenu est décalé de la largeur REPLIÉE du rail ; le rail déplié passe par-dessus
                // (même Box) sans jamais décaler ni re-mesurer le contenu.
                // Le lecteur est plein écran : ni rail ni marge (sinon le rail volerait le focus et recouvrirait la vidéo).
                val backEntry by nav.currentBackStackEntryAsState()
                // Mode simple : les grandes tuiles remplacent le menu sur l'écran d'accueil (rail masqué, contenu sans marge).
                val fullscreen = backEntry?.destination?.route?.startsWith("player") == true ||
                    com.ultratv.tv.nativeapp.ui.simple.SimpleHome.railHidden(simpleHome, backEntry?.destination?.route)
                val contentFocus = androidx.compose.runtime.remember { com.ultratv.tv.nativeapp.ui.common.ContentFocusMemory() }
                Box(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(start = if (fullscreen) 0.dp else com.ultratv.tv.nativeapp.ui.components.RAIL_COLLAPSED_PX.let { (it / 2f).dp })
                            // Retour du menu latéral (Droite) : le focus revient sur l'élément qu'on avait quitté (ex. « Regarder »
                            // du bandeau), pas sur l'élément le plus proche géométriquement de l'entrée du menu (tuile « Films »).
                            .focusProperties { enter = { contentFocus.target() } }.focusGroup(),
                    ) {
                        androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.common.LocalContentFocusMemory provides contentFocus, com.ultratv.tv.nativeapp.ui.components.LocalRailMenu provides railMenu) { ScaledForSimple(simpleHome, simpleScale) { NavGraph(nav, simpleHome) } }
                    }
                    if (!fullscreen) SidebarNav(navController = nav, menu = railMenu)
                }
            }
        }
        com.ultratv.tv.nativeapp.ui.common.OverlayLayer(overlays)
        com.ultratv.tv.nativeapp.ui.common.ToasterHost()
        run {
            val revoked by com.ultratv.tv.nativeapp.data.config.CloudRevoked.flag.collectAsState()
            val Dr = com.ultratv.tv.nativeapp.i18n.LocalDs.current
            LaunchedEffect(revoked) { if (revoked) com.ultratv.tv.nativeapp.ui.common.Toaster.err(Dr.cloudRevoked) }
        }
        com.ultratv.tv.nativeapp.ui.common.ReminderBannerHost()
        // Demande « Reprendre sur cet appareil ? » venue d'un autre appareil du compte (jamais de lecture sans réponse).
        com.ultratv.tv.nativeapp.ui.common.HandoffHost()
        // Alertes de l’administrateur (tableau de bord) : pendant la lecture plein écran, seules les urgentes (en bandeau).
        com.ultratv.tv.nativeapp.ui.common.AnnouncementHost(suppressed = onPlayer)
        // Posé en DERNIER : les gestionnaires de Retour les plus récents passent d'abord (fenêtres, alertes, écrans), puis celui-ci,
        // puis le retour arrière du graphe, puis la règle de sortie de l'activité.
        if (layout == com.ultratv.tv.nativeapp.ui.mobile.NavLayout.TV_RAIL) {
            val route = backEntryRoute?.destination?.route
            com.ultratv.tv.nativeapp.ui.components.RailBackHandler(
                route = route, menu = railMenu, modalOpen = overlays.hasModal, simpleHome = simpleHome,
                railShown = route?.startsWith("player") != true && !com.ultratv.tv.nativeapp.ui.simple.SimpleHome.railHidden(simpleHome, route),
                onMenuToHome = {
                    com.ultratv.tv.nativeapp.ui.home.HomeFreshStart.mark()
                    nav.navigateTopLevel(Routes.HOME)
                },
            )
        }
        }
      }
    }
}

@androidx.tv.material3.ExperimentalTvMaterial3Api
@Composable
private fun NavGraph(nav: androidx.navigation.NavHostController, simpleHome: Boolean) {
    // Ship the current route to the worker on every back-stack change. Lets us
    // see in /logs which screen the user was on right before a silent crash.
    androidx.compose.runtime.LaunchedEffect(nav) {
        nav.currentBackStackEntryFlow.collect { entry ->
            RemoteLog.info("nav", "→ ${entry.destination.route ?: "(unknown)"}")
            com.ultratv.tv.nativeapp.perf.PerfTelemetry.onRoute(entry.destination.route)
        }
    }
    NavHost(
        navController = nav,
        startDestination = Routes.HOME,
        // Pas de fondu de 700 ms entre écrans : sur un CPU de Chromecast c'est
        // du travail de composition en double, et pendant la transition le focus
        // pouvait atterrir dans l'écran sortant.
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        screen(Routes.HOME) {
            // Mode simple : le drapeau « accueil neuf » posé par le menu n'est pas pour cet écran ; il ne doit pas rester posé pour un futur accueil classique.
            if (simpleHome) androidx.compose.runtime.remember { com.ultratv.tv.nativeapp.ui.home.HomeFreshStart.consume() }
            if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleHomeScreen(
                onNavigate = { route -> nav.navigate(route) },
                onPlay = { url, title -> nav.navigate(Routes.player(url, title)) },
                onGoSettings = { nav.navigate(Routes.SETTINGS) },
            ) else HomeScreen(
                onGoLive = { nav.navigate(Routes.LIVE) },
                onGoMovies = { nav.navigate(Routes.MOVIES) },
                onGoSeries = { nav.navigate(Routes.SERIES) },
                onGoSettings = { nav.navigate(Routes.SETTINGS) },
                onGoCloud = { StartupNav.cloudPairRequest.value = true; nav.navigate(Routes.SETTINGS) },
                onGoPhone = { StartupNav.phoneSendRequest.value = true; nav.navigate(Routes.SETTINGS) },
                onGoGuide = { nav.navigate(Routes.GUIDE) },
                onGoSport = { nav.navigate(Routes.SPORT) },
                onGoSearch = { nav.navigate(Routes.SEARCH) },
                onGoFavorites = { nav.navigate(Routes.FAVORITES) },
                onPlay = { url, title -> nav.navigate(Routes.player(url, title)) },
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
            )
        }
        screen(Routes.SIMPLE_CHANNELS) {
            com.ultratv.tv.nativeapp.ui.simple.SimpleChannelsScreen(onPlay = { url, title -> nav.navigate(Routes.player(url, title)) })
        }
        screen(Routes.LIVE) {
            LiveScreen(onPlay = { url, title -> nav.navigate(Routes.player(url, title)) })
        }
        screen(Routes.MOVIES) {
            androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.design.LocalPosterKind provides com.ultratv.tv.nativeapp.data.tmdb.TmdbKind.MOVIE) {
                if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleCatalogScreen(com.ultratv.tv.nativeapp.ui.catalog.CatalogKind.MOVIES, onOpen = { id -> nav.navigate(Routes.movieDetail(id)) }, onBack = { nav.popBackStack() })
                else com.ultratv.tv.nativeapp.ui.catalog.CatalogGridScreen(com.ultratv.tv.nativeapp.ui.catalog.CatalogKind.MOVIES, onOpen = { id -> nav.navigate(Routes.movieDetail(id)) })
            }
        }
        screen(
            Routes.MOVIE_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: -1L
            if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleMovieDetailScreen(id, onPlay = { url, title -> nav.navigate(Routes.player(url, title)) }, onBack = { nav.popBackStack() })
            else MovieDetailScreen(
                movieId = id,
                onPlay = { url, title -> nav.navigate(Routes.player(url, title)) },
                onBack = { nav.popBackStack() },
                onOpenPerson = { name -> nav.navigate(Routes.person(name)) },
                onOpenMovie = { mid -> nav.navigate(Routes.movieDetail(mid)) },
            )
        }
        screen(
            Routes.PERSON,
            arguments = listOf(navArgument("name") { type = NavType.StringType; defaultValue = "" }),
        ) { entry ->
            com.ultratv.tv.nativeapp.ui.person.PersonScreen(
                name = entry.arguments?.getString("name").orEmpty(),
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
            )
        }
        screen(Routes.SERIES) {
            androidx.compose.runtime.CompositionLocalProvider(com.ultratv.tv.nativeapp.ui.design.LocalPosterKind provides com.ultratv.tv.nativeapp.data.tmdb.TmdbKind.TV) {
                if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleCatalogScreen(com.ultratv.tv.nativeapp.ui.catalog.CatalogKind.SERIES, onOpen = { id -> nav.navigate(Routes.seriesDetail(id)) }, onBack = { nav.popBackStack() })
                else com.ultratv.tv.nativeapp.ui.catalog.CatalogGridScreen(com.ultratv.tv.nativeapp.ui.catalog.CatalogKind.SERIES, onOpen = { id -> nav.navigate(Routes.seriesDetail(id)) })
            }
        }
        screen(
            Routes.SERIES_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: -1L
            if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleSeriesDetailScreen(id, onPlayEpisode = { url, title -> nav.navigate(Routes.player(url, title)) }, onBack = { nav.popBackStack() })
            else SeriesDetailScreen(
                seriesId = id,
                onPlayEpisode = { url, title -> nav.navigate(Routes.player(url, title)) },
                onBack = { nav.popBackStack() },
                onOpenPerson = { name -> nav.navigate(Routes.person(name)) },
            )
        }
        screen(Routes.SEARCH) {
            if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleSearchScreen(
                onOpenChannel = { url, title -> nav.navigate(Routes.player(url, title)) },
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
                onBack = { nav.popBackStack() },
            ) else SearchScreen(
                onOpenChannel = { url, title -> nav.navigate(Routes.player(url, title)) },
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
                onOpenPerson = { name -> nav.navigate(Routes.person(name)) },
            )
        }
        // Rubrique Sport (facultative) : l'entrée de menu n'existe que si le réglage est activé.
        screen(Routes.SPORT) {
            com.ultratv.tv.nativeapp.ui.sport.SportScreen(
                onPlay = { url, title -> nav.navigate(Routes.player(url, title)) },
                onGoSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        // Rubrique Replay : chaînes à archive de la source active, jours, programmes passés (lecture par le rattrapage).
        screen(Routes.REPLAY) {
            com.ultratv.tv.nativeapp.ui.replay.ReplayScreen(
                onPlay = { url, title -> nav.navigate(Routes.player(url, title)) },
                onGoLive = { nav.navigateTopLevel(Routes.LIVE) },
                onGoSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        screen(Routes.GUIDE) {
            GuideGridScreen(
                onPlayChannel = { ch -> nav.navigate(Routes.player(ch.streamUrl, ch.name)) },
                onPlayUrl = { url, title -> nav.navigate(Routes.player(url, title)) },
            )
        }
        screen("categories") { CategoriesScreen(onBack = { nav.popBackStack() }) }
        screen("account") { com.ultratv.tv.nativeapp.ui.account.AccountScreen() }
        screen("diagnostic") { com.ultratv.tv.nativeapp.ui.settings.DiagnosticScreen() }
        screen("locked-channels") { com.ultratv.tv.nativeapp.ui.parental.LockedChannelsScreen(onBack = { nav.popBackStack() }) }
        screen("recordings") {
            com.ultratv.tv.nativeapp.ui.recordings.RecordingsScreen(
                onPlayLocal = { url, title -> nav.navigate(Routes.player(url, title)) },
            )
        }
        // Téléchargements hors ligne : lit uniquement la base, fonctionne sans réseau.
        screen(Routes.DOWNLOADS) {
            com.ultratv.tv.nativeapp.ui.downloads.DownloadsScreen(onPlay = { url, title -> nav.navigate(Routes.player(url, title)) })
        }
        // « Mes bibliothèques » : lit la base et sonde brièvement chaque serveur, sans bloquer l'écran.
        screen(Routes.LIBRARIES) {
            com.ultratv.tv.nativeapp.ui.library.LibraryHubScreen(
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
                // « Tout voir » : Films / Séries sur ce serveur (grille paginée, catégories, genre, tri).
                onSeeAll = { pid, series, lib ->
                    com.ultratv.tv.nativeapp.ui.catalog.CatalogSourceChoice.id.value = pid
                    com.ultratv.tv.nativeapp.ui.catalog.CatalogSourceChoice.pendingCategory.value = lib
                    nav.navigate(if (series) Routes.SERIES else Routes.MOVIES)
                },
            )
        }
        screen(Routes.FAVORITES) {
            if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleFavoritesScreen(
                onPlayChannel = { url, title -> nav.navigate(Routes.player(url, title)) },
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
                onBack = { nav.popBackStack() },
            ) else FavoritesScreen(
                onPlayChannel = { url, title -> nav.navigate(Routes.player(url, title)) },
                onBrowseLive = { nav.navigate(Routes.LIVE) },
                onOpenMovie = { id -> nav.navigate(Routes.movieDetail(id)) },
                onOpenSeries = { id -> nav.navigate(Routes.seriesDetail(id)) },
            )
        }
        screen(Routes.SETTINGS) {
            // Mode simple : ses propres réglages (revenir au mode complet, ou ouvrir tous les réglages).
            if (simpleHome) com.ultratv.tv.nativeapp.ui.simple.SimpleSettingsScreen(
                onAllSettings = { nav.navigate(Routes.SETTINGS_ALL) },
                onLeftSimple = { nav.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
                onBack = { nav.popBackStack() },
            ) else SettingsScreen(onNavigate = { route -> nav.navigate(route) })
        }
        screen(Routes.SETTINGS_ALL) { SettingsScreen(onNavigate = { route -> nav.navigate(route) }) }
        composable(
            route = Routes.PLAYER,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType; defaultValue = "" },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val rawUrl = entry.arguments?.getString("url").orEmpty()
            val rawTitle = entry.arguments?.getString("title").orEmpty()
            // Tolérant : la navigation a déjà décodé une fois, un « % » littéral du titre ne doit pas planter.
            val url = com.ultratv.tv.nativeapp.nav.SafeDecode.url(rawUrl)
            val title = com.ultratv.tv.nativeapp.nav.SafeDecode.url(rawTitle)
            PlayerScreen(
                url = url, title = title, onBack = { nav.popBackStack() }, onHome = { nav.popBackStack(Routes.HOME, false) },
                // Raccourcis de l'OSD du Direct (Ma liste, Films, Séries, Enregistrements, Réglages) : le lecteur se ferme, puis la route s'ouvre.
                onNavigate = { route -> nav.popBackStack(); nav.navigate(route) { launchSingleTop = true } },
            )
        }
    }
}


/** `composable` + focus D-pad initial et restauration (voir [ScreenFocusHost]). */
private fun NavGraphBuilder.screen(
    route: String,
    arguments: List<androidx.navigation.NamedNavArgument> = emptyList(),
    content: @Composable (androidx.navigation.NavBackStackEntry) -> Unit,
) {
    composable(route, arguments = arguments) { entry ->
        ScreenFocusHost { content(entry) }
    }
}

/** Attente sobre (logo + « Chargement… ») pendant que la base répond, au lieu d'un écran noir. */
@Composable
internal fun StartupLoading() {
    Box(Modifier.fillMaxSize().background(com.ultratv.tv.nativeapp.ui.design.Ux.Bg), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(28.design)) {
            com.ultratv.tv.nativeapp.ui.design.LogoMark(96)
            androidx.compose.material3.CircularProgressIndicator(color = com.ultratv.tv.nativeapp.ui.design.Ux.Accent, strokeWidth = 5.design, modifier = Modifier.size(56.design))
            androidx.tv.material3.Text(com.ultratv.tv.nativeapp.i18n.LocalDs.current.loadingLabel, color = com.ultratv.tv.nativeapp.ui.design.Ux.Text2, fontSize = 24.spx)
        }
    }
}

/**
 * Mode simple : vrai zoom de tout l'écran simple (petite / moyenne / grande). L'écran est mis en page comme sur un écran
 * plus grand (taille / échelle) puis réduit depuis le coin haut-gauche : tuiles, textes et marges rétrécissent ensemble
 * (changer seulement la densité ne réduisait presque rien, les tuiles s'étirant pour remplir l'écran). Mode complet inchangé.
 */
@Composable
private fun ScaledForSimple(simple: Boolean, scale: Float, content: @Composable () -> Unit) {
    if (!simple || scale >= 1f) { content(); return }
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = maxWidth / scale; val h = maxHeight / scale
        Box(
            Modifier.wrapContentSize(androidx.compose.ui.AbsoluteAlignment.TopLeft, unbounded = true).requiredSize(w, h)
                .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f) },
        ) { content() }
    }
}

package com.ultratv.tv.nativeapp.data.net.vpn

import android.content.Context
import android.content.Intent
import com.ultratv.tv.nativeapp.RemoteLog
import com.ultratv.tv.nativeapp.data.security.SecretBox
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Réglage du VPN, dans ses propres préférences : activé ou non, nom affiché et configuration WireGuard chiffrée
 * ([SecretBox], clé dans l'Android Keystore : illisible dans une sauvegarde ou sur un autre appareil).
 */
@Singleton
class VpnStore @Inject constructor(@ApplicationContext context: Context) {
    private val sp by lazy { context.getSharedPreferences("ultratv_vpn", Context.MODE_PRIVATE) }

    var enabled: Boolean
        get() = sp.getBoolean(KEY_ENABLED, false)
        set(v) { sp.edit().putBoolean(KEY_ENABLED, v).apply() }

    val name: String get() = sp.getString(KEY_NAME, "").orEmpty()

    /** Configuration en clair (vide si aucune, ou si la clé du Keystore a été perdue). */
    fun config(): String = sp.getString(KEY_CONFIG, null)?.let { SecretBox.shared.decrypt(it) }.orEmpty()

    fun save(config: String, name: String) {
        sp.edit().putString(KEY_CONFIG, SecretBox.shared.encrypt(config)).putString(KEY_NAME, name.trim().take(64)).apply()
    }

    fun clear() {
        sp.edit().remove(KEY_CONFIG).remove(KEY_NAME).putBoolean(KEY_ENABLED, false).apply()
    }

    private companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_NAME = "name"
        const val KEY_CONFIG = "config"
    }
}

/**
 * VPN WireGuard de l'appli (moteur userspace [GoBackend], sans root) : le tunnel ne concerne qu'Ultra TV
 * ([VpnConfigs.forApp]). Tout le travail du moteur se fait hors du fil principal ; les appels sont sérialisés.
 * L'autorisation système (VpnService.prepare) est demandée par l'écran Réglages, jamais ici.
 */
@Singleton
class VpnManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: VpnStore,
) {
    private val _state = MutableStateFlow<VpnState>(VpnState.Off)
    val state: StateFlow<VpnState> = _state.asStateFlow()

    private val _summary = MutableStateFlow<VpnConfigs.Summary?>(null)
    /** Résumé de la configuration enregistrée (null : aucune). */
    val summary: StateFlow<VpnConfigs.Summary?> = _summary.asStateFlow()

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name.asStateFlow()

    private val _offer = MutableStateFlow(false)
    /** Configuration reçue (téléphone) alors que le VPN est coupé : Réglages › Réseau › VPN propose de l'activer. */
    val activationOffer: StateFlow<Boolean> = _offer.asStateFlow()

    fun offerActivation() { if (!_enabled.value) _offer.value = true }
    fun dismissOffer() { _offer.value = false }

    private val mutex = Mutex()
    private var backend: GoBackend? = null
    @Volatile private var loaded = false

    private val tunnel = object : Tunnel {
        override fun getName() = TUNNEL_NAME
        override fun onStateChange(newState: Tunnel.State) {
            // Tunnel coupé par le système (autre VPN lancé, autorisation retirée) alors qu'il devait rester actif.
            if (newState == Tunnel.State.DOWN && _state.value is VpnState.Connected) {
                _state.value = VpnState.Error(VpnError.NOT_AUTHORIZED)
                RemoteLog.warn(LOG_TAG, "tunnel coupé par le système")
            }
        }
    }

    /** Charge le réglage enregistré (préférences, déchiffrement) : à appeler hors du fil principal. */
    suspend fun load() = withContext(Dispatchers.IO) {
        if (loaded) return@withContext
        _enabled.value = store.enabled
        _name.value = store.name
        _summary.value = (VpnConfigs.parse(store.config()) as? VpnConfigs.Parsed.Ok)?.summary
        loaded = true
    }

    /** Intent de l'autorisation système à afficher avant le premier démarrage, null si déjà accordée. Peut lever une exception. */
    fun consentIntent(): Intent? = android.net.VpnService.prepare(context)

    /** Enregistre une configuration (importée d'un fichier, collée ou envoyée depuis le téléphone). Renvoie le résultat de la lecture. */
    suspend fun importConfig(text: String, name: String): VpnConfigs.Parsed = withContext(Dispatchers.IO) {
        val parsed = VpnConfigs.parse(text)
        if (parsed is VpnConfigs.Parsed.Ok) mutex.withLock {
            store.save(VpnConfigs.normalize(text), name)
            _name.value = store.name
            _summary.value = parsed.summary
            loaded = true
            // Tunnel actif : la nouvelle configuration remplace l'ancienne tout de suite.
            if (_enabled.value) startLocked()
        }
        parsed
    }

    /** Supprime la configuration et coupe le tunnel. */
    suspend fun deleteConfig() = withContext(Dispatchers.IO) {
        mutex.withLock {
            stopLocked()
            store.clear()
            _enabled.value = false
            _name.value = ""
            _summary.value = null
            _state.value = VpnState.Off
        }
    }

    /** Active le VPN (autorisation système déjà accordée) et le démarre. */
    suspend fun enable() = withContext(Dispatchers.IO) {
        load()
        mutex.withLock {
            store.enabled = true
            _enabled.value = true
            startLocked()
        }
    }

    /** Désactive le VPN : le trafic de l'appli repasse par le réseau normal. */
    suspend fun disable() = withContext(Dispatchers.IO) {
        mutex.withLock {
            store.enabled = false
            _enabled.value = false
            stopLocked()
            _state.value = VpnState.Off
        }
    }

    /** Refus ou absence de l'autorisation système : l'erreur est affichée, le réglage reste coupé. */
    fun consentFailed(error: VpnError) {
        _state.value = VpnState.Error(error)
        RemoteLog.warn(LOG_TAG, "autorisation : ${error.name}")
    }

    /**
     * Démarrage de l'appli : rallume le VPN s'il était activé. Sans autorisation (retirée depuis, ou jamais accordée),
     * aucune fenêtre n'est ouverte ici : l'erreur est affichée dans Réglages.
     */
    suspend fun connectAtStartup() = withContext(Dispatchers.IO) {
        load()
        if (!_enabled.value) return@withContext
        val needsConsent = runCatching { consentIntent() != null }.getOrDefault(true)
        mutex.withLock {
            if (needsConsent) {
                _state.value = VpnState.Error(VpnError.NOT_AUTHORIZED)
                RemoteLog.warn(LOG_TAG, "démarrage : autorisation absente")
            } else {
                startLocked()
            }
        }
    }

    private fun startLocked() {
        val parsed = VpnConfigs.parse(store.config())
        if (parsed !is VpnConfigs.Parsed.Ok) {
            _state.value = VpnState.Error(if (store.config().isBlank()) VpnError.NO_CONFIG else VpnError.INVALID_CONFIG)
            return
        }
        _state.value = VpnState.Connecting
        val r = runCatching {
            val b = backend ?: GoBackend(context).also { backend = it }
            b.setState(tunnel, Tunnel.State.UP, VpnConfigs.forApp(parsed.config, context.packageName))
        }
        r.onSuccess {
            _state.value = if (it == Tunnel.State.UP) VpnState.Connected(parsed.summary.endpoint) else VpnState.Error(VpnError.START_FAILED)
            RemoteLog.info(LOG_TAG, if (it == Tunnel.State.UP) "connecté" else "non démarré")
        }.onFailure { t ->
            val e = VpnConfigs.classify(t)
            _state.value = VpnState.Error(e)
            // Classe d'erreur seulement : jamais la configuration, le serveur ni le message du moteur.
            RemoteLog.warn(LOG_TAG, "erreur : ${e.name}")
        }
    }

    private fun stopLocked() {
        val b = backend ?: return
        runCatching { b.setState(tunnel, Tunnel.State.DOWN, null) }
    }

    private companion object {
        const val TUNNEL_NAME = "ultratv"
        const val LOG_TAG = "vpn"
    }
}

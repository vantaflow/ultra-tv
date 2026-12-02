package com.ultratv.tv.nativeapp.ui.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.net.vpn.VpnConfigs
import com.ultratv.tv.nativeapp.data.net.vpn.VpnError
import com.ultratv.tv.nativeapp.data.net.vpn.VpnManager
import com.ultratv.tv.nativeapp.data.net.vpn.VpnState
import com.ultratv.tv.nativeapp.i18n.LocalDs
import com.ultratv.tv.nativeapp.i18n.LocalStrings
import com.ultratv.tv.nativeapp.i18n.phoneReceived
import com.ultratv.tv.nativeapp.i18n.stalkerFailed
import com.ultratv.tv.nativeapp.ui.common.Toaster
import com.ultratv.tv.nativeapp.ui.common.design
import com.ultratv.tv.nativeapp.ui.design.ChoiceDialog
import com.ultratv.tv.nativeapp.ui.design.GroupLabel
import com.ultratv.tv.nativeapp.ui.design.Icons
import com.ultratv.tv.nativeapp.ui.design.Manrope
import com.ultratv.tv.nativeapp.ui.design.PrefRow
import com.ultratv.tv.nativeapp.ui.design.SettingsCard
import com.ultratv.tv.nativeapp.ui.design.SwitchPrefRow
import com.ultratv.tv.nativeapp.ui.design.Text
import com.ultratv.tv.nativeapp.ui.design.Ux
import com.ultratv.tv.nativeapp.ui.design.spx
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** Réglage du VPN : état, activation, import et suppression de la configuration (toute la logique est dans [VpnManager]). */
@HiltViewModel
class VpnSettingsViewModel @Inject constructor(private val vpn: VpnManager) : ViewModel() {
    val state: StateFlow<VpnState> = vpn.state
    val enabled: StateFlow<Boolean> = vpn.enabled
    val summary: StateFlow<VpnConfigs.Summary?> = vpn.summary
    val name: StateFlow<String> = vpn.name
    val offer: StateFlow<Boolean> = vpn.activationOffer

    init { viewModelScope.launch { vpn.load() } }

    /** Autorisation système à demander avant d'activer (null : déjà accordée) ; l'erreur [VpnError.NOT_SUPPORTED] si la box ne la propose pas. */
    fun consentIntent(): Result<Intent?> = runCatching { vpn.consentIntent() }

    fun enable() { viewModelScope.launch { vpn.enable() } }
    fun disable() { viewModelScope.launch { vpn.disable() } }
    fun consentFailed(e: VpnError) = vpn.consentFailed(e)
    fun dismissOffer() = vpn.dismissOffer()
    fun delete() { viewModelScope.launch { vpn.deleteConfig() } }

    /** Import d'un texte (collé ou lu dans un fichier) ; [onDone] reçoit vrai si la configuration est lisible et enregistrée. */
    fun importText(text: String, name: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = vpn.importConfig(text, name) is VpnConfigs.Parsed.Ok
            if (ok && !vpn.enabled.value) vpn.offerActivation()
            onDone(ok)
        }
    }

    /** Lit un fichier .conf choisi dans le sélecteur de documents (plafonné : une configuration fait quelques centaines d'octets). */
    fun importFile(context: android.content.Context, uri: Uri, onDone: (Boolean?) -> Unit) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { s ->
                        val buf = ByteArray(VpnConfigs.MAX_LENGTH + 1)
                        var n = 0
                        while (n < buf.size) { val r = s.read(buf, n, buf.size - n); if (r < 0) break; n += r }
                        String(buf, 0, n, Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (text == null) { onDone(null); return@launch }
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast(".conf").orEmpty()
            importText(text, fileName) { onDone(it) }
        }
    }
}

/** Libellé de l'état (ligne « Utiliser le VPN »). */
internal fun vpnStateLabel(L: VpnStrings, s: VpnState, enabled: Boolean): String = when (s) {
    is VpnState.Connected -> L.connected(s.endpoint)
    VpnState.Connecting -> L.connecting
    is VpnState.Error -> L.error(s.error)
    VpnState.Off -> if (enabled) L.connecting else L.off
}

/**
 * Rubrique « VPN » des Réglages › Lecture, sous le DNS : configuration WireGuard fournie par l'utilisateur, tunnel limité à
 * l'appli. Réglage technique masqué au niveau Simple tant qu'aucune configuration n'est enregistrée.
 */
@Composable
internal fun VpnSection(vm: VpnSettingsViewModel = hiltViewModel()) {
    val D = LocalDs.current
    val L = remember(D.lang) { VpnStrings(D.lang) }
    val context = LocalContext.current
    val state by vm.state.collectAsState()
    val enabled by vm.enabled.collectAsState()
    val summary by vm.summary.collectAsState()
    val name by vm.name.collectAsState()
    val offer by vm.offer.collectAsState()
    var choice by remember { mutableStateOf("") }
    // Toujours visible, même au niveau Simple : c'est une fonction que l'utilisateur vient chercher (import de sa configuration), pas un réglage technique.
    val settingsVm: SettingsViewModel = hiltViewModel()
    val webSendUi by settingsVm.webSendUi.collectAsState()
    val phoneReceived = D.phoneReceived
    val stalkerFailed = D.stalkerFailed

    // Heure d'ouverture de la fenêtre système : une réponse « refusé » quasi immédiate, sans action possible de
    // l'utilisateur, veut dire que la box ne sait pas l'afficher (vu sur une box Android 14 TV : vpndialogs se
    // referme aussitôt, même autorisation accordée). On l'annonce alors comme non pris en charge, pas comme un refus.
    var consentAt by remember { mutableStateOf(0L) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val quick = android.os.SystemClock.elapsedRealtime() - consentAt < VpnConsent.INSTANT_CLOSE_MS
        if (r.resultCode == Activity.RESULT_OK) vm.enable() else vm.consentFailed(VpnConsent.errorFor(quick, otherVpnActive(context)))
    }
    val turnOn: () -> Unit = {
        vm.consentIntent().fold(
            onSuccess = { intent ->
                when {
                    intent == null -> vm.enable()
                    // Certaines box Android TV n'ont pas la fenêtre système d'autorisation VPN.
                    intent.resolveActivity(context.packageManager) == null -> vm.consentFailed(VpnError.NOT_SUPPORTED)
                    else -> runCatching { consentAt = android.os.SystemClock.elapsedRealtime(); consent.launch(intent) }.onFailure { vm.consentFailed(VpnError.NOT_SUPPORTED) }
                }
            },
            onFailure = { vm.consentFailed(VpnError.NOT_SUPPORTED) },
        )
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importFile(context, uri) { ok ->
            when (ok) {
                null -> Toaster.err(L.fileUnreadable)
                true -> Toaster.ok(L.received)
                false -> Toaster.err(L.invalidConfig)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.design)) {
        GroupLabel(L.group)
        SettingsCard {
            val s = summary
            if (s != null) SwitchPrefRow(L.toggle, enabled, hint = vpnStateLabel(L, state, enabled)) { on -> if (on) turnOn() else vm.disable() }
            // Une seule ligne : OK ouvre les choix (téléphone, fichier, collage, et Supprimer s'il y a une configuration).
            val value = if (s == null) L.none else listOf(name, s.endpoint, if (s.peers > 1) L.peers(s.peers) else "").filter { it.isNotBlank() }.joinToString(" · ")
            PrefRow(L.config, value, hint = if (s == null) (state as? VpnState.Error)?.let { L.error(it.error) } else null) { choice = "config" }
        }
        Text(L.scopeNote, color = Ux.Text3, fontFamily = Manrope, fontSize = 20.spx, modifier = Modifier.padding(horizontal = 8.design))
    }

    PhoneSendDialog(webSendUi, onCancel = { settingsVm.cancelWebSend() }, onRetry = { settingsVm.startWebSend(phoneReceived, stalkerFailed) })

    when (choice) {
        "config" -> ChoiceDialog(
            L.config,
            listOf("phone" to L.importPhone, "file" to L.importFile, "paste" to L.paste) + (if (summary != null) listOf("delete" to L.delete) else emptyList()),
            null,
            { c ->
                choice = ""
                when (c) {
                    "phone" -> settingsVm.startWebSend(phoneReceived, stalkerFailed)
                    // Android TV sans sélecteur de fichiers : la demande aboutit à une page vide du système
                    // (frameworkpackagestubs), qui affiche « non pris en charge » et rend la main sans rien choisir.
                    "file" -> if (!hasDocumentPicker(context)) Toaster.err(L.noFileApp)
                        else runCatching { pickFile.launch(arrayOf("*/*")) }.onFailure { Toaster.err(L.noFileApp) }
                    "paste" -> choice = "paste"
                    "delete" -> choice = "delete"
                }
            },
            { choice = "" },
        )
        "paste" -> VpnPasteDialog(L, onSave = { text, n ->
            vm.importText(text, n) { ok -> if (ok) { choice = ""; Toaster.ok(L.received) } else Toaster.err(L.invalidConfig) }
        }, onDismiss = { choice = "" })
        "delete" -> ChoiceDialog(
            L.deleteConfirm,
            listOf(true to L.deleteYes, false to LocalStrings.current.cancel),
            null,
            { yes -> choice = ""; if (yes) vm.delete() },
            { choice = "" },
        )
    }
    // Configuration reçue (téléphone, fichier, collage) alors que le VPN est coupé : proposer de l'activer.
    if (offer && choice.isEmpty()) ChoiceDialog(
        L.offerTitle,
        listOf(true to L.offerYes, false to L.offerNo),
        null,
        { yes -> vm.dismissOffer(); if (yes) turnOn() },
        { vm.dismissOffer() },
    )
}

@Composable
private fun VpnPasteDialog(L: VpnStrings, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    val parsed = remember(text) { VpnConfigs.parse(text) }
    AddProviderDialog(
        title = L.paste, subtitle = L.pasteSub, icon = Icons.Link,
        onDismiss = onDismiss, onSubmit = { onSave(text, label) }, canSubmit = parsed is VpnConfigs.Parsed.Ok,
        submitLabel = LocalStrings.current.save,
    ) {
        FormField(L.name, label, { label = it.take(64) }, testTag = "field-vpn-name")
        FormField(L.config, text, { text = it.take(VpnConfigs.MAX_LENGTH) }, placeholder = "[Interface] PrivateKey = … [Peer] …", autoFocus = true,
            last = true, required = true, error = if (text.isBlank() || parsed is VpnConfigs.Parsed.Ok) null else L.invalidConfig, testTag = "field-vpn-config")
    }
}

/** Vrai si une vraie appli peut choisir un document (pas la page vide d'Android TV). */
internal fun hasDocumentPicker(context: android.content.Context): Boolean {
    val intent = android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT)
        .addCategory(android.content.Intent.CATEGORY_OPENABLE).setType("*/*")
    val pkg = runCatching { intent.resolveActivity(context.packageManager)?.packageName }.getOrNull() ?: return false
    return pkg !in DOCUMENT_PICKER_STUBS
}

/** Paquets d'Android TV qui répondent à ACTION_OPEN_DOCUMENT sans rien proposer. */
internal val DOCUMENT_PICKER_STUBS = setOf("com.android.tv.frameworkpackagestubs")

/** Lecture de la réponse de la fenêtre système d'autorisation VPN. */
internal object VpnConsent {
    /** En dessous, la fenêtre s'est refermée seule : personne n'a pu répondre. */
    const val INSTANT_CLOSE_MS = 1_000L

    /**
     * Fenêtre refermée seule : Android refuse un nouveau VPN quand une autre appli est réglée en « VPN permanent »
     * (vu sur la box de test : Tailscale) ; sinon la box ne sait pas afficher la fenêtre.
     */
    fun errorFor(closedInstantly: Boolean, otherVpn: Boolean = false): VpnError = when {
        !closedInstantly -> VpnError.DENIED
        otherVpn -> VpnError.OTHER_VPN
        else -> VpnError.NOT_SUPPORTED
    }

    /** Autre VPN : un VPN actif, ou un « VPN permanent » désigné qui n'est pas Ultra TV. */
    fun otherVpn(vpnActive: Boolean, alwaysOnPackage: String?, ownPackage: String): Boolean =
        vpnActive || (!alwaysOnPackage.isNullOrBlank() && alwaysOnPackage != ownPackage)
}

/**
 * Vrai si une autre appli occupe le VPN : un VPN porte déjà le réseau de l'appli (le nôtre n'est pas encore lancé), ou
 * une autre appli est désignée « VPN permanent ». Ce réglage reste posé même quand l'autre VPN est déconnecté, et
 * Android refuse alors tout nouveau VPN (vu sur la box de test avec Tailscale déconnecté).
 */
internal fun otherVpnActive(context: android.content.Context): Boolean {
    val active = runCatching {
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) == true
    }.getOrDefault(false)
    // Clé non publique : lecture permise ou non selon la version d'Android (refus → on ne conclut rien).
    val alwaysOn = runCatching { android.provider.Settings.Secure.getString(context.contentResolver, ALWAYS_ON_VPN_APP) }.getOrNull()
    return VpnConsent.otherVpn(active, alwaysOn, context.packageName)
}

private const val ALWAYS_ON_VPN_APP = "always_on_vpn_app"

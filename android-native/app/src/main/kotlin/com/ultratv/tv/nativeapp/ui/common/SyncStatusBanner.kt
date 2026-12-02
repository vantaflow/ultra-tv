package com.ultratv.tv.nativeapp.ui.common

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.ultratv.tv.nativeapp.ui.design.Ux

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import com.ultratv.tv.nativeapp.data.repo.SyncStatusBus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.ultratv.tv.nativeapp.ui.design.spx
import com.ultratv.tv.nativeapp.ui.design.Text

@HiltViewModel
class SyncStatusViewModel @Inject constructor(
    private val bus: SyncStatusBus,
    private val sync: com.ultratv.tv.nativeapp.data.sync.SyncCoordinator,
    private val providers: com.ultratv.tv.nativeapp.data.repo.ProviderRepository,
) : ViewModel() {
    suspend fun canConvert(providerId: Long): Boolean = providers.canConvertToXtream(providerId)
    /** « Passer en Xtream Codes » : convertit la source M3U (adresse get.php) puis relance la synchro par l'API. */
    fun convertToXtream(providerId: Long) {
        viewModelScope.launch {
            if (providers.convertToXtream(providerId)) { bus.clearFailure(providerId); sync.request(providerId, force = true) }
        }
    }
    val status = bus.status
    /** La bannière ne regarde que « synchro en cours ou non » : pas de recomposition à chaque message de progression. */
    val syncing: kotlinx.coroutines.flow.StateFlow<Boolean> = bus.status.map { it != null }.distinctUntilChanged()
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), false)
    /** Pastille du rail : au plus 2 mises à jour par seconde. */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val pill: kotlinx.coroutines.flow.StateFlow<SyncStatusBus.Status?> = bus.status.let { f -> kotlinx.coroutines.flow.flow { f.sample(500).collect { emit(it) } } }
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), null)
    /** Échec de synchro à afficher : rien si l'utilisateur l'a masqué (« Masquer ») pour cette source et cette erreur. */
    val failure: kotlinx.coroutines.flow.StateFlow<SyncStatusBus.Failure?> =
        kotlinx.coroutines.flow.combine(bus.failure, providers.mutedFailures) { f, m ->
            f?.takeUnless { com.ultratv.tv.nativeapp.data.repo.SourceLocalRules.isMuted(m, it.providerId, it.kind.name) }
        }.stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.Eagerly, null)
    /** « Masquer » : l'alerte ne revient plus pour cette erreur, jusqu'à une synchro réussie de la source. */
    fun muteFailure(f: SyncStatusBus.Failure) = providers.muteFailure(f.providerId, f.kind)
    val partial = bus.partial
    fun dismissFailure() = bus.clearFailure()
    fun dismissPartial() = bus.clearPartial()
    fun retry(providerId: Long) {
        bus.clearFailure(providerId)
        bus.clearPartial(providerId)
        sync.request(providerId, force = true)
    }
}

/**
 * Slim banner pinned at the top of the app while a sync runs. Shows the
 * provider name, current step, and a linear progress bar. Hidden when idle.
 */
@OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)
@Composable
fun SyncStatusBanner(onFixSource: () -> Unit = {}, vm: SyncStatusViewModel = hiltViewModel()) {
    OfflineBar()
    val syncing by vm.syncing.collectAsState()
    val failure by vm.failure.collectAsState()
    // L'application reste utilisable (base locale, favoris, réglages) : l'échec n'est
    // qu'une bannière avec « Corriger la source » / « Réessayer », jamais un blocage.
    val f = failure
    if (f != null && !syncing) {
        val S = com.ultratv.tv.nativeapp.i18n.LocalStrings.current.sync
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ux.SurfaceDeep)
                .padding(horizontal = 24.design, vertical = 10.design),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.ultratv.tv.nativeapp.ui.design.DIcon(com.ultratv.tv.nativeapp.ui.design.StateIcons.Warning, 28.design, Ux.Accent)
            Text(
                "${f.provider} · ${S.messageFor(f.kind)}",
                color = Ux.Text, fontSize = 22.spx, fontFamily = com.ultratv.tv.nativeapp.ui.design.Manrope,
                modifier = Modifier.weight(1f), maxLines = 3,
            )
            val canConvert by androidx.compose.runtime.produceState(false, f.providerId, f.kind) { value = f.kind == com.ultratv.tv.nativeapp.data.net.SyncErrorKind.PROVIDER_BLOCKED && vm.canConvert(f.providerId) }
            if (canConvert) com.ultratv.tv.nativeapp.ui.design.PillButton(com.ultratv.tv.nativeapp.i18n.LocalDs.current.switchToXtream, onClick = { vm.convertToXtream(f.providerId) }, heightPx = 52, hPadPx = 26, fontPx = 20, bg = Ux.Cta)
            com.ultratv.tv.nativeapp.ui.design.PillButton(S.retry, onClick = { vm.retry(f.providerId) }, heightPx = 52, hPadPx = 26, fontPx = 20)
            com.ultratv.tv.nativeapp.ui.design.PillButton(com.ultratv.tv.nativeapp.i18n.LocalDs.current.openSourceSettings, onClick = { vm.dismissFailure(); onFixSource() }, heightPx = 52, hPadPx = 26, fontPx = 20, bg = Ux.Cta)
            com.ultratv.tv.nativeapp.ui.design.PillButton(com.ultratv.tv.nativeapp.i18n.LocalDs.current.hideAlert, onClick = { vm.muteFailure(f) }, heightPx = 52, hPadPx = 26, fontPx = 20)
        }
        return
    }
    // Synchro réussie avec des catégories sautées : information discrète, jamais un échec global.
    val partial by vm.partial.collectAsState()
    val pa = partial
    if (pa != null && !syncing) {
        val D = com.ultratv.tv.nativeapp.i18n.LocalDs.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ux.SurfaceDeep)
                .padding(horizontal = 24.design, vertical = 10.design),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            com.ultratv.tv.nativeapp.ui.design.DIcon(com.ultratv.tv.nativeapp.ui.design.StateIcons.Warning, 28.design, Ux.Text2)
            Text(
                "${pa.provider} · ${D.syncSkippedCategories(pa.skipped)}",
                color = Ux.Text, fontSize = 22.spx, fontFamily = com.ultratv.tv.nativeapp.ui.design.Manrope,
                modifier = Modifier.weight(1f), maxLines = 2,
            )
            com.ultratv.tv.nativeapp.ui.design.PillButton(D.retry, onClick = { vm.retry(pa.providerId) }, heightPx = 52, hPadPx = 26, fontPx = 20)
            com.ultratv.tv.nativeapp.ui.design.PillButton(D.dismiss, onClick = { vm.dismissPartial() }, heightPx = 52, hPadPx = 26, fontPx = 20, bg = Ux.Cta)
        }
    }
}


/** État « hors ligne » (maquette Etats) : barre fine tant qu'aucun réseau n'est disponible ; le contenu enregistré reste utilisable. */
@Composable
fun OfflineBar() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var online by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(Unit) {
        val cm = ctx.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        val cb = object : android.net.ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: android.net.Network) { online = !DebugConnectivity.forceOffline }
            override fun onLost(network: android.net.Network) { online = false }
        }
        online = runCatching { cm?.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true }.getOrDefault(true)
        if (DebugConnectivity.forceOffline) online = false
        runCatching { cm?.registerDefaultNetworkCallback(cb) }
        onDispose { runCatching { cm?.unregisterNetworkCallback(cb) } }
    }
    if (online) return
    val D = com.ultratv.tv.nativeapp.i18n.LocalDs.current
    Row(
        Modifier.fillMaxWidth().background(Ux.SurfaceDeep).padding(horizontal = 24.design, vertical = 10.design),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.design),
    ) {
        com.ultratv.tv.nativeapp.ui.design.DIcon(com.ultratv.tv.nativeapp.ui.design.StateIcons.Offline, 28.design, Ux.Text2)
        Text(D.offlineBanner, color = Ux.Text, fontSize = 22.spx, fontFamily = com.ultratv.tv.nativeapp.ui.design.Manrope, maxLines = 1)
    }
}

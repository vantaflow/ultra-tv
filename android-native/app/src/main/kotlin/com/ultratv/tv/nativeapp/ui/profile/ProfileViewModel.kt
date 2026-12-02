package com.ultratv.tv.nativeapp.ui.profile

import com.ultratv.tv.nativeapp.ui.startup.catchWithFallback
import com.ultratv.tv.nativeapp.ui.startup.markStartup
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.parental.ParentalStore
import com.ultratv.tv.nativeapp.data.profile.ProfileEntity
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import com.ultratv.tv.nativeapp.data.profile.StartupMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repo: ProfileRepository,
    private val parental: ParentalStore,
    private val providerRepo: com.ultratv.tv.nativeapp.data.repo.ProviderRepository,
) : ViewModel() {
    /** Sources de l'appareil (pour choisir celles que voit un profil). */
    val providers: StateFlow<List<com.ultratv.tv.nativeapp.data.db.ProviderEntity>> =
        providerRepo.observeProviders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    suspend fun sourcesOf(id: Long): List<String>? = repo.sourcesOf(id)
    suspend fun libraryNames(): Map<String, List<String>> = providerRepo.mediaLibraryNames()
    fun setSources(id: Long, names: List<String>?) = viewModelScope.launch { repo.setSourcesFor(id, names) }

    val profiles: StateFlow<List<ProfileEntity>> = repo.profiles
    val current: StateFlow<ProfileEntity?> = repo.current
    val startupMode: StateFlow<StartupMode> = repo.startupMode.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StartupMode.ALWAYS_ASK)
    val parentalPinSet: StateFlow<Boolean> = parental.pinHash.map { it != null }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val simpleModeIds: StateFlow<Set<Long>> = repo.simpleModeProfileIds.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    fun setSimpleMode(id: Long, on: Boolean) = viewModelScope.launch { repo.setSimpleModeFor(id, on) }

    val screenTimeById: StateFlow<Map<Long, String>> = repo.screenTimeById.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    fun setScreenTime(id: Long, encoded: String) = viewModelScope.launch { repo.setScreenTimeFor(id, encoded) }

    fun select(id: Long) = viewModelScope.launch { repo.select(id) }
    fun requestSwitch() = repo.requestSwitch()
    fun cancelSwitch() = repo.cancelSwitch()
    fun create(name: String, color: Int, kids: Boolean) = viewModelScope.launch { repo.create(name, color, kids) }
    fun rename(id: Long, name: String) = viewModelScope.launch { repo.rename(id, name) }
    fun setColor(id: Long, color: Int) = viewModelScope.launch { repo.setColor(id, color) }
    fun setKids(id: Long, kids: Boolean) = viewModelScope.launch { repo.setKids(id, kids) }
    /** Premier code d'un profil sans code. Retirer ou changer un code existant exige ce code ([clearPinWith] / [changePinWith]). */
    fun setFirstPin(id: Long, pin: String) = viewModelScope.launch { repo.setFirstPin(id, pin) }
    suspend fun clearPinWith(id: Long, current: String) = repo.clearPinWith(id, current)
    suspend fun changePinWith(id: Long, current: String, newPin: String) = repo.changePinWith(id, current, newPin)
    fun delete(id: Long) = viewModelScope.launch { repo.delete(id) }
    fun setStartupMode(m: StartupMode) = viewModelScope.launch { repo.setStartupMode(m) }
    suspend fun verifyPin(id: Long, pin: String) = repo.verifyPin(id, pin)
    suspend fun checkParentalPin(pin: String) = parental.check(pin)
}

/** Porte d'entrée du démarrage : faut-il afficher « Qui regarde ? » (null = chargement). */
@HiltViewModel
class ProfileGateViewModel @Inject constructor(repo: ProfileRepository) : ViewModel() {
    // Une exception du flux ne doit jamais laisser un null éternel (écran noir) : journalisée, puis repli « pas de sélection ».
    val needsSelection: StateFlow<Boolean?> = repo.needsSelection
        .markStartup("needsSelection") { it != null }
        .catchWithFallback("needsSelection", false)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

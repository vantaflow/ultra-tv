package com.ultratv.tv.nativeapp.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.data.sync.SyncScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import com.ultratv.tv.nativeapp.data.prefs.AppTheme
import com.ultratv.tv.nativeapp.data.prefs.DefaultPlayer
import com.ultratv.tv.nativeapp.data.prefs.SidebarPosition
import com.ultratv.tv.nativeapp.data.prefs.UserPrefs
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** App-wide preferences VM. Used by MainActivity to switch theme/layout and by
 *  SettingsScreen to mutate them. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val store: UserPreferencesStore,
    @ApplicationContext private val context: Context,
    profileNumbering: com.ultratv.tv.nativeapp.data.repo.ProfileNumbering,
) : ViewModel() {
    /** Numérotation du profil courant (fournie à toute l'interface par ChannelDisplay). */
    val numbering: StateFlow<com.ultratv.tv.nativeapp.data.repo.ChannelNumbering> = profileNumbering.state
    val prefs: StateFlow<UserPrefs> = store.flow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPrefs())

    fun setSidebar(pos: SidebarPosition) = viewModelScope.launch { store.setSidebar(pos) }
    fun setTheme(t: AppTheme) = viewModelScope.launch { store.setTheme(t) }
    fun setDefaultPlayer(p: DefaultPlayer) = viewModelScope.launch { store.setDefaultPlayer(p) }
    fun setAutoSync(v: Boolean) = viewModelScope.launch { store.setAutoSync(v) }
    fun setShowChannelNumbers(v: Boolean) = viewModelScope.launch { store.setShowChannelNumbers(v) }
    fun setSportSection(v: Boolean) = viewModelScope.launch { store.setSportSection(v) }
    fun setShowChannelLogos(v: Boolean) = viewModelScope.launch { store.setShowChannelLogos(v) }
    fun setChannelNumbering(key: String) = viewModelScope.launch { store.setChannelNumbering(key) }
    fun setChannelSort(key: String) = viewModelScope.launch { store.setChannelSort(key) }
    fun setGuideNameWidth(key: String) = viewModelScope.launch { store.setGuideNameWidth(key) }
    fun setHideAdult(v: Boolean) = viewModelScope.launch { store.setHideAdult(v) }
    fun setResumePlayback(v: Boolean) = viewModelScope.launch { store.setResumePlayback(v) }
    fun setAutoPlayNext(v: Boolean) = viewModelScope.launch { store.setAutoPlayNext(v) }
    fun setLaunchAtBoot(v: Boolean) = viewModelScope.launch { store.setLaunchAtBoot(v) }
    fun setAutoPlayLast(v: Boolean) = viewModelScope.launch { store.setAutoPlayLast(v) }
    fun setSyncInterval(hours: Int) = viewModelScope.launch {
        store.setSyncInterval(hours)
        // (Re-)schedule background sync. 0 cancels the periodic worker.
        SyncScheduler.schedule(context, hours)
    }
    fun setWorkerBase(url: String) = viewModelScope.launch { store.setWorkerBase(url) }
    fun setLanguage(code: String) = viewModelScope.launch { store.setLanguage(code) }
    fun setTimeZone(id: String) = viewModelScope.launch { store.setTimeZone(id) }
    fun setTimeFormat(key: String) = viewModelScope.launch { store.setTimeFormat(key) }
    fun setBottomTabs(routes: List<String>) = viewModelScope.launch { store.setBottomTabs(routes) }
    fun setHiddenMenu(routes: Set<String>) = viewModelScope.launch { store.setHiddenMenu(routes) }
    fun setLiveCatsSide(on: Boolean) = viewModelScope.launch { store.setLiveCatsSide(on) }
    fun setGroupVariants(on: Boolean) = viewModelScope.launch { store.setGroupVariants(on) }
    fun setTelemetry(on: Boolean) = viewModelScope.launch { store.setTelemetry(on) }
    fun setBufferSeconds(v: Int) = viewModelScope.launch { store.setBufferSeconds(v) }
    fun setAutoFrameRate(v: Boolean) = viewModelScope.launch { store.setAutoFrameRate(v) }
    fun setZapVertical(v: Boolean) = viewModelScope.launch { store.setZapVertical(v) }
    fun setTunneledPlayback(v: Boolean) = viewModelScope.launch { store.setTunneledPlayback(v) }
    fun setVideoQuality(v: String) = viewModelScope.launch { store.setVideoQuality(v) }
    fun setMaxHeight(v: String) = viewModelScope.launch { store.setMaxHeight(v) }
    fun setVideoSurface(v: String) = viewModelScope.launch { store.setVideoSurface(v) }
    fun setPreferSoftwareDecoder(v: Boolean) = viewModelScope.launch { store.setPreferSoftwareDecoder(v) }
    fun setEpgTimeOffsetMin(v: Int) = viewModelScope.launch { store.setEpgTimeOffsetMin(v) }
    fun setLocalLogosFolderUri(uri: String) = viewModelScope.launch { store.setLocalLogosFolderUri(uri) }
    fun setAccent(key: String) = viewModelScope.launch { store.setAccent(key) }
    fun setTextSize(key: String) = viewModelScope.launch { store.setTextSize(key) }
    fun setSettingsLevel(level: com.ultratv.tv.nativeapp.ui.settings.SettingsLevel) = viewModelScope.launch { store.setSettingsLevel(level) }
    fun setUiSize(key: String) = viewModelScope.launch { store.setUiSize(key) }
    fun setScreenEdges(key: String) = viewModelScope.launch { store.setScreenEdges(key) }
    fun setTvHomeChannels(c: com.ultratv.tv.nativeapp.data.tv.TvChannelsChoice) = viewModelScope.launch { store.setTvHomeChannels(c.encode()) }
    fun setSimpleSize(key: String) = viewModelScope.launch { store.setSimpleSize(key) }
    fun setAnimations(key: String) = viewModelScope.launch { store.setAnimations(key) }
    fun setHomeLayout(layout: com.ultratv.tv.nativeapp.ui.home.HomeLayout) = viewModelScope.launch { store.setHomeLayout(layout.orderCsv(), layout.hiddenCsv()) }
    fun setStartScreen(key: String) = viewModelScope.launch { store.setStartScreen(key) }
    fun setLastScreen(route: String) = viewModelScope.launch { if (prefs.value.lastScreen != route) store.setLastScreen(route) }
    fun setSimpleMode(v: Boolean) = viewModelScope.launch { store.setSimpleMode(v) }
}

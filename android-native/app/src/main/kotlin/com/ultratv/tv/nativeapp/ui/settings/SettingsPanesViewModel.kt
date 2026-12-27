package com.ultratv.tv.nativeapp.ui.settings

import com.ultratv.tv.nativeapp.data.repo.atMostEvery
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ultratv.tv.nativeapp.adaptive.AdaptiveProfile
import com.ultratv.tv.nativeapp.data.db.CategoryDao
import com.ultratv.tv.nativeapp.data.db.ChannelDao
import com.ultratv.tv.nativeapp.data.db.MovieDao
import com.ultratv.tv.nativeapp.data.db.ProviderDao
import com.ultratv.tv.nativeapp.data.db.ProviderEntity
import com.ultratv.tv.nativeapp.data.db.SeriesDao
import com.ultratv.tv.nativeapp.data.db.SyncPart
import com.ultratv.tv.nativeapp.data.prefs.UserPrefs
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.sync.SyncCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class Counts(val live: Int = 0, val movies: Int = 0, val series: Int = 0)
data class CategoryTotals(val enabled: Int = 0, val disabled: Int = 0)

/** État des panneaux de Réglages (synchro, affichage, lecture, langues, à propos). */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SettingsPanesViewModel @Inject constructor(
    val prefs: UserPreferencesStore,
    private val providers: ProviderRepository,
    private val providerDao: ProviderDao,
    private val categoryDao: CategoryDao,
    private val channelDao: ChannelDao,
    private val movieDao: MovieDao,
    private val seriesDao: SeriesDao,
    private val sync: SyncCoordinator,
    private val languages: com.ultratv.tv.nativeapp.data.repo.LanguageManager,
    val adaptive: AdaptiveProfile,
    private val guideChecker: com.ultratv.tv.nativeapp.data.xmltv.GuideChecker,
    private val newCategories: com.ultratv.tv.nativeapp.data.prefs.NewCategoriesStore,
) : ViewModel() {
    /** Nouvelles catégories masquées d'office par les dernières synchros (toutes sources). */
    val newMaskedCount: StateFlow<Int> = newCategories.keys.map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), newCategories.keys.value.size)
    /** L'utilisateur ouvre la gestion des catégories depuis Réglages › Catégories : la ligne disparaît. */
    fun newMaskedSeen() = newCategories.clear()

    val state: StateFlow<UserPrefs> = prefs.flow.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPrefs())
    val provider: StateFlow<ProviderEntity?> = providers.observeProviders().map { ps -> ps.firstOrNull { it.active } ?: ps.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    private val pid = provider.map { it?.id }.distinctUntilChanged()

    /**
     * Catégories du Direct proposées pour les chaînes d'accueil Android TV (source active) : activées et non verrouillées,
     * (identifiant, nom) ; null sans source.
     */
    suspend fun tvChannelCategories(): Pair<Long, List<Pair<String, String>>>? {
        val id = provider.value?.id ?: return null
        val cats = runCatching { categoryDao.forProviderKind(id, "LIVE") }.getOrDefault(emptyList())
        return id to cats.filter { it.enabled && !it.locked }.map { it.remoteId to it.name }
    }

    val counts: StateFlow<Counts> = pid.flatMapLatest { id ->
        if (id == null) flowOf(Counts()) else combine(channelDao.observeCount(id), movieDao.observeCount(id), seriesDao.observeCount(id)) { a, b, c -> Counts(a, b, c) }.atMostEvery(1_000)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Counts())

    val categoryTotals: StateFlow<CategoryTotals> = pid.flatMapLatest { id ->
        if (id == null) flowOf(CategoryTotals()) else categoryDao.observeEnabledCounts(id).atMostEvery(1_000).map { rows -> CategoryTotals(rows.filter { it.enabled }.sumOf { it.n }, rows.filter { !it.enabled }.sumOf { it.n }) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CategoryTotals())

    val langCounts: StateFlow<List<com.ultratv.tv.nativeapp.data.db.LangCount>> = pid.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else categoryDao.observeLangCounts(id).atMostEvery(1_000) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun syncNow() { provider.value?.let { sync.request(it.id, force = true) } }

    fun setMode(m: String) = viewModelScope.launch { prefs.setSyncMode(m) }
    fun setHour(h: Int) = viewModelScope.launch { prefs.setSyncHour(h) }
    fun setUnmetered(v: Boolean) = viewModelScope.launch { prefs.setSyncUnmeteredOnly(v) }

    /** Active / désactive un type de contenu. Désactivé + [purge] : les données déjà téléchargées sont supprimées. */
    fun setExtraEpg(url: String) = viewModelScope.launch { prefs.setExtraEpg(url) }
    /** Nouvelle étendue : le guide est retéléchargé tout de suite, sinon les jours ajoutés resteraient vides jusqu'à la nuit. */
    fun setGuideSpan(span: com.ultratv.tv.nativeapp.data.repo.GuideSpan) = viewModelScope.launch {
        prefs.setGuideSpan(span.key)
        if (state.value.syncEpg) provider.value?.let { providers.retryEpg(it.id) }
    }
    suspend fun verifyGuide(url: String) = guideChecker.check(url)

    fun setPart(part: String, on: Boolean, purge: Boolean) {
        viewModelScope.launch {
            prefs.setSyncPart(part, on)
            val id = provider.value?.id ?: return@launch
            if (!on && purge) when (part) {
                "live" -> { channelDao.deleteForProvider(id); providerDao.markSynced(id, SyncPart.LIVE, 0) }
                "vod" -> { movieDao.deleteForProvider(id); providerDao.markSynced(id, SyncPart.VOD, 0) }
                "series" -> { seriesDao.deleteForProvider(id); providerDao.markSynced(id, SyncPart.SERIES, 0) }
            }
            if (on) sync.request(id, force = false)
        }
    }

    fun setPlayerEngine(v: String) = viewModelScope.launch { prefs.setPlayerEngine(v) }
    fun setDecoder(v: String) = viewModelScope.launch { prefs.setDecoderMode(v) }
    fun setBufferPreset(v: String) = viewModelScope.launch { prefs.setBufferPreset(v) }
    fun backToAuto() = viewModelScope.launch { prefs.resetPlaybackToAuto() }
    /** Résultat du dernier changement de langues (purge / resynchronisation) : l'écran affiche le message. */
    private val _langNotice = kotlinx.coroutines.flow.MutableSharedFlow<com.ultratv.tv.nativeapp.data.repo.LanguageManager.Outcome>(extraBufferCapacity = 4)
    val langNotice: kotlinx.coroutines.flow.SharedFlow<com.ultratv.tv.nativeapp.data.repo.LanguageManager.Outcome> = _langNotice

    private fun changeLanguages(languages: Set<String>? = null, multi: Boolean? = null, unknown: Boolean? = null) = viewModelScope.launch {
        val out = this@SettingsPanesViewModel.languages.change(languages, multi, unknown)
        com.ultratv.tv.nativeapp.data.config.DisplayPrefsEvents.changed()
        if (out.changed) _langNotice.tryEmit(out)
    }

    fun setLanguages(csv: String) = changeLanguages(languages = csv.split(',').filter { it.isNotBlank() }.toSet())
    fun setPreferredQuality(v: String) = viewModelScope.launch { prefs.setPreferredQuality(v) }
    fun setSyncDisplayPrefs(v: Boolean) = viewModelScope.launch { prefs.setSyncDisplayPrefs(v); if (v) com.ultratv.tv.nativeapp.data.config.DisplayPrefsEvents.changed() }
    fun setIncludeMulti(v: Boolean) = changeLanguages(multi = v)
    fun setIncludeUnknown(v: Boolean) = changeLanguages(unknown = v)
}

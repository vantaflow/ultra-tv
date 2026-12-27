package com.ultratv.tv.nativeapp.ui.live

import com.ultratv.tv.nativeapp.data.db.observeCategoryCounts
import com.ultratv.tv.nativeapp.data.repo.atMostEvery
import com.ultratv.tv.nativeapp.data.repo.snapshotWhile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.map
import com.ultratv.tv.nativeapp.data.db.CategoryEntity
import com.ultratv.tv.nativeapp.data.prefs.FavoriteCategoriesStore
import com.ultratv.tv.nativeapp.data.db.ChannelDao
import com.ultratv.tv.nativeapp.data.db.ChannelEntity
import com.ultratv.tv.nativeapp.data.db.EpgDao
import com.ultratv.tv.nativeapp.data.db.EpgEntity
import com.ultratv.tv.nativeapp.data.prefs.HiddenCategoriesStore
import com.ultratv.tv.nativeapp.data.prefs.LockedChannelsStore
import com.ultratv.tv.nativeapp.data.repo.CatalogRepository
import com.ultratv.tv.nativeapp.data.repo.LivePlaybackQueue
import com.ultratv.tv.nativeapp.data.repo.PlaybackContext
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.reminders.RemindersScheduler
import com.ultratv.tv.nativeapp.data.sync.SyncCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/** Catégorie « Tout » (toutes les chaînes) et « Favoris » (colonne de gauche du Direct). */
const val CATEGORY_ALL = "__all__"
const val CATEGORY_FAVORITES = "__fav__"

/** Entrée de la colonne de catégories : nom, compteur réel, verrouillage parental. */
data class DirectCategory(val id: String, val name: String?, val count: Int, val locked: Boolean = false, val sections: Int = 0, val fav: Boolean = false)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class LiveViewModel @Inject constructor(
    private val provider: ProviderRepository,
    private val catalog: CatalogRepository,
    private val hiddenStore: HiddenCategoriesStore,
    private val favCats: com.ultratv.tv.nativeapp.data.prefs.FavoriteCategoriesStore,
    lockedStore: LockedChannelsStore,
    parentalLocks: com.ultratv.tv.nativeapp.data.parental.ParentalLocks,
    private val playback: PlaybackContext,
    private val epgDao: EpgDao,
    private val zapQueue: LivePlaybackQueue,
    private val reminders: RemindersScheduler,
    private val channelDao: ChannelDao,
    private val prefs: com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore,
    private val adaptive: com.ultratv.tv.nativeapp.adaptive.AdaptiveProfile,
    private val profiles: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
    private val syncCoordinator: SyncCoordinator,
    syncBus: com.ultratv.tv.nativeapp.data.repo.SyncStatusBus,
    private val backfill: com.ultratv.tv.nativeapp.data.repo.LiveOrderBackfill,
    private val db: com.ultratv.tv.nativeapp.data.db.UltraDb,
    private val channelOrder: com.ultratv.tv.nativeapp.data.repo.ChannelOrderRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appCtx: android.content.Context,
) : ViewModel() {

    private val _locked = lockedStore
    /** Chaînes qui exigent le code : verrouillées une à une ou rangées dans une catégorie verrouillée. */
    val lockedChannels: StateFlow<Set<String>> = parentalLocks.effective
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val providers = provider.observeProviders().distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Synchro en cours : compteurs lus une seule fois au lieu d'être relancés (GROUP BY sur ~55 000 chaînes) à chaque lot inséré. */
    private val syncing: Flow<Boolean> = syncBus.status.map { it != null }.distinctUntilChanged()

    /** Écriture massive en cours (synchro OU remplissage différé de l'ordre) : aucune relecture ne suit chaque lot. */
    private val busy: Flow<Boolean> = combine(syncing, backfill.running) { a, b -> a || b }.distinctUntilChanged()

    private val pid: Flow<Long?> = providers.map { ps -> (ps.firstOrNull { it.active } ?: ps.firstOrNull())?.id }.distinctUntilChanged()

    private val landing = appCtx.getSharedPreferences("direct_state", android.content.Context.MODE_PRIVATE)
    /** null = pas encore choisi : on ouvre sur la dernière catégorie utilisée, sinon Favoris, sinon la première non vide. */
    private val _selected = MutableStateFlow<String?>(null)
    fun selectCategory(id: String) { _selected.value = id; if (id != CATEGORY_ALL) landing.edit().putString("last", id).apply() }

    /** Favoris, Tout, puis les catégories NON vides avec leur compteur réel (SQL, servi par l'index). */
    val categories: StateFlow<List<DirectCategory>> = combine(pid, hiddenStore.hidden, favCats.keys) { id, hidden, fk -> Triple(id, hidden, fk) }
        .flatMapLatest { (id, hidden, fk) ->
            if (id == null) flowOf(emptyList())
            else combine(
                catalog.categories(id, "LIVE"),
                channelDao.observeCategoryCounts(id).atMostEvery(1_000).snapshotWhile(busy),
                catalog.favoriteCount(id, "LIVE"),
            ) { cats: List<CategoryEntity>, counts, favCount ->
                buildDirectCategories(cats, counts, favCount, id, hidden, FavoriteCategoriesStore.idsOf(fk, id, "LIVE"))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedCategory: StateFlow<String> = combine(_selected, categories) { sel, cats -> sel ?: pickLanding(cats, landing.getString("last", null)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CATEGORY_ALL)

    /** Filtre de langue TEMPORAIRE de la vue (oublié à la fermeture de l'écran) + langues présentes avec leurs effectifs. */
    private val _langView = MutableStateFlow(com.ultratv.tv.nativeapp.data.repo.LangView.ALL)
    val langView: StateFlow<com.ultratv.tv.nativeapp.data.repo.LangView> = _langView
    fun toggleLang(code: String) { _langView.value = _langView.value.toggle(code) }
    fun clearLangView() { _langView.value = com.ultratv.tv.nativeapp.data.repo.LangView.ALL }
    val langCounts: StateFlow<List<com.ultratv.tv.nativeapp.data.db.LangCount>> = pid.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else channelDao.observeLangCounts(id).atMostEvery(1_000).snapshotWhile(busy) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * L'ordre précalculé (catRank) est-il prêt pour cette source ? Faux seulement juste après la migration 17 → 18, le
     * temps du remplissage en tâche de fond : « Tout » garde alors l'ancienne requête jointe (même ordre).
     */
    private val ranked: StateFlow<Boolean> = pid.flatMapLatest { id -> if (id == null) flowOf(true) else channelDao.observeHasUnranked(id).map { !it } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Listes (catégories, favoris) de la source qui ont un ORDRE PERSONNEL pour le profil courant. */
    val customScopes: StateFlow<Set<String>> = pid.flatMapLatest { id -> if (id == null) flowOf(emptySet()) else channelOrder.observeScopes(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    /** Déplacement en cours d'une chaîne (menu « Déplacer ») ; null = aucun. */
    data class MoveState(val scope: String, val key: String, val title: String, val providerId: Long = 0)
    private val _move = MutableStateFlow<MoveState?>(null)
    val moveState: StateFlow<MoveState?> = _move.asStateFlow()
    private var moveKeys: List<String> = emptyList()
    private var movePid: Long = 0
    private var moveBefore: Map<String, Int> = emptyMap()
    private val moveLock = kotlinx.coroutines.sync.Mutex()

    /** « Déplacer » : la liste affichée (catégorie ou favoris, pas « Tout ») devient modifiable. */
    fun startMove(channel: ChannelEntity) {
        val scope = selectedCategory.value
        if (scope == CATEGORY_ALL) return
        viewModelScope.launch {
            moveLock.withLock {
                movePid = channel.providerId
                moveKeys = channelOrder.orderedKeys(movePid, scope)
                moveBefore = channelOrder.positions(movePid, scope)
                _move.value = MoveState(scope, channel.remoteId, channel.title, channel.providerId)
            }
        }
    }

    /** Monte (delta < 0) ou descend (delta > 0) la chaîne en cours de déplacement ; la liste affichée suit aussitôt. */
    fun moveStep(delta: Int) {
        viewModelScope.launch {
            moveLock.withLock {
                val m = _move.value ?: return@withLock
                val next = com.ultratv.tv.nativeapp.data.repo.ChannelOrder.move(moveKeys, m.key, delta)
                if (next == moveKeys) return@withLock
                moveKeys = next
                channelOrder.save(movePid, m.scope, next)
            }
        }
    }

    /** OK : garde le nouvel ordre. */
    fun commitMove() { viewModelScope.launch { moveLock.withLock { _move.value = null }; com.ultratv.tv.nativeapp.data.config.DisplayPrefsEvents.changed(movePid) } }

    /** Retour : remet l'ordre d'avant le déplacement. */
    fun cancelMove() {
        viewModelScope.launch {
            moveLock.withLock {
                val m = _move.value ?: return@withLock
                channelOrder.restore(movePid, m.scope, moveBefore)
                _move.value = null
            }
        }
    }

    /** « Réinitialiser l'ordre » de la liste affichée (catégorie ou favoris) : retour à l'ordre naturel. */
    fun resetOrder() {
        val scope = selectedCategory.value
        if (scope == CATEGORY_ALL) return
        val id = providers.value.let { ps -> (ps.firstOrNull { it.active } ?: ps.firstOrNull())?.id } ?: return
        viewModelScope.launch { channelOrder.reset(id, scope); com.ultratv.tv.nativeapp.data.config.DisplayPrefsEvents.changed(id) }
    }

    /** Source « Tout » en cours (pagination par clé) : invalidée À LA MAIN, voir [allInvalidations]. */
    @Volatile private var allSource: com.ultratv.tv.nativeapp.data.repo.LiveAllPagingSource? = null

    /**
     * Lignes regroupées de la catégorie [cat] (réglage « Regrouper les qualités »). Favoris : jamais (l'utilisateur les a
     * choisis un à un). « Tout » : jamais (jusqu'à 55 000 chaînes à comparer sur une box modeste).
     */
    private fun variantGroups(id: Long, cat: String): Flow<com.ultratv.tv.nativeapp.data.repo.VariantGroups> =
        if (cat == CATEGORY_FAVORITES || cat == CATEGORY_ALL) flowOf(com.ultratv.tv.nativeapp.data.repo.VariantGroups.NONE)
        else prefs.flow.map { it.groupVariants }.distinctUntilChanged().flatMapLatest { on ->
            if (!on) flowOf(com.ultratv.tv.nativeapp.data.repo.VariantGroups.NONE)
            else combine(channelDao.observeVariantRows(id, cat).atMostEvery(1_000).snapshotWhile(busy), lockedChannels) { rows, locked ->
                com.ultratv.tv.nativeapp.data.repo.VariantGroups.build(rows) { "$id:$it" in locked }
            }.flowOn(kotlinx.coroutines.Dispatchers.Default)
        }.distinctUntilChanged()

    /** Regroupement de la catégorie affichée (compteur, zapping, retour du plein écran). */
    val groups: StateFlow<com.ultratv.tv.nativeapp.data.repo.VariantGroups> = combine(pid, selectedCategory) { id, cat -> id to cat }
        .flatMapLatest { (id, cat) -> if (id == null) flowOf(com.ultratv.tv.nativeapp.data.repo.VariantGroups.NONE) else variantGroups(id, cat) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.ultratv.tv.nativeapp.data.repo.VariantGroups.NONE)

    /** Chaînes de la catégorie choisie, paginées (Paging 3 sur Room : seules les lignes visibles sont chargées). */
    val channels: Flow<PagingData<ChannelEntity>> = combine(pid, selectedCategory.debounce(120), hiddenStore.hidden, _langView, profiles.currentId, ranked, customScopes, channelOrder.sortSettings) { a -> a.toList() }   // liste : égalité par contenu (un Array se compare par référence)
        .distinctUntilChanged()
        .flatMapLatest { arr ->
            @Suppress("UNCHECKED_CAST") val id = arr[0] as Long?; val cat = arr[1] as String; val hidden = arr[2] as Set<String>; val lv = arr[3] as com.ultratv.tv.nativeapp.data.repo.LangView; val custom = arr[6] as Set<String>; val ss = arr[7] as com.ultratv.tv.nativeapp.data.repo.ChannelOrderRepository.SortSettings; val profileId = profiles.currentIdNow
            if (id == null) flowOf(PagingData.empty())
            else variantGroups(id, cat).flatMapLatest { g -> Pager(com.ultratv.tv.nativeapp.data.repo.PagingMemory.config(40, 24, 60)) {
                when {
                    cat == CATEGORY_FAVORITES -> if (com.ultratv.tv.nativeapp.data.repo.ChannelOrder.FAVORITES_SCOPE in custom) channelDao.pagedFavoritesOrdered(id, lv.useLang, lv.langs, profiles.currentIdNow)
                        else if (ss.active) channelDao.pagedFavoritesSorted(id, lv.useLang, lv.langs, profileId, ss.sort.sql, ss.srcNum)
                        else channelDao.pagedFavorites(id, lv.useLang, lv.langs, profiles.currentIdNow)
                    cat == CATEGORY_ALL -> {
                        val hiddenIds = hidden.filter { it.startsWith("LIVE:$id:") }.map { it.substringAfterLast(':') }
                        if (ss.active) channelDao.pagedAllSorted(id, if (hiddenIds.isEmpty()) 0 else 1, hiddenIds.ifEmpty { listOf("") }, lv.useLang, lv.langs.ifEmpty { listOf("") }, profileId, ss.sort.sql, ss.srcNum)
                        else if (arr[5] == true) com.ultratv.tv.nativeapp.data.repo.LiveAllPagingSource(channelDao, id, com.ultratv.tv.nativeapp.data.repo.LiveAllFilter(hiddenIds, lv.useLang, lv.langs)).also { allSource = it }
                        else if (hiddenIds.isEmpty()) channelDao.pagedAllLegacy(id, lv.useLang, lv.langs) else channelDao.pagedAllExcludingLegacy(id, hiddenIds, lv.useLang, lv.langs)
                    }
                    else -> if (cat in custom) channelDao.pagedForCategoryOrdered(id, cat, lv.useLang, lv.langs, profiles.currentIdNow)
                        else if (ss.active) channelDao.pagedForCategorySorted(id, cat, lv.useLang, lv.langs, profileId, ss.sort.sql, ss.srcNum)
                        else channelDao.pagedForCategory(id, cat, lv.useLang, lv.langs)
                }
            }.flow.map { page -> if (g.repOf.isEmpty()) page else page.filter { g.keeps(it.id) }.map { g.shown(it, channelDao::byId) } } }
        }
        .cachedIn(viewModelScope)

    // ── Programme en cours / suivant, chargé pour les lignes VISIBLES seulement ──
    private val _nowNext = MutableStateFlow<Map<Long, Pair<EpgEntity?, EpgEntity?>>>(emptyMap())
    val nowNext: StateFlow<Map<Long, Pair<EpgEntity?, EpgEntity?>>> = _nowNext.asStateFlow()
    private val visibleIds = MutableStateFlow<List<Long>>(emptyList())
    fun setVisible(ids: List<Long>) { visibleIds.value = ids }

    private suspend fun loadNowNext(ids: List<Long>) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        val raw = ids.chunked(500).flatMap { epgDao.rangeForChannels(it, now - 30 * 60_000, now + 6 * 60 * 60_000) }
        // Regroupement et recherche du programme en cours / suivant hors thread principal.
        val add = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val rows = raw.groupBy { it.channelId }
            ids.associateWith { id -> com.ultratv.tv.nativeapp.ui.common.EpgProgress.currentAndNext(rows[id].orEmpty(), now) }
        }
        _nowNext.value = (_nowNext.value + add).let { m -> if (m.size > 600) add else m }
        // Guide complet absent (box qui n'a pas fini la synchro, XMLTV en échec) : programme court du fournisseur.
        val missing = ids.filter { add[it]?.first == null }
        if (missing.isNotEmpty()) viewModelScope.launch {
            if (catalog.ensureShortEpg(missing)) loadNowNextLocal(missing)
        }
    }

    /** Les [count] prochains programmes d'UNE chaîne (panneau de détail) : lecture hors thread principal, une seule chaîne. */
    suspend fun upcoming(channelId: Long, count: Int = 2): List<EpgEntity> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val now = System.currentTimeMillis()
        com.ultratv.tv.nativeapp.ui.common.EpgProgress.upcoming(epgDao.rangeForChannels(listOf(channelId), now, now + 12 * 60 * 60_000), now, count)
    }

    /** Relecture locale seulement (pas de nouvel appel réseau) après un programme court. */
    private suspend fun loadNowNextLocal(ids: List<Long>) {
        val now = System.currentTimeMillis()
        val rows = epgDao.rangeForChannels(ids, now - 30 * 60_000, now + 6 * 60 * 60_000).groupBy { it.channelId }
        _nowNext.value = _nowNext.value + ids.associateWith { id -> com.ultratv.tv.nativeapp.ui.common.EpgProgress.currentAndNext(rows[id].orEmpty(), now) }
    }

    /**
     * Quand recharger « Tout » : à la FIN d'une écriture massive (synchro, remplissage), ou à une modification de la table
     * des chaînes hors synchro (catégorie réordonnée / désactivée). Pendant une synchro, rien : avant, chaque lot inséré
     * relançait la requête de la page et rediffait la liste (images saccadées pendant toute la synchro).
     */
    private val allInvalidations: Flow<Unit> = kotlinx.coroutines.flow.merge(
        busy.flatMapLatest { b -> if (b) kotlinx.coroutines.flow.emptyFlow() else channelTableChanges() },
        busy.drop(1).filter { !it }.map { },
    ).debounce(300)

    private fun channelTableChanges(): Flow<Unit> = kotlinx.coroutines.flow.callbackFlow {
        val obs = object : androidx.room.InvalidationTracker.Observer("channel") {
            override fun onInvalidated(tables: Set<String>) { trySend(Unit) }
        }
        db.invalidationTracker.addObserver(obs)
        awaitClose { db.invalidationTracker.removeObserver(obs) }
    }.flowOn(kotlinx.coroutines.Dispatchers.IO)

    init {
        // Base migrée depuis la version 17 : l'ordre précalculé est rempli en tâche de fond (sans effet sinon).
        viewModelScope.launch { ranked.collect { if (!it) backfill.ensure() } }
        viewModelScope.launch { allInvalidations.collect { allSource?.invalidate() } }
        viewModelScope.launch { visibleIds.debounce(120).collect { loadNowNext(it) } }
        viewModelScope.launch { while (true) { delay(60_000); loadNowNext(visibleIds.value) } }
        // Lien `ultratv://live?category=…` (Kairo) : catégorie appliquée une fois les catégories connues, sinon ignorée.
        viewModelScope.launch {
            combine(com.ultratv.tv.nativeapp.StartupNav.liveCategory, categories) { req, cats -> req to cats }
                .collect { (req, cats) ->
                    if (req == null || cats.isEmpty()) return@collect
                    requestedCategory(cats, req)?.let { _selected.value = it }
                    com.ultratv.tv.nativeapp.StartupNav.liveCategory.value = null
                }
        }
    }

    fun toggleLock(channel: ChannelEntity) {
        viewModelScope.launch {
            val on = _locked.keyFor(channel.providerId, channel.remoteId) in _locked.locked.first()
            _locked.set(channel.providerId, channel.remoteId, !on)
        }
    }

    val favoriteIds: StateFlow<Set<String>> = pid.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else catalog.favoritesByKind(id, "LIVE") }
        .map { l -> l.map { it.remoteId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch { catalog.setFavorite(channel.providerId, "LIVE", channel.remoteId, channel.remoteId !in favoriteIds.value) }
    }

    fun addReminder(channel: ChannelEntity, prog: EpgEntity) {
        viewModelScope.launch {
            reminders.add(
                com.ultratv.tv.nativeapp.data.reminders.ReminderEntity(
                    providerId = channel.providerId, channelRemoteId = channel.remoteId, channelName = channel.name,
                    programmeTitle = prog.title, startMs = prog.startMs, endMs = prog.endMs,
                ),
            )
        }
    }

    /** Guide complet d'une chaîne (aujourd'hui + demain), pour le rattrapage et les rappels. */
    suspend fun loadDaySchedule(channelId: Long): List<EpgEntity> {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }
        return epgDao.forChannelInRange(channelId, cal.timeInMillis, cal.timeInMillis + 48 * 3_600_000L)
    }

    private val _resolving = MutableStateFlow(false)
    val resolving: StateFlow<Boolean> = _resolving.asStateFlow()

    /**
     * Ouvre le lecteur plein écran. File de zapping = fenêtre de ±200 chaînes autour de la chaîne
     * choisie dans la catégorie courante (jamais les 55 000 en mémoire).
     */
    /** Autres qualités de la même chaîne (même nom et même langue) ; vide s'il n'y en a pas. */
    suspend fun variantsOf(c: ChannelEntity): List<ChannelEntity> =
        channelDao.variantsOf(c.providerId, c.title, c.lang).takeIf { v -> v.size > 1 && v.any { it.id == c.id } }.orEmpty()

    /** Variante à lancer selon la qualité préférée (réglage) ; la chaîne choisie telle quelle si rien ne correspond. */
    private suspend fun preferredVariant(c: ChannelEntity): ChannelEntity {
        val raw = prefs.flow.first().preferredQuality
        val lowRam = adaptive.state.value.auto.lowRam
        // Box basse : « auto » ne change que les chaînes 4K (jamais de montée en qualité).
        if (lowRam && raw == "auto" && c.quality < 4) return c
        val pref = effectiveQualityPref(raw, lowRam)
        if (pref == "auto") return c
        return pickVariant(c, variantsOf(c), pref)
    }

    /**
     * Chaîne (variante que lancerait [resolveAndPlay]) et adresse pour l'aperçu vidéo : même chaîne que OK, donc passage
     * en plein écran sans rechargement. Toute résolution d'adresse ajoutée à [resolveAndPlay] doit aussi passer ici.
     */
    // Portail Stalker : lien de lecture demandé au portail (create_link) au moment de l'aperçu.
    suspend fun previewStream(c: ChannelEntity): Pair<ChannelEntity, String> { val t = preferredVariant(c); return t to t.streamUrl }   // stalker:// : résolu par la session à chaque ouverture

    fun resolveAndPlay(channel0: ChannelEntity, exact: Boolean = false, onReady: (url: String, title: String) -> Unit) {
        viewModelScope.launch {
            _resolving.value = true
            try {
                val channel = if (exact) channel0 else preferredVariant(channel0)
                val cat = selectedCategory.value
                val window = when (cat) {
                    CATEGORY_FAVORITES -> channelOrder.favorites(channel.providerId)
                    CATEGORY_ALL -> if (channelOrder.sortNow().active) channelOrder.allWindow(channel.providerId, channel, 401)
                    else if (ranked.value && channel.catRank > 0) com.ultratv.tv.nativeapp.data.repo.LiveAllPagingSource.window(channelDao, channel)
                    else {
                        // Repli (ordre pas encore précalculé) : ancienne méthode, même ordre.
                        val rank = channelDao.rankAllLegacy(channel.providerId, channel.id)
                        channelDao.windowAllLegacy(channel.providerId, 401, (rank - 200).coerceAtLeast(0))
                    }
                    else -> {
                        channelOrder.categoryWindow(channel.providerId, cat, channel, 401)
                    }
                }
                val g = groups.value   // qualités regroupées : une seule étape de zapping par chaîne, dans l'ordre de la liste
                val steps = if (g.repOf.isEmpty()) window else window.filter { g.keeps(it.id) }.map { g.shown(it, channelDao::byId) }
                zapQueue.set(_langView.value.filter(steps) { it.lang }.map { if (it.id == channel0.id) channel else it }.ifEmpty { listOf(channel) }, channel)
                val url = channel.streamUrl
                playback.set(PlaybackContext.Item(channel.providerId, "LIVE", channel.remoteId, channel.title, channel.logo, url))
                onReady(url, channel.title)
            } finally { _resolving.value = false }
        }
    }

    fun refresh() {
        val id = providers.value.firstOrNull { it.active }?.id ?: providers.value.firstOrNull()?.id ?: return
        syncCoordinator.request(id, force = true)
    }
}

/**
 * Liste de la colonne de gauche du Direct : Favoris, Tout, puis les catégories NON vides, hors catégories masquées du
 * profil (clés `LIVE:fournisseur:catégorie`), dans l'ordre du fournisseur. Partagée avec le sélecteur de groupe du Guide TV.
 */
fun buildDirectCategories(
    cats: List<CategoryEntity>, counts: List<com.ultratv.tv.nativeapp.data.db.CategoryCount>, favCount: Int,
    providerId: Long, hidden: Set<String>, favs: Set<String> = emptySet(),
): List<DirectCategory> {
    val byId = counts.associate { it.categoryId to it.n }
    val secById = counts.associate { it.categoryId to it.sections }
    // Catégories favorites (issue #249) en tête, avec leur étoile ; les autres gardent l'ordre personnalisé.
    val visible = FavoriteCategoriesStore.favoritesFirst(
        cats.filter { "LIVE:$providerId:${it.remoteId}" !in hidden }
            .mapNotNull { c -> byId[c.remoteId]?.takeIf { it > 0 }?.let { DirectCategory(c.remoteId, c.name, it, c.locked, secById[c.remoteId] ?: 0, c.remoteId in favs) } },
        favs,
    ) { it.id }
    val total = visible.sumOf { it.count }
    return listOf(DirectCategory(CATEGORY_FAVORITES, null, favCount), DirectCategory(CATEGORY_ALL, null, total)) + visible
}

/** Catégorie demandée par lien : seulement une catégorie visible (non masquée), non vide et non verrouillée. */
fun requestedCategory(cats: List<DirectCategory>, requested: String): String? =
    cats.firstOrNull { it.id == requested && it.id != CATEGORY_ALL && it.id != CATEGORY_FAVORITES && it.count > 0 && !it.locked }?.id

/** Catégorie d'ouverture du Direct : dernière utilisée (si elle existe encore), sinon Favoris (s'il y en a), sinon la première non vide. */
fun pickLanding(cats: List<DirectCategory>, last: String?): String {
    if (cats.isEmpty()) return CATEGORY_ALL
    last?.let { l -> if (cats.any { it.id == l && it.count > 0 }) return l }
    cats.firstOrNull { it.id == CATEGORY_FAVORITES && it.count > 0 }?.let { return it.id }
    return cats.firstOrNull { it.id != CATEGORY_FAVORITES && it.id != CATEGORY_ALL && it.count > 0 }?.id ?: CATEGORY_ALL
}

/**
 * Qualité effective : sur une box à mémoire basse, « auto » et « 4k » deviennent « fhd » — on lance la variante FHD/HD/SD
 * d'une chaîne 4K quand elle existe (pickVariant retombe sur la meilleure en dessous). Un choix manuel plus bas est respecté.
 */
fun effectiveQualityPref(pref: String, lowRam: Boolean): String = when {
    !lowRam -> pref
    pref == "auto" || pref == "4k" -> "fhd"
    else -> pref
}

/** Qualité demandée → variante : exacte, sinon la meilleure en dessous, sinon la plus basse au-dessus ; qualité inconnue en dernier recours. */
fun pickVariant(current: ChannelEntity, variants: List<ChannelEntity>, pref: String): ChannelEntity {
    val want = when (pref) { "4k" -> 4; "fhd" -> 3; "hd" -> 2; "sd" -> 1; else -> return current }
    val known = variants.filter { it.quality > 0 }
    if (known.isEmpty()) return current
    return known.firstOrNull { it.quality == want }
        ?: known.filter { it.quality < want }.maxByOrNull { it.quality }
        ?: known.filter { it.quality > want }.minByOrNull { it.quality }
        ?: current
}

package com.ultratv.tv.nativeapp.data.config

import com.ultratv.tv.nativeapp.data.repo.ChannelHidingRules
import kotlinx.coroutines.flow.drop
import com.ultratv.tv.nativeapp.data.profile.applySharedProfiles
import com.ultratv.tv.nativeapp.data.db.UltraDb
import com.ultratv.tv.nativeapp.data.prefs.ProviderLimitsStore
import com.ultratv.tv.nativeapp.data.prefs.UserPreferencesStore
import com.ultratv.tv.nativeapp.data.repo.ProviderRepository
import com.ultratv.tv.nativeapp.data.sync.SyncCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** Une source liée au cloud, à retirer localement : en attente d'une confirmation si des données en dépendent. */
data class PendingRemoval(val localId: Long, val name: String, val dependents: Int)

data class CloudSyncState(
    val syncing: Boolean = false,
    val lastSyncAt: Long = 0L,
    val devices: List<CloudDevice> = emptyList(),
    val selfId: String? = null,
    val pending: List<PendingRemoval> = emptyList(),
    val failed: Boolean = false,
    /** Appareil révoqué depuis le tableau de bord : appairage oublié, sources reçues du cloud retirées. */
    val revoked: Boolean = false,
    /** Résumé du dernier passage. */
    val added: Int = 0, val updated: Int = 0, val removed: Int = 0,
) {
    val deviceCount: Int get() = devices.size
    val selfName: String get() = devices.firstOrNull { it.id == selfId }?.let { CloudSyncLogic.deviceDisplayName(it) }.orEmpty()
}

/**
 * Synchro des sources avec le compte cloud : récupération conditionnelle (ETag), fusion (voir [CloudSyncLogic]),
 * envoi / partage d'une source locale, renommage de l'appareil. Une seule synchro à la fois.
 */
@Singleton
class CloudSyncManager @Inject constructor(
    private val repo: ProviderRepository,
    private val source: CloudConfigSource,
    private val client: CloudSyncClient,
    private val links: CloudLinkStore,
    private val tokens: DeviceTokenStore,
    private val prefs: UserPreferencesStore,
    private val db: UltraDb,
    private val limits: ProviderLimitsStore,
    private val sync: SyncCoordinator,
    private val categories: com.ultratv.tv.nativeapp.data.repo.CategoryManager,
    private val languages: com.ultratv.tv.nativeapp.data.repo.LanguageManager,
    private val statusBus: com.ultratv.tv.nativeapp.data.repo.SyncStatusBus,
    private val profileRepo: com.ultratv.tv.nativeapp.data.profile.ProfileRepository,
    private val profileLog: com.ultratv.tv.nativeapp.data.profile.ProfileSyncLog,
    private val profileCats: com.ultratv.tv.nativeapp.data.repo.ProfileCategories,
    private val handoffs: HandoffInbox,
    private val profileSwitcher: com.ultratv.tv.nativeapp.data.repo.ProfileSwitcher,
    private val profileSources: dagger.Lazy<com.ultratv.tv.nativeapp.data.profile.ProfileSources>,
    private val favCats: com.ultratv.tv.nativeapp.data.prefs.FavoriteCategoriesStore,
) {
    private val mutex = Mutex()
    /** Premier relevé de chaque lancement : toujours complet (jamais en 304), pour réparer un état où une source du site manque ici. */
    @Volatile private var fullFetchDone = false
    /** Cadence adaptative (2 min après un changement, puis 10 min) et empreintes de ce qui a déjà été envoyé. */
    private val cadence = SyncCadence()
    private val pushGate = SyncPushGate()
    private val _state = MutableStateFlow(CloudSyncState(lastSyncAt = links.lastSyncAt, devices = links.devices(), selfId = links.selfId()))
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    val isPaired: Boolean get() = tokens.isPaired

    private suspend fun workerBase(): String? {
        val raw = WorkerUrl.resolve(prefs.flow.first().workerBaseUrl)
        return WorkerUrl.normalize(raw, allowCleartext = com.ultratv.tv.nativeapp.BuildConfig.DEBUG)
    }

    /** Identifiant cloud d'une source locale (null = source locale privée, jamais envoyée). */
    fun cloudIdOf(localId: Long): String? = links.cloudIdOf(localId)
    fun sharedWith(localId: Long): Int = links.cloudIdOf(localId)?.let { links.sharedWith(it) } ?: 0

    /** Au moins une source liée n'autorise qu'une connexion et est reçue par plusieurs appareils. */
    suspend fun connectionWarning(): Boolean {
        val s = _state.value
        if (s.deviceCount < 2) return false
        return repo.observeAllProviders().first().any { p ->
            val cid = links.cloudIdOf(p.id) ?: return@any false
            CloudSyncLogic.connectionWarning(limits.maxConnections(p.id), links.sharedWith(cid))
        }
    }

    /**
     * Relit la configuration cloud et fusionne. [force] ignore l'ETag. Ne lève jamais : un échec réseau laisse l'état intact
     * (`failed`), un jeton révoqué est signalé par `NotPaired` dans le résultat.
     */
    suspend fun sync(force: Boolean = false): Result = mutex.withLock {
        if (!tokens.isPaired) {
            // Jeton déjà effacé par un refus du serveur (version précédente, ou appel TMDB / notes refusé avant la synchro)
            // alors que des sources liées au cloud sont encore là : c'est une révocation jamais appliquée. Un
            // dé-appairage depuis les Réglages efface aussi les liens (forget), il n'est donc pas concerné.
            if (hasCloudLinkedSources()) onRevoked()
            return Result.NotPaired
        }
        val base = workerBase() ?: return Result.Failed
        _state.value = _state.value.copy(syncing = true, failed = false)
        try {
            // Suppressions faites hors ligne : transmises d'abord ; la configuration est alors relue en entier.
            links.migrateEtag()
            val firstFullFetch = !fullFetchDone
            fullFetchDone = true
            val flushed = flushPendingDeletes(base)
            val fetched = source.withToken(base) { t -> client.fetch(base, t, if (force || flushed || firstFullFetch || mediaRetry.anyDue(System.currentTimeMillis())) null else links.etag()) }
            // Demande « Reprendre sur cet appareil » déposée par un autre appareil : en-tête de la réponse (200 comme 304).
            handoffs.note(fetched.handoff)
            if (fetched.notModified) {
                com.ultratv.tv.nativeapp.UtvLog.i(com.ultratv.tv.nativeapp.UtvLog.CLOUD, "304: configuration inchangée (etag=${links.etag() ?: "-"}), aucun plan à appliquer")
                links.lastSyncAt = System.currentTimeMillis()
                // Configuration inchangée : les profils, favoris et reprises peuvent avoir changé ailleurs, on les échange
                // quand même (avant : seulement 60 s après un changement local ou toutes les 10 min, donc parfois jamais
                // pendant qu'on regarde une chaîne).
                stateScope.launch { syncSharedState() }
                _state.value = _state.value.copy(syncing = false, lastSyncAt = links.lastSyncAt, added = 0, updated = 0, removed = 0)
                return Result.Done
            }
            // Source supprimée ici dont la suppression n'est pas encore partie : on ne la recrée pas.
            val cfg = CloudSyncLogic.withoutPendingDeletes(CloudSyncLogic.parseConfig(fetched.body), links.pendingDeletes())
            links.saveDevices(cfg.selfId, cfg.devices)
            val summary = apply(cfg)
            mediaRetry.retain(cfg.providers.map { it.id }.toSet())
            // Configuration reçue d'un autre appareil : cadence rapide pendant 10 min.
            if (summary.added + summary.updated + summary.removed > 0 || summary.pending.isNotEmpty()) cadence.noteChange()
            // ETag toujours retenu : un serveur multimédia injoignable est réessayé selon SON délai (MediaRetry, relecture
            // complète quand il est écoulé), plus en relisant et réappliquant toute la configuration toutes les 2 minutes.
            links.setEtag(fetched.etag)
            com.ultratv.tv.nativeapp.UtvLog.i(com.ultratv.tv.nativeapp.UtvLog.CLOUD, "synchro: +${summary.added} ~${summary.updated} -${summary.removed} échecsMedia=${summary.failedMedia} enAttente=${mediaRetry.pendingIds().size}")
            links.lastSyncAt = System.currentTimeMillis()
            stateScope.launch { syncSharedState() }
            _state.value = CloudSyncState(
                syncing = false, lastSyncAt = links.lastSyncAt, devices = cfg.devices, selfId = cfg.selfId,
                pending = summary.pending, added = summary.added, updated = summary.updated, removed = summary.removed,
            )
            Result.Done
        } catch (e: TokenRejectedException) {
            // Le serveur ne connaît plus ce jeton : l'appareil a été révoqué (perdu, prêté, vendu). Les sources reçues du
            // compte cloud (adresses et identifiants de l'abonnement) ne doivent pas rester dessus ; les sources ajoutées
            // à la main sur l'appareil (jamais partagées) sont gardées.
            onRevoked()
            Result.NotPaired
        } catch (e: RateLimitedException) {
            _state.value = _state.value.copy(syncing = false, failed = true); Result.Failed
        } catch (t: Throwable) {
            com.ultratv.tv.nativeapp.RemoteLog.warn("cloud", "sync failed: ${t.javaClass.simpleName} ${t.message?.take(160)}")
            android.util.Log.w("UltraCloud", "sync failed", t)
            _state.value = _state.value.copy(syncing = false, failed = true); Result.Failed
        }
    }

    sealed interface Result { data object Done : Result; data object NotPaired : Result; data object Failed : Result }

    // ── État partagé : favoris, positions de reprise, derniers vus (par source du compte, profils par NOM) ──

    private val stateMutex = Mutex()

    /** Échange l'état partagé de chaque source liée. Ne lève jamais. */
    suspend fun syncSharedState() {
        if (!tokens.isPaired) return
        val base = workerBase() ?: return
        stateMutex.withLock {
            // Profils d'abord : les favoris et l'historique reçus sont rattachés au NOM du profil.
            var received = false
            runCatching { if (syncProfilesLocked(base)) received = true }
                .onFailure { android.util.Log.w("UltraCloud", "profiles failed: ${it.javaClass.simpleName}") }
            for (p in repo.observeAllProviders().first()) {
                val cid = links.cloudIdOf(p.id) ?: continue
                runCatching { if (syncStateOf(base, p.id, cid)) received = true }
                    .onFailure { android.util.Log.w("UltraCloud", "shared state failed: ${it.javaClass.simpleName}") }
            }
            // Changement venu d'un autre appareil : on reste en cadence rapide.
            if (received) cadence.noteChange()
        }
    }

    /** Profils partagés entre les appareils du compte (nom, couleur, profil Enfants ; jamais le PIN). */
    private suspend fun syncProfilesLocked(base: String): Boolean {
        val dao = db.profileDao()
        // Une fois par appareil : la langue choisie AVANT qu'elle appartienne au profil (réglage de l'appareil) devient celle
        // du profil courant, pour qu'elle suive sur les autres appareils.
        if (!profileLog.langAdopted()) {
            val cur = profileRepo.current.value
            val effective = prefs.flow.first().language
            if (cur != null && effective.isNotBlank() && effective != "system" &&
                dao.observePrefs(cur.id).first().none { it.key == com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.UI_LANGUAGE }) {
                dao.putPref(com.ultratv.tv.nativeapp.data.profile.ProfilePrefEntity(cur.id, com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.UI_LANGUAGE, effective))
                profileLog.touch(cur.name)
            }
            profileLog.setLangAdopted()
        }
        val all = dao.observeAll().first()
        val langs = all.mapNotNull { p -> dao.observePrefs(p.id).first().firstOrNull { it.key == com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.UI_LANGUAGE }?.value?.let { p.id to it } }.toMap()
        val srcs = all.mapNotNull { p -> profileRepo.sourcesOf(p.id)?.let { p.id to it } }.toMap()
        val screenTimes = all.mapNotNull { p -> dao.observePrefs(p.id).first().firstOrNull { it.key == com.ultratv.tv.nativeapp.data.profile.ProfilePrefs.SCREEN_TIME }?.value?.let { p.id to it } }.toMap()
        val local = com.ultratv.tv.nativeapp.data.profile.ProfileSyncLogic.local(all, profileLog.all(), langs, srcs, screenTimes)
        val body = com.ultratv.tv.nativeapp.data.profile.ProfileSyncLogic.toJson(local)
        // Contenu inchangé depuis le dernier envoi réussi : rien à pousser (échange de rafraîchissement toutes les 10 min).
        val print = SyncPushGate.print(body)
        if (!pushGate.shouldExchange("profiles", print, System.currentTimeMillis())) return false
        val raw = source.withToken(base) { t -> client.syncProfiles(base, t, body) } ?: return false
        pushGate.markSent("profiles", print, System.currentTimeMillis())
        val remote = com.ultratv.tv.nativeapp.data.profile.ProfileSyncLogic.parse(raw)
        val actions = com.ultratv.tv.nativeapp.data.profile.ProfileSyncLogic.plan(dao.observeAll().first(), profileLog.all(), remote, langs, srcs, screenTimes)
        if (actions.isNotEmpty()) with(profileRepo) { applySharedProfiles(dao, profileLog, actions) }
        return actions.isNotEmpty()
    }

    /** Échange l'état d'une source ; renvoie vrai si des changements venus d'un autre appareil ont été appliqués. */
    private suspend fun syncStateOf(base: String, pid: Long, cid: String): Boolean {
        val profiles = db.profileDao().observeAll().first().ifEmpty { listOf(com.ultratv.tv.nativeapp.data.profile.ProfileEntity(id = 1, name = "Principal", color = 0, initial = "P")) }
        val nameOf = SharedStateLogic.nameOf(profiles.map { it.id to it.name })
        val idOf = SharedStateLogic.idOf(profiles.map { it.id to it.name })
        val now = System.currentTimeMillis()
        // Favoris : état connu (dernier échange) mis à jour par l'état local (ajouts, retraits = tombes).
        val known = links.stateFavs(cid)?.let { SharedStateLogic.parseFavs(runCatching { org.json.JSONArray(it) }.getOrNull()) }.orEmpty().associateBy { it.key }
        val localFavs = db.favoriteDao().allForProvider(pid).mapNotNull { f -> nameOf[f.profileId]?.let { Triple(it, f.kind, f.remoteId) } }.toSet()
        val updated = SharedStateLogic.localFavorites(known, localFavs, now)
        // Historique : lignes modifiées depuis le dernier envoi.
        val since = links.stateHistSince(cid)
        val hist = db.watchHistoryDao().changedSince(pid, since).mapNotNull { h ->
            val pn = nameOf[h.profileId] ?: return@mapNotNull null
            SharedHist(pn, h.kind, h.remoteId, h.title, h.poster?.takeIf { it.startsWith("http") }, h.positionMs, h.durationMs, h.watchedAt, h.parentRemoteId)
        }
        val body = org.json.JSONObject()
            .put("fav", SharedStateLogic.favsToJson(updated.values))
            .put("hist", org.json.JSONArray().apply { hist.forEach { put(SharedStateLogic.histToJson(it)) } })
            .toString()
        // Contenu inchangé depuis le dernier envoi réussi : rien à pousser (échange de rafraîchissement toutes les 10 min).
        val print = SyncPushGate.print(body)
        if (!pushGate.shouldExchange("state:$cid", print, now)) return false
        val raw = source.withToken(base) { t -> client.syncState(base, t, cid, body) } ?: return false
        pushGate.markSent("state:$cid", print, System.currentTimeMillis())
        var received = false
        val res = org.json.JSONObject(raw)
        val remoteFavs = SharedStateLogic.parseFavs(res.optJSONArray("fav"))
        // Favoris distants plus récents : appliqués aux profils du même nom.
        for (e in SharedStateLogic.remoteFavChanges(updated, remoteFavs)) {
            val prof = idOf[e.p.lowercase()] ?: continue
            received = true
            if (e.on) db.favoriteDao().add(com.ultratv.tv.nativeapp.data.db.FavoriteEntity(pid, e.k, e.r, prof))
            else db.favoriteDao().remove(prof, pid, e.k, e.r)
        }
        links.setStateFavs(cid, SharedStateLogic.favsToJson((updated + remoteFavs.associateBy { it.key }).values).toString())
        // Reprises / derniers vus distants plus récents que la ligne locale.
        var maxAt = maxOf(since, hist.maxOfOrNull { it.at } ?: 0L)
        for (e in SharedStateLogic.parseHists(res.optJSONArray("hist"))) {
            val prof = idOf[e.p.lowercase()] ?: continue
            val local = db.watchHistoryDao().get(prof, pid, e.k, e.r)
            if (local != null && local.watchedAt >= e.at) continue
            received = true
            val catalog = when (e.k) {
                "LIVE" -> db.channelDao().byRemoteId(pid, e.r)?.let { SharedStateLogic.LocalItem(it.title, it.logo, it.streamUrl) }
                "MOVIE" -> db.movieDao().byRemoteId(pid, e.r)?.let { SharedStateLogic.LocalItem(it.title, it.poster, it.streamUrl) }
                "EPISODE" -> db.episodeDao().byRemoteId(pid, e.r)?.let { SharedStateLogic.LocalItem(it.title, it.image, it.streamUrl) }
                else -> null
            }
            val (title, poster, url) = SharedStateLogic.mergeHist(e, local?.let { SharedStateLogic.LocalRow(it.title, it.poster, it.streamUrl) }, catalog)
            db.watchHistoryDao().upsert(com.ultratv.tv.nativeapp.data.db.WatchHistoryEntity(
                providerId = pid, kind = e.k, remoteId = e.r, title = title,
                poster = poster, streamUrl = url, positionMs = e.pos, durationMs = e.dur, watchedAt = e.at,
                parentRemoteId = e.par ?: local?.parentRemoteId, profileId = prof,
            ))
            maxAt = maxOf(maxAt, e.at)
        }
        // Les lignes reçues ne doivent pas être renvoyées : le repère avance au plus récent vu.
        links.setStateHistSince(cid, maxAt)
        return received
    }

    private val stateScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO + com.ultratv.tv.nativeapp.BackgroundTasks.handler("cloudState"))
    @Volatile private var watchingState = false

    /**
     * Au démarrage : échange 60 s après chaque changement local de favoris ou d'historique, puis une synchro périodique
     * adaptative tant que l'appli est au premier plan (2 min pendant 10 min après un changement, sinon 10 min).
     */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun watchSharedState() {
        if (watchingState) return
        watchingState = true
        // Changement de profil : synchro aussitôt (catégories, langue et réglages du profil réglés sur un autre appareil).
        stateScope.launch {
            profileRepo.currentId.drop(1).collect { runCatching { sync() }; syncSharedState() }
        }
        stateScope.launch {
            // 60 s de calme : pendant une lecture la position est enregistrée toutes les 30 s, on n'envoie qu'après.
            kotlinx.coroutines.flow.merge(db.favoriteDao().observeAll().map { 0L }, db.watchHistoryDao().observeLatestAt().map { it ?: 0L }, db.profileDao().observeAll().map { 1L })
                .onEach { cadence.noteChange() } // changement local : cadence rapide pendant 10 min
                .debounce(60_000).collect { syncSharedState() }
        }
        // Changements venus des autres appareils (Mac, autre box) : toutes les 2 min (réponse 304 légère si rien n'a changé), seulement quand l'appli est affichée (box en veille :
        // plus de requête réseau toutes les 10 min ; le travail périodique de 6 h et le retour sur l'appli suffisent).
        // Tic toutes les 30 s (sans réseau) : la synchro part quand le délai de la cadence adaptative est écoulé.
        stateScope.launch {
            while (true) {
                kotlinx.coroutines.delay(30_000L)
                if (com.ultratv.tv.nativeapp.ui.common.AppForeground.visible && cadence.periodicDue(System.currentTimeMillis(), lastForegroundCheck)) runCatching { syncOnForeground() }
            }
        }
    }

    private val prefsScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO + com.ultratv.tv.nativeapp.BackgroundTasks.handler("cloudPrefs"))
    @Volatile private var watching = false

    /** À appeler une fois au démarrage : publie (anti-rebond 1,5 s) les changements faits par l'utilisateur. */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun watchDisplayPrefs() {
        if (watching) return
        watching = true
        // Fin d'une synchro de catalogue : applique les réglages reçus qui attendaient des catégories.
        prefsScope.launch {
            statusBus.status.map { it != null }.distinctUntilChanged().collect { running ->
                if (running) return@collect
                val pendingIds = links.pendingPrefsIds().toSet()
                for (cid in pendingIds) runCatching {
                    val localId = links.localIdOf(cid) ?: run { links.setPendingPrefs(cid, null); null } ?: return@runCatching
                    val remote = DisplayPrefs.parse(org.json.JSONObject(links.pendingPrefs(cid) ?: return@runCatching)) ?: return@runCatching
                    if (remote.updatedAt > links.prefsAt(cid)) applyRemote(localId, cid, remote, isActive = repo.firstActiveId() == localId)
                    else links.setPendingPrefs(cid, null)
                }
                // Réconciliation : un état local qui diffère de la dernière version échangée (changement jamais publié,
                // catégories arrivées après coup…) est publié. Sans cela, la TV et le Mac divergeaient en silence.
                for (p in repo.observeAllProviders().first()) {
                    val cid = links.cloudIdOf(p.id) ?: continue
                    if (cid in links.pendingPrefsIds() || links.prefsAt(cid) <= 0L) continue
                    publishPrefs(p.id)
                }
            }
        }
        prefsScope.launch {
            DisplayPrefsEvents.changes.onEach { cadence.noteChange() }.debounce(1_500).collect { pid ->
                val id = if (pid == DisplayPrefsEvents.ACTIVE) repo.firstActiveId() else pid
                if (id != null) publishPrefs(id)
            }
        }
    }

    // ── Réglages d'affichage partagés (langues + catégories désactivées) ──────────────────────────────

    /** État local d'une source, au format du protocole. */
    private suspend fun localPrefs(localId: Long): LocalDisplayPrefs {
        val p = prefs.flow.first()
        val selected = p.languages.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }.toSet()
        val dao = db.categoryDao()
        val disabled = DisplayPrefs.KINDS.keys.associateWith { k -> dao.disabledIds(localId, k).toSet() }
        val names = db.profileDao().observeAll().first().associate { it.id to it.name.trim() }
        val chOrder = db.channelOrderDao().allForProvider(localId).groupBy { it.profileId to it.scope }
            .mapNotNull { (key, rows) -> names[key.first]?.let { n -> ChannelOrderShare(n, key.second, rows.sortedBy { it.position }.map { it.remoteId }) } }
        val wire = DisplayPrefs.KINDS
        val pHidden = profileCats.hiddenByProfile(localId).flatMap { (prof, byKind) ->
            val n = names[prof] ?: return@flatMap emptyList()
            byKind.mapNotNull { (k, ids) -> wire[k]?.let { ProfileHiddenShare(n, it, ids.sorted()) } }
        }
        // Chaînes masquées par profil : seulement les choix PROPRES de chaque profil (les unanimes sont dans `hidden`).
        val pHiddenCh = names.mapNotNull { (id, n) -> categories.hiddenOnlyBy(id, localId).takeIf { it.isNotEmpty() }?.let { ProfileChannelsShare(n, it) } }
        // Ordre des catégories par profil ; le champ historique `order` (appareils anciens) = ordre du PREMIER profil, jamais
        // celui du profil affiché : sinon changer de profil republierait un autre ordre à chaque fois.
        val orders = db.profileViewDao().ordersOfProvider(localId)
        val pOrder = orders.groupBy { it.profileId to it.kind }.mapNotNull { (key, rows) ->
            val n = names[key.first] ?: return@mapNotNull null
            wire[key.second]?.let { ProfileHiddenShare(n, it, rows.sortedBy { r -> r.position }.map { r -> r.remoteId }) }
        }
        val firstId = names.keys.minOrNull()
        val legacyOrder = DisplayPrefs.KINDS.keys.associateWith { k -> orders.filter { it.profileId == firstId && it.kind == k }.sortedBy { it.position }.map { it.remoteId } }
        // Favorites : publiées seulement si l'état est établi sur cet appareil (reçu du cloud ou modifié ici) ; sinon null = rien envoyé.
        val fav = if (favCats.isKnown(localId)) DisplayPrefs.KINDS.entries.associate { (k, w) -> w to favCats.ids(localId, k).toList() } else null
        return LocalDisplayPrefs(selected, p.includeMulti, p.includeUnknownLang, disabled, legacyOrder, categories.hiddenOf(localId), chOrder, pHidden, pHiddenCh, pOrder, fav)
    }

    /** Applique les réglages cloud plus récents que ceux déjà appliqués/publiés (source par source). */
    private suspend fun applyPrefs(cfg: CloudConfig) {
        if (!prefs.flow.first().syncDisplayPrefs) return
        val active = repo.firstActiveId()
        for (c in cfg.providers) {
            val remote = c.prefs ?: continue
            val localId = links.localIdOf(c.id) ?: continue
            if (remote.updatedAt <= links.prefsAt(c.id)) continue
            applyRemote(localId, c.id, remote, isActive = localId == active)
        }
    }

    private suspend fun applyRemote(localId: Long, cloudId: String, remote: CloudPrefs, isActive: Boolean) {
        val dao = db.categoryDao()
        // Catégories favorites (seulement si transmises ; indépendantes du catalogue : de simples identifiants, appliquées tout de suite).
        remote.favCats?.let { favCats.replaceFromCloud(localId, it, DisplayPrefs.KINDS) }
        // Catalogue pas encore chargé (appairage tout neuf) : on garde ces réglages et on les applique à la fin de la synchro.
        if (DisplayPrefs.KINDS.keys.all { dao.remoteIds(localId, it).isEmpty() }) {
            links.setPendingPrefs(cloudId, DisplayPrefs.toJson(remote))
            // Les langues, elles, valent tout de suite : la première synchro ne charge pas les langues masquées.
            if (isActive) DisplayPrefs.langsFromCloud(remote.langs).let { (sel, multi, unknown) -> languages.change(sel, multi, unknown) }
            return
        }
        links.setPendingPrefs(cloudId, null)
        // Langues d'abord (réglage du profil, appliqué pour la source affichée) : les listes de catégories désactivées reçues,
        // plus précises, passent ensuite par-dessus.
        if (isActive) {
            val (sel, multi, unknown) = DisplayPrefs.langsFromCloud(remote.langs)
            // Même chemin que l'écran Langues : une langue masquée est purgée, une langue réactivée relance la synchro de la source.
            languages.change(sel, multi, unknown)
        }
        var incomplete = false
        // Même chemin que l'écran Catégories : désactiver retire le contenu, réactiver recharge ces catégories.
        for ((kind, key) in DisplayPrefs.KINDS) {
            val off = remote.disabled[key].orEmpty().toSet()
            val all = dao.remoteIds(localId, kind)
            // Type pas encore chargé (séries après le direct…) : ces réglages restent EN ATTENTE pour lui, sinon ses
            // catégories arrivaient ensuite toutes actives alors que le réglage était marqué « appliqué ».
            if (all.isEmpty()) { if (off.isNotEmpty()) incomplete = true; continue }
            val wasOff = dao.disabledIds(localId, kind).toSet()
            categories.setEnabled(localId, kind, all.filter { it in off && it !in wasOff }, false)
            categories.setEnabled(localId, kind, all.filter { it !in off && it in wasOff }, true)
        }
        // Ordre des catégories (seulement s'il a été transmis) : les catégories connues reprennent l'ordre reçu, les
        // autres (absentes de l'appareil qui l'a envoyé) gardent leur place relative, à la suite.
        if (remote.pOrder != null) {
            // Ordre PAR PROFIL (profils rattachés par NOM) ; un profil absent de la liste, ou sans ordre pour un type = ordre du fournisseur.
            val profs = db.profileDao().observeAll().first()
            val byProfile = remote.pOrder.groupBy { it.p.trim().lowercase() }
            val back = DisplayPrefs.KINDS.entries.associate { (k, w) -> w to k }
            for (pr in profs) {
                val entries = byProfile[pr.name.trim().lowercase()].orEmpty().mapNotNull { e -> back[e.k]?.let { it to e.ids } }.toMap()
                for (kind in DisplayPrefs.KINDS.keys) {
                    val known = dao.remoteIds(localId, kind).toSet()
                    val wanted = entries[kind].orEmpty().filter { it in known }.distinct()
                    profileSwitcher.saveOrderFor(pr.id, localId, kind, wanted)
                }
            }
            profileSwitcher.projectCategoryOrder(profileRepo.currentIdNow)
        } else remote.order?.let { ord ->
            // Appareil ancien : un seul ordre pour tous. Appliqué à chaque profil.
            val profs = db.profileDao().observeAll().first()
            for ((kind, key) in DisplayPrefs.KINDS) {
                val wanted = ord[key].orEmpty()
                if (wanted.isEmpty()) continue
                val cur = dao.orderedIds(localId, kind)
                if (cur.isEmpty()) continue
                val known = cur.toSet()
                val next = (wanted.filter { it in known } + cur.filter { it !in wanted.toSet() }).distinct()
                if (next != cur) {
                    categories.saveOrder(localId, kind, next)
                    for (pr in profs) if (pr.id != profileRepo.currentIdNow) profileSwitcher.saveOrderFor(pr.id, localId, kind, next)
                }
            }
        }
        // Chaînes masquées (seulement si transmises) : masquer les nouvelles, réafficher celles qui ne le sont plus.
        if (remote.hidden != null || remote.pHiddenCh != null) {
            val profs = db.profileDao().observeAll().first()
            val localByName = HashMap<String, Set<String>>(); val infos = HashMap<String, com.ultratv.tv.nativeapp.data.prefs.HiddenChannel>()
            for (pr in profs) categories.hiddenOfProfile(pr.id, localId).also { l -> l.forEach { infos.putIfAbsent(it.id, it) } }.let { localByName[pr.name.trim().lowercase()] = it.mapTo(HashSet()) { h -> h.id } }
            val remoteAll = (remote.hidden ?: categories.hiddenOf(localId)).onEach { infos[it.id] = it }.map { it.id }.toSet()
            val partial = remote.pHiddenCh?.groupBy({ it.p.trim().lowercase() }, { it.ch.onEach { h -> infos[h.id] = h }.map { h -> h.id } })?.mapValues { (_, l) -> l.flatten().toSet() }
            val merged = ChannelHidingRules.mergeRemote(localByName, remoteAll, partial)
            for (pr in profs) {
                val want = merged[pr.name.trim().lowercase()] ?: continue
                if (want == localByName[pr.name.trim().lowercase()]) continue
                categories.replaceHiddenFor(pr.id, localId, want.map { infos[it] ?: com.ultratv.tv.nativeapp.data.prefs.HiddenChannel(it, null, "") })
            }
            categories.reconcileHidden(localId)
        }
        // Catégories masquées par profil (seulement si transmises) : profils rattachés par NOM.
        remote.pHidden?.let { want ->
            val ids = db.profileDao().observeAll().first().associate { it.name.trim().lowercase() to it.id }
            val back = DisplayPrefs.KINDS.entries.associate { (k, w) -> w to k }
            val byProfile = want.groupBy { it.p.trim().lowercase() }
            for ((name, pid) in ids) {
                val entries = byProfile[name].orEmpty()
                profileCats.replaceHidden(pid, localId, entries.mapNotNull { e -> back[e.k]?.let { it to e.ids } }.groupBy({ it.first }, { it.second }).mapValues { (_, l) -> l.flatten() })
            }
        }
        // Ordre personnel des chaînes (seulement s'il a été transmis) : profils rattachés par NOM ; listes absentes = ordre naturel.
        remote.chOrder?.let { want ->
            val ids = db.profileDao().observeAll().first().associate { it.name.trim().lowercase() to it.id }
            val od = db.channelOrderDao()
            val have = od.allForProvider(localId).groupBy { it.profileId to it.scope }
            val wanted = want.mapNotNull { c -> ids[c.p.trim().lowercase()]?.let { pid -> (pid to c.s) to c.k } }.toMap()
            for ((key, _) in have) if (key !in wanted) od.clear(key.first, localId, key.second)
            for ((key, keys) in wanted) {
                val cur = have[key]?.sortedBy { it.position }?.map { it.remoteId }
                if (cur == keys) continue
                od.clear(key.first, localId, key.second)
                od.upsertAll(keys.mapIndexed { i, k -> com.ultratv.tv.nativeapp.data.db.ChannelOrderEntity(key.first, localId, key.second, k, i + 1) })
            }
        }
        if (incomplete) { links.setPendingPrefs(cloudId, DisplayPrefs.toJson(remote)); return }
        links.setPrefs(cloudId, remote.updatedAt, DisplayPrefs.fingerprint(DisplayPrefs.toCloud(localPrefs(localId), 0)))
    }

    /**
     * Publie les réglages de la source affichée s'ils ont changé depuis la dernière version appliquée/publiée.
     * Appelé (avec anti-rebond) quand les catégories ou les langues changent. Ne lève jamais.
     */
    suspend fun publishPrefs(localId: Long) {
        runCatching {
            if (!tokens.isPaired || !prefs.flow.first().syncDisplayPrefs) return
            val cloudId = links.cloudIdOf(localId) ?: return
            val now = System.currentTimeMillis()
            val local = DisplayPrefs.toCloud(localPrefs(localId), now)
            val print = DisplayPrefs.fingerprint(local)
            if (print == links.prefsPrint(cloudId) || DisplayPrefs.tooLarge(local)) return
            val base = workerBase() ?: return
            val winner = source.withToken(base) { t -> client.putPrefs(base, t, cloudId, DisplayPrefs.toJson(local)) }
            if (winner == null) links.setPrefs(cloudId, now, print)
            else applyRemote(localId, cloudId, winner, isActive = repo.firstActiveId() == localId)
        }
    }

    private data class Summary(val added: Int, val updated: Int, val removed: Int, val pending: List<PendingRemoval>, val failedMedia: Int = 0)

    private suspend fun apply(cfg: CloudConfig): Summary {
        val locals = repo.observeAllProviders().first()
        // Serveurs à jeton (Jellyfin, Emby, Plex) : seulement ceux reçus du site (liés) ; ceux ajoutés sur l'appareil
        // ne sont jamais rapprochés ni supprimés par la synchro.
        val localModels = locals.filter { it.kind in SUPPORTED_KINDS }.map { localModel(it) }
            .filter { it.kind !in TOKEN_KINDS || it.cloudId != null || it.kind == "PLEX" }  // Plex local : rapprochable (même machine), jamais supprimé
        val dependents = localModels.filter { it.cloudId != null }.associate { it.localId to (db.favoriteDao().countForProvider(it.localId) + db.recordingDao().countForProvider(it.localId)) }
        val applied = cfg.providers.mapNotNull { c -> links.appliedName(c.id)?.let { c.id to it } }.toMap() +
            localModels.mapNotNull { l -> l.cloudId?.let { id -> links.appliedName(id)?.let { id to it } } }.toMap()
        var added = 0; var updated = 0; var removed = 0
        val pending = mutableListOf<PendingRemoval>()
        val failed = mutableListOf<CloudProvider>()
        val deviceCount = cfg.devices.size
        val plan = CloudSyncLogic.plan(localModels, cfg.providers, dependents, applied)
        val dups = CloudSyncLogic.duplicateCloudIds(cfg.providers, localModels.mapNotNull { it.cloudId }.toSet())
        if (dups.isNotEmpty()) com.ultratv.tv.nativeapp.UtvLog.w(com.ultratv.tv.nativeapp.UtvLog.CLOUD, "doublons cloud ignorés (même serveur Plex): ${dups.joinToString(",")} — à supprimer sur le tableau de bord")
        com.ultratv.tv.nativeapp.UtvLog.i(com.ultratv.tv.nativeapp.UtvLog.CLOUD, "plan: cloud=${cfg.providers.size} locaux=${localModels.size} actions=" +
            plan.joinToString(",") { a -> when (a) { is SyncAction.Add -> "Add:${a.cloud.kind}"; is SyncAction.Link -> "Link:${a.cloud.kind}"; is SyncAction.Update -> "Update:${a.cloud.kind}"; is SyncAction.Remove -> "Remove" } }.ifEmpty { "aucune" })
        for (a in plan) when (a) {
            is SyncAction.Add -> {
                val id = when (a.cloud.kind) {
                    "XTREAM" -> repo.addXtream(a.cloud.name, a.cloud.url, a.cloud.username, a.cloud.password)
                    // MAC invalide reçue du cloud : la source est ignorée (aucune action sur les autres).
                    "STALKER" -> runCatching { repo.addStalker(a.cloud.name, a.cloud.url, a.cloud.mac, a.cloud.username, a.cloud.password) }.getOrNull() ?: continue
                    // Serveurs multimédias ajoutés sur le site : l'appareil s'y connecte lui-même. Serveur injoignable ou
                    // refus : ignoré pour cette fois, nouvel essai à la prochaine synchro (rien n'est lié).
                    "JELLYFIN", "EMBY" -> mediaAdd(a.cloud, failed) { repo.addMediaServer(a.cloud.kind, a.cloud.name, a.cloud.url, a.cloud.username, a.cloud.password, a.cloud.apiKey) } ?: continue
                    "NAS" -> mediaAdd(a.cloud, failed) { repo.addNas(a.cloud.name, a.cloud.url, a.cloud.username, a.cloud.password) } ?: continue
                    // Plex : champs manquants (machine ou jeton vides) ou serveur injoignable = échec SIGNALÉ (jamais silencieux).
                    "PLEX" -> mediaAdd(a.cloud, failed) { repo.addPlexServer(CloudSyncLogic.plexServerOf(a.cloud) ?: throw java.io.IOException("plex: incomplete")) } ?: continue
                    "M3U" -> repo.addM3u(a.cloud.name, a.cloud.url)
                    else -> continue
                }
                links.link(id, a.cloud.id, a.cloud.name, a.cloud.sharedWith(deviceCount))
                if (repo.firstActive() == null) repo.setDefault(id)
                // Une source ajoutée sur le site doit rester visible pour le profil courant (sinon elle serait filtrée par son nom).
                if (a.cloud.kind in TOKEN_KINDS || a.cloud.kind == "NAS") runCatching { profileSources.get().ensureVisible(id) }
                // Appairage depuis l'assistant : une source Xtream attend l'étape Langues (sinon une
                // box modeste synchronisait d'emblée tout le catalogue — 50 000 chaînes, 180 000 films).
                if (!(CloudOnboarding.deferXtreamSync && a.cloud.kind == "XTREAM")) sync.request(id, force = true)
                added++
            }
            is SyncAction.Link -> links.link(a.localId, a.cloud.id, a.cloud.name, a.cloud.sharedWith(deviceCount))
            is SyncAction.Update -> if (a.cloud.kind in TOKEN_KINDS) {
                // Jeton de session local conservé : seul le nom suit le site.
                if (a.renameLocal) repo.renameProvider(a.localId, a.cloud.name)
                links.link(a.localId, a.cloud.id, a.cloud.name, a.cloud.sharedWith(deviceCount))
            } else {
                // Locale encore en M3U « get.php » face à sa version cloud normalisée en Xtream : on la convertit d'abord.
                if (a.cloud.kind == "XTREAM" && repo.canConvertToXtream(a.localId)) repo.convertToXtream(a.localId)
                if (a.cloud.kind == "STALKER") {
                    val mac = com.ultratv.tv.nativeapp.data.stalker.StalkerMac.normalize(a.cloud.mac) ?: continue
                    repo.updateFromCloud(a.localId, if (a.renameLocal) a.cloud.name else null, a.cloud.url, mac, com.ultratv.tv.nativeapp.data.stalker.StalkerCreds.pack(a.cloud.username, a.cloud.password))
                } else repo.updateFromCloud(a.localId, if (a.renameLocal) a.cloud.name else null, a.cloud.url, a.cloud.username, a.cloud.password)
                val keepName = if (a.renameLocal) a.cloud.name else (links.appliedName(a.cloud.id) ?: a.cloud.name)
                links.link(a.localId, a.cloud.id, keepName, a.cloud.sharedWith(deviceCount))
                sync.request(a.localId, force = true)
                updated++
            }
            is SyncAction.Remove ->
                if (a.needsConfirm) pending += PendingRemoval(a.localId, a.name, a.dependents)
                else { removeLocal(a.localId); removed++ }
        }
        // Partage affiché : mis à jour pour les sources liées déjà à jour (nombre d'appareils et liste des destinataires).
        cfg.providers.forEach { c ->
            links.localIdOf(c.id)?.let { lid ->
                links.link(lid, c.id, links.appliedName(c.id) ?: c.name, c.sharedWith(deviceCount))
                links.setAssign(c.id, c.assign)
            }
        }
        runCatching { applyPrefs(cfg) }
        notifyMediaFailures(failed)
        return Summary(added, updated, removed, pending, failed.size)
    }

    /** Ids cloud des échecs déjà annoncés : un message par source et par lancement, pas un toast à chaque synchro. */
    private val announcedFailures = HashSet<String>()

    /**
     * Ajoute une source multimédia reçue du site ; null (et source notée en échec) si le serveur est injoignable, refuse ou
     * si la configuration est incomplète. Nouvel essai à la prochaine synchro (l'ETag n'est pas retenu, voir [sync]).
     */
    private suspend inline fun mediaAdd(c: CloudProvider, failed: MutableList<CloudProvider>, add: () -> Long): Long? {
        val now = System.currentTimeMillis()
        // Serveur injoignable récemment : pas de nouvel essai (ni attente réseau) avant la fin de son délai.
        if (!mediaRetry.allowed(c.id, now)) return null
        return try { add().also { mediaRetry.succeeded(c.id); com.ultratv.tv.nativeapp.UtvLog.i(com.ultratv.tv.nativeapp.UtvLog.CLOUD, "ajout ${c.kind} '${c.name}': ok") } }
        catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (t: Throwable) {
            failed += c; mediaRetry.failed(c.id, now)
            failureReasons[c.id] = MediaFailure.reason(t, c.url, MediaFailure.deviceIpv4())
            com.ultratv.tv.nativeapp.UtvLog.w(com.ultratv.tv.nativeapp.UtvLog.CLOUD, "ajout ${c.kind} '${c.name}' échoué: ${com.ultratv.tv.nativeapp.UtvLog.why(t)} (nouvel essai plus tard, délai croissant)"); null
        }
    }

    /** Serveurs multimédias injoignables : délais croissants entre les essais (voir [MediaRetry]). */
    private val mediaRetry = MediaRetry()

    /** Cause du dernier échec de chaque serveur du compte (message affiché). */
    private val failureReasons = HashMap<String, MediaFailure.Reason>()

    /** Un message par serveur et par lancement : la cause précise (autre réseau, pas de réponse, identifiants…) et le prochain essai. */
    private suspend fun notifyMediaFailures(failed: List<CloudProvider>) {
        val fresh = failed.filter { announcedFailures.add(it.id) }
        if (fresh.isEmpty()) return
        val lang = com.ultratv.tv.nativeapp.i18n.AppLang.fromCode(runCatching { prefs.flow.first().language }.getOrDefault(""))
        val now = System.currentTimeMillis()
        val text = fresh.joinToString("\n") { c ->
            com.ultratv.tv.nativeapp.i18n.cloudMediaErrorText(lang, failureReasons[c.id] ?: MediaFailure.Reason.OTHER,
                c.name.ifBlank { c.kind }, MediaFailure.hostOf(c.url), mediaRetry.minutesLeft(c.id, now))
        }
        com.ultratv.tv.nativeapp.ui.common.Toaster.err(text)
    }

    /** Source locale vue par la fusion ; portail Stalker : MAC à part, identifiant et mot de passe du portail dépaquetés. */
    private suspend fun localModel(p: com.ultratv.tv.nativeapp.data.db.ProviderEntity): LocalProvider {
        if (p.kind != "STALKER") return LocalProvider(p.id, p.kind, p.name, p.baseUrl, p.username, p.password, "", links.cloudIdOf(p.id))
        val (login, pass) = com.ultratv.tv.nativeapp.data.stalker.StalkerCreds.unpack(p.password)
        return LocalProvider(p.id, p.kind, p.name, p.baseUrl, login, pass, p.username, links.cloudIdOf(p.id))
    }

    private suspend fun removeLocal(localId: Long) {
        val wasDefault = repo.byId(localId)?.active == true
        repo.delete(localId)
        links.unlink(localId)
        if (wasDefault) repo.observeProviders().first().firstOrNull()?.let { repo.setDefault(it.id) }
    }

    /** L'utilisateur a confirmé le retrait de sources dont dépendent des données locales. */
    suspend fun confirmRemovals(ids: Set<Long>) = mutex.withLock {
        val pending = _state.value.pending
        pending.filter { it.localId in ids }.forEach { removeLocal(it.localId) }
        _state.value = _state.value.copy(pending = pending.filter { it.localId !in ids })
    }

    /** Garde la source localement : elle devient locale (le lien est rompu, elle n'est plus synchronisée). */
    suspend fun keepLocal(ids: Set<Long>) = mutex.withLock {
        ids.forEach { links.unlink(it) }
        _state.value = _state.value.copy(pending = _state.value.pending.filter { it.localId !in ids })
    }

    /**
     * Partage une source LOCALE (« Envoyer vers le cloud » / « Partager cette source »). [shareWith] : null = tous les appareils,
     * sinon la liste d'identifiants (l'appareil courant est toujours inclus par le Worker). Rien n'est envoyé sans cet appel.
     */
    suspend fun share(localId: Long, shareWith: List<String>?): Boolean = mutex.withLock {
        val base = workerBase() ?: return false
        val p = repo.byId(localId) ?: return false
        if (p.kind != "XTREAM" && p.kind != "M3U" && p.kind != "STALKER") return false
        val local = localModel(p)
        return try {
            val known = local.cloudId
            val n = shareWith?.let { (it + listOfNotNull(links.selfId())).toSet().size } ?: _state.value.deviceCount
            // Source déjà liée : seule l'affectation change (route dédiée, identifiants et marquage revendeur conservés).
            val assigned = known != null && source.withToken(base) { t -> client.assign(base, t, known, shareWith?.let { (it + listOfNotNull(links.selfId())).distinct() }) }
            if (assigned) {
                links.link(localId, known!!, links.appliedName(known) ?: p.name, n)
                links.setAssign(known, shareWith?.let { (it + listOfNotNull(links.selfId())).distinct() })
            } else {
                val resp = source.withToken(base) { t -> client.put(base, t, CloudSyncLogic.uploadBody(local, shareWith, local.cloudId)) }
                val cid = JSONObject(resp).getJSONObject("provider").getString("id")
                links.link(localId, cid, p.name, n)
                links.setAssign(cid, shareWith?.let { (it + listOfNotNull(links.selfId())).distinct() })
            }
            links.resetVersion()
            true
        } catch (t: Throwable) { false }
    }

    /** Appareils destinataires d'une source liée (null = tous les appareils, ou source non liée). */
    fun assignOf(localId: Long): List<String>? = links.cloudIdOf(localId)?.let { links.assignOf(it) }

    /** Envoie au compte les suppressions locales en attente ; true si au moins une est passée. Les échecs restent en attente. */
    private suspend fun flushPendingDeletes(base: String): Boolean {
        val ids = links.pendingDeletes()
        if (ids.isEmpty()) return false
        val left = mutableSetOf<String>()
        for (id in ids) {
            try { source.withToken(base) { t -> client.delete(base, t, id, everywhere = true) } }
            catch (e: TokenRejectedException) { throw e }
            catch (e: Throwable) { left += id }
        }
        links.setPendingDeletes(left)
        return left.size != ids.size
    }

    /**
     * Supprime une source de CET appareil et propage la suppression : le compte la retire, les autres appareils aussi à
     * leur prochaine synchro. Hors ligne : mémorisée et renvoyée plus tard (la source n'est pas recréée entre-temps).
     */
    suspend fun deleteSource(localId: Long): Unit = mutex.withLock {
        val cid = links.cloudIdOf(localId)
        removeLocal(localId)
        if (cid == null || !tokens.isPaired) return@withLock
        links.setPendingDeletes(links.pendingDeletes() + cid)
        val base = workerBase() ?: return@withLock
        runCatching { if (flushPendingDeletes(base)) links.resetVersion() }
    }

    /**
     * Source liée MODIFIÉE sur cet appareil (Réglages › Sources › Modifier) : nouvelle adresse et nouveaux identifiants
     * envoyés au compte, même identifiant cloud et mêmes destinataires. Sans cet envoi, la synchro cloud suivante
     * (le cloud gagne pour l'accès) remettait l'ancienne adresse. Source non liée : rien n'est envoyé.
     */
    suspend fun pushEdited(localId: Long): Boolean = mutex.withLock {
        val base = workerBase() ?: return false
        val cid = links.cloudIdOf(localId) ?: return false
        val p = repo.byId(localId) ?: return false
        if (p.kind != "XTREAM" && p.kind != "M3U" && p.kind != "STALKER") return false
        return try {
            source.withToken(base) { t -> client.put(base, t, CloudSyncLogic.uploadBody(localModel(p), links.assignOf(cid), cid)) }
            links.link(localId, cid, p.name, links.sharedWith(cid))
            links.resetVersion()
            true
        } catch (t: Throwable) { false }
    }

    /** Retire cet appareil de la source cloud (la source locale reste, redevient privée). */
    suspend fun stopSharing(localId: Long): Boolean = mutex.withLock {
        val base = workerBase() ?: return false
        val cid = links.cloudIdOf(localId) ?: return true
        return try {
            source.withToken(base) { t -> client.delete(base, t, cid) }
            links.unlink(localId); links.resetVersion(); true
        } catch (t: Throwable) { false }
    }

    suspend fun renameThisDevice(name: String): Boolean = mutex.withLock {
        val base = workerBase() ?: return false
        return try {
            source.withToken(base) { t -> client.renameSelf(base, t, name.trim()) }
            links.resetVersion(); true
        } catch (t: Throwable) { false }
    }

    private suspend fun hasCloudLinkedSources(): Boolean =
        runCatching { repo.observeAllProviders().first().any { links.cloudIdOf(it.id) != null } }.getOrDefault(false)

    private suspend fun onRevoked() {
        val linked = repo.observeAllProviders().first().filter { links.cloudIdOf(it.id) != null }.map { it.id }
        linked.forEach { runCatching { removeLocal(it) } }
        tokens.clear()
        links.clearAll()
        pushGate.reset()
        _state.value = CloudSyncState(revoked = true, removed = linked.size)
        CloudRevoked.flag.value = true
        com.ultratv.tv.nativeapp.RemoteLog.warn("cloud", "device revoked: ${linked.size} cloud source(s) removed")
    }

    /** Vérification au retour au premier plan : au plus une par minute (révocation vue sans attendre 6 h). */
    @Volatile private var lastForegroundCheck = 0L
    suspend fun syncOnForeground() {
        val now = System.currentTimeMillis()
        if (!cadence.foregroundDue(now, lastForegroundCheck)) return
        lastForegroundCheck = now
        sync()
    }

    /** À appeler après un dé-appairage ou un changement de Worker : les liens ne valent plus rien. */
    fun forget() { links.clearAll(); pushGate.reset(); _state.value = CloudSyncState() }
}

/** Révocation constatée pendant ce lancement : l'interface affiche le message une fois. */
object CloudRevoked { val flag = kotlinx.coroutines.flow.MutableStateFlow(false) }

/** Drapeau posé par l'assistant de première source pendant l'appairage cloud. */
object CloudOnboarding {
    @Volatile var deferXtreamSync: Boolean = false
}

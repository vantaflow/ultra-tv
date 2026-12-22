// Client du Worker de configuration cloud (même protocole que CloudPairingClient.kt sur Android) :
//   POST /api/pair/start   {label}                  -> {code, pollSecret, expiresIn, interval}
//   POST /api/pair/poll    {code, pollSecret}       -> 202 en attente · 404/410 expiré · 200 {token, deviceId}
//   GET  /api/config       Bearer (If-None-Match)   -> {version, devices, providers[]} · 304 · 401 jeton révoqué
//   POST /api/device/rotate Bearer                  -> {token, deviceId}
//   POST /api/device/providers Bearer               -> ajoute / met à jour un fournisseur du compte
//   DELETE /api/device/providers/:id Bearer
//   PATCH /api/device {name} Bearer                  -> renomme l'appareil courant
//   POST /api/device/trakt/scrobble Bearer           -> {linked:false} · {linked:true, matched, ok}
//   GET  /api/device/trakt/library?lang= Bearer       -> {linked:false} · {linked:true, updatedAt, watchlist, recommendations, watched, ratings, lists, playback}
//   POST /api/device/trakt/{watchlist|history|rating} Bearer -> {linked:false} · {linked:true, matched, ok}
// HTTPS obligatoire, aucune redirection suivie (un 30x vers http:// ferait fuiter le jeton).
// Dans Electron, les requêtes sont faites par le processus principal (`window.ultratv.cloudRequest`).

import { bridge } from "@/net/transport";
import { BackupBreaker, backupAccepted, backupEligible, isOutageStatus, toBackupUrl } from "./backup";

export const PRIMARY_HOST = "tv.weedy.dpdns.org";
/** Ancienne adresse, fournie au build (secret LEGACY_WORKER_HOST, voir vite.config.ts). */
export const LEGACY_HOST = String(import.meta.env.VITE_LEGACY_WORKER_HOST);
export const DEFAULT_WORKER = `https://${PRIMARY_HOST}`;
const LEGACY_WORKER = `https://${LEGACY_HOST}`;

/** Adresse effective : vide ou ancien défaut (workers.dev) = nouveau défaut ; une adresse choisie par l'utilisateur est conservée. */
export function resolveWorker(saved: string | null | undefined): string {
  const s = (saved ?? "").trim().replace(/\/+$/, "");
  return !s || s.toLowerCase() === LEGACY_WORKER ? DEFAULT_WORKER : s;
}

/** Hôte de repli d'un hôte du Worker (domaine <-> workers.dev), sinon null. */
export function alternateHost(host: string): string | null {
  const h = host.toLowerCase();
  return h === PRIMARY_HOST ? LEGACY_HOST : h === LEGACY_HOST ? PRIMARY_HOST : null;
}

/** Dernier hôte qui a répondu (mémoire du processus). */
let lastWorkingHost: string | null = null;
const breaker = new BackupBreaker();
export function resetFallbackMemory() { lastWorkingHost = null; breaker.reset(); }

function withHost(url: string, host: string): string {
  try { const u = new URL(url); u.host = host; return u.toString(); } catch { return url; }
}

/**
 * Repli automatique : sur panne réseau uniquement (exception, pas un code HTTP), la requête est rejouée une fois
 * sur l'autre hôte du Worker ; l'hôte qui répond est retenu pour les appels suivants.
 */
export function withFallback(inner: (req: HttpRequest) => Promise<HttpResult>): (req: HttpRequest) => Promise<HttpResult> {
  const hosts = withHostFallback(inner);
  return async (req) => {
    let host: string;
    try { host = new URL(req.url).host; } catch { return inner(req); }
    // Adresse de Worker choisie par l'utilisateur : pas de secours (le jeton ne part jamais ailleurs).
    if (!alternateHost(host) || !backupEligible(req.method, req.url)) return hosts(req);
    return withBackup(inner, hosts, req);
  };
}

/** Secours Vercel : lecture seule, seulement si le principal (et son repli workers.dev) est en panne (réseau ou 5xx). */
async function withBackup(inner: (req: HttpRequest) => Promise<HttpResult>, primary: (req: HttpRequest) => Promise<HttpResult>, req: HttpRequest): Promise<HttpResult> {
  const viaBackup = async (): Promise<HttpResult | null> => {
    try { const b = await inner({ ...req, url: toBackupUrl(req.url) }); return backupAccepted(b.status) ? b : null; } catch { return null; }
  };
  const triedFirst = breaker.preferBackup();
  if (triedFirst) { const b = await viaBackup(); if (b) return b; }
  let res: HttpResult | undefined;
  let err: unknown;
  try { res = await primary(req); } catch (e) { err = e; }
  if (res && !isOutageStatus(res.status)) { breaker.success(); return res; }
  breaker.failure();
  const b = triedFirst ? null : await viaBackup();
  if (b) return b;
  if (res) return res;
  throw err;
}

function withHostFallback(inner: (req: HttpRequest) => Promise<HttpResult>): (req: HttpRequest) => Promise<HttpResult> {
  return async (req) => {
    let host: string;
    try { host = new URL(req.url).host; } catch { return inner(req); }
    if (!alternateHost(host)) return inner(req);
    const first = lastWorkingHost && alternateHost(lastWorkingHost) ? lastWorkingHost : host;
    const r1 = first === host ? req : { ...req, url: withHost(req.url, first) };
    try {
      const res = await inner(r1);
      lastWorkingHost = first;
      return res;
    } catch (e) {
      const other = alternateHost(first)!;
      let res: HttpResult;
      try { res = await inner({ ...req, url: withHost(req.url, other) }); } catch { throw e; }
      lastWorkingHost = other;
      return res;
    }
  };
}

export class TokenRejectedError extends Error { constructor() { super("token-rejected"); this.name = "TokenRejectedError"; } }
export class RateLimitedError extends Error { constructor(public retryAfterSec: number) { super("rate-limited"); this.name = "RateLimitedError"; } }
export class NotFoundError extends Error { constructor() { super("not-found"); this.name = "NotFoundError"; } }
export class InvalidFieldError extends Error { constructor(public field: string) { super(`invalid:${field}`); this.name = "InvalidFieldError"; } }
export class CloudError extends Error { constructor(message: string, public status = 0) { super(message); this.name = "CloudError"; } }

/** URL de base du Worker : HTTPS (HTTP seulement vers la boucle locale, pour les tests). */
export function normalizeWorkerUrl(raw: string, allowLoopbackHttp = false): string | null {
  const s = raw.trim().replace(/\/+$/, "");
  let u: URL;
  try { u = new URL(s); } catch { return null; }
  const loop = ["127.0.0.1", "localhost", "[::1]"].includes(u.hostname);
  if (u.protocol !== "https:" && !(allowLoopbackHttp && loop && u.protocol === "http:")) return null;
  if (!u.hostname || u.username || u.password || u.search || u.hash) return null;
  return s;
}

export interface HttpRequest { url: string; method?: string; headers?: Record<string, string>; body?: string }
export interface HttpResult { status: number; text: string; retryAfter: string; etag: string; /** En-tête x-utv-handoff (demandes « Reprendre sur cet appareil »), base64url ; vide ou absent = aucune. */ handoff?: string }
export type CloudHttp = (req: HttpRequest) => Promise<HttpResult>;

const defaultHttp: CloudHttp = async (req) => {
  const b = bridge() as { cloudRequest?: CloudHttp } | undefined;
  if (b?.cloudRequest) return b.cloudRequest(req);
  const res = await fetch(req.url, { method: req.method ?? "GET", headers: req.headers, body: req.body, redirect: "manual" });
  return { status: res.status, text: await res.text(), retryAfter: res.headers.get("retry-after") ?? "", etag: res.headers.get("etag") ?? "", handoff: res.headers.get("x-utv-handoff") ?? "" };
};

let http: CloudHttp = withFallback(defaultHttp);
/** Remplace le transport (tests) ; le repli d'hôte reste appliqué par-dessus. */
export function setCloudHttp(h: CloudHttp | null) { http = withFallback(h ?? defaultHttp); }

/** Le cloud n'est proposé que dans l'application de bureau (le Worker n'émet pas d'en-têtes CORS). */
export const cloudAvailable = () => !!(bridge() as { cloudRequest?: unknown } | undefined)?.cloudRequest;

const json = (o: unknown) => JSON.stringify(o);
const HJSON = { "content-type": "application/json", accept: "application/json" };

function common(r: HttpResult) {
  if (r.status === 429) throw new RateLimitedError(parseInt(r.retryAfter, 10) || 30);
  if (r.status >= 300 && r.status < 400 && r.status !== 304) throw new CloudError("redirect", r.status);
}
function parse<T>(r: HttpResult): T {
  try { return JSON.parse(r.text) as T; } catch { throw new CloudError("bad-json", r.status); }
}

export interface PairingSession { code: string; pollSecret: string; expiresInSec: number; intervalSec: number }
export type PollResult = { state: "pending" } | { state: "gone" } | { state: "paired"; token: string; deviceId: string };

export async function startPairing(base: string, label: string): Promise<PairingSession> {
  const r = await http({ url: `${base}/api/pair/start`, method: "POST", headers: HJSON, body: json({ label }) });
  common(r);
  if (r.status < 200 || r.status >= 300) throw new CloudError("pair-start", r.status);
  const o = parse<{ code: string; pollSecret: string; expiresIn?: number; interval?: number }>(r);
  if (!o.code || !o.pollSecret) throw new CloudError("bad-response", r.status);
  return { code: o.code, pollSecret: o.pollSecret, expiresInSec: o.expiresIn ?? 600, intervalSec: o.interval ?? 3 };
}

export async function pollPairing(base: string, s: PairingSession): Promise<PollResult> {
  const r = await http({ url: `${base}/api/pair/poll`, method: "POST", headers: HJSON, body: json({ code: s.code, pollSecret: s.pollSecret }) });
  common(r);
  if (r.status === 202) return { state: "pending" };
  if (r.status === 404 || r.status === 410) return { state: "gone" };
  if (r.status === 200) {
    const o = parse<{ token: string; deviceId: string }>(r);
    if (!o.token) throw new CloudError("bad-response", r.status);
    return { state: "paired", token: o.token, deviceId: o.deviceId };
  }
  throw new CloudError("pair-poll", r.status);
}

export interface CloudProvider {
  id: string;
  kind: string;
  name: string;
  url: string;
  username?: string;
  password?: string;
  /** Portail Stalker : MAC du boîtier (username / password = identifiants facultatifs du portail). */
  mac?: string;
  /** Édition Pro : source posée par le revendeur (ni lien ni suppression sur le tableau de bord). */
  managed?: "reseller";
  originDeviceId?: string;
  originName?: string;
  createdAt?: number;
  updatedAt?: number;
  /** Affectations (quand le Worker les expose) : « all » ou identifiants d'appareils. */
  sharedWith?: string[] | "all";
  /** Réglages d'affichage partagés entre appareils (null = jamais publiés). */
  prefs?: CloudPrefs | null;
}
/** Langues en minuscules (« fr », « other », « multi ») ; null = toutes. `disabled` : identifiants de catégorie du fournisseur. */
export interface CloudPrefs {
  langs: string[] | null;
  disabled: { live: string[]; movie: string[]; series: string[] };
  /** Facultatif (anciens appareils : absent = on ne touche à rien) : identifiants de catégorie dans l'ordre affiché, par type. */
  order?: { live: string[]; movie: string[]; series: string[] };
  /** Facultatif : chaînes masquées (i = identifiant de flux, c = catégorie, n = nom). */
  hidden?: { i: string; c: string | null; n: string }[];
  /** Facultatif : ordre personnel des chaînes (p = nom du profil, s = catégorie ou « __fav__ », k = identifiants de flux). */
  chOrder?: { p: string; s: string; k: string[] }[];
  /** Facultatif : catégories masquées par profil (p = nom du profil, k = type, ids = identifiants de catégorie du fournisseur). */
  pHidden?: { p: string; k: "live" | "movie" | "series"; ids: string[] }[];
  /** Facultatif : chaînes masquées par profil (p = nom du profil, ch = chaînes que CE profil est seul à masquer ; celles que tous masquent restent dans `hidden`). */
  pHiddenCh?: { p: string; ch: { i: string; c: string | null; n: string }[] }[];
  /** Facultatif : ordre des catégories par profil (p = nom du profil, k = type, ids = identifiants de catégorie dans l'ordre). `order` = ordre du premier profil. */
  pOrder?: { p: string; k: "live" | "movie" | "series"; ids: string[] }[];
  updatedAt: number;
  by?: string;
}
export interface CloudDevice { id: string; name: string; model?: string; lastSeen?: number; isCurrent?: boolean }
export interface CloudConfig { version: number; devices: number | CloudDevice[]; providers: CloudProvider[]; /** Identifiants des sources supprimées du compte (pierres tombales) : à retirer aussi en local. */ removed?: string[]; deviceName?: string; /** Identifiant de l'appareil courant. */ self?: string }

export type ConfigResult = { unchanged: true; handoff?: string } | { unchanged: false; config: CloudConfig; etag: string; handoff?: string };

/** Édition de l'appli (standard / pro, fixée à la compilation par VITE_EDITION) : affichée sur le tableau de bord du compte. */
const EDITION_HEADER = (import.meta as { env?: Record<string, string | undefined> }).env?.VITE_EDITION === "pro" ? "pro" : "standard";
// Version de l'appli (tableau de bord : colonne « version » des appareils).
const VERSION_HEADER = String(import.meta.env.VITE_APP_VERSION ?? "");
const auth = (token: string, extra: Record<string, string> = {}) => ({ authorization: `Bearer ${token}`, accept: "application/json", "x-ultra-edition": EDITION_HEADER, ...(VERSION_HEADER ? { "x-ultra-version": `${VERSION_HEADER}-desktop` } : {}), ...extra });

export async function fetchConfig(base: string, token: string, etag?: string | null): Promise<ConfigResult> {
  const r = await http({ url: `${base}/api/config`, headers: auth(token, etag ? { "if-none-match": etag } : {}) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 304) return { unchanged: true, handoff: r.handoff || undefined };
  if (r.status < 200 || r.status >= 300) throw new CloudError("config", r.status);
  const o = parse<Partial<CloudConfig>>(r);
  return {
    unchanged: false, etag: r.etag, handoff: r.handoff || undefined,
    config: { version: o.version ?? 0, devices: o.devices ?? 0, providers: Array.isArray(o.providers) ? o.providers : [], removed: Array.isArray(o.removed) ? o.removed.filter((x: unknown): x is string => typeof x === "string") : [], deviceName: o.deviceName, self: o.self },
  };
}

export interface AnonPingBody { install: string; version: string; platform: "windows" | "macos" | "linux" }

/** POST /api/anon/ping : relevé anonyme d'installation (sans jeton). Vrai si le Worker l'a accepté ; jamais d'exception. */
export async function sendAnonPing(base: string, body: AnonPingBody): Promise<boolean> {
  try {
    const r = await http({ url: `${base}/api/anon/ping`, method: "POST", headers: HJSON, body: json(body) });
    return r.status >= 200 && r.status < 300;
  } catch { return false; }
}

export async function rotateToken(base: string, token: string): Promise<{ token: string; deviceId: string }> {
  const r = await http({ url: `${base}/api/device/rotate`, method: "POST", headers: auth(token), body: "" });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status < 200 || r.status >= 300) throw new CloudError("rotate", r.status);
  return parse<{ token: string; deviceId: string }>(r);
}

export interface ProviderInput {
  id?: string;
  kind: "XTREAM" | "M3U" | "STALKER";
  name: string;
  url: string;
  username?: string;
  password?: string;
  mac?: string;
  /** « all » ou liste d'identifiants d'appareils. */
  shareWith?: "all" | string[];
  /** Édition Pro : source posée par le revendeur (ni lien IPTV ni suppression sur le tableau de bord). */
  managed?: "reseller";
}

/**
 * Édition Pro : transmet le statut de licence SIGNÉ par le panneau revendeur ({ payload, sig } tels quels), vérifié et
 * affiché par le tableau de bord du compte. Sans effet en édition standard.
 */
export async function postLicense(base: string, token: string, payload: string, sig: string): Promise<void> {
  const r = await http({ url: `${base}/api/device/license`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json({ payload, sig }) });
  if (r.status === 401) throw new TokenRejectedError();
  if (r.status < 200 || r.status >= 300) throw new Error(`HTTP ${r.status}`);
}

/** Ajoute (ou met à jour avec `id`) un fournisseur du compte. 404 sans `id` = endpoint absent du Worker. */
export async function putProvider(base: string, token: string, input: ProviderInput): Promise<CloudProvider> {
  const r = await http({ url: `${base}/api/device/providers`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json(input) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) throw new NotFoundError();
  if (r.status === 400) {
    const o = (() => { try { return JSON.parse(r.text) as { field?: string }; } catch { return {}; } })() as { field?: string };
    throw new InvalidFieldError(o.field ?? "unknown");
  }
  if (r.status === 409) throw new CloudError("limit", 409);
  if (r.status < 200 || r.status >= 300) throw new CloudError("put-provider", r.status);
  const o = parse<{ provider?: CloudProvider }>(r);
  if (!o.provider?.id) throw new CloudError("bad-response", r.status);
  return o.provider;
}

/**
 * Change l'affectation d'une source déjà liée au compte (sans renvoyer ses identifiants).
 * 404 = source inconnue, non affectée à cet appareil, ou route absente d'un Worker plus ancien.
 */
export async function assignProvider(base: string, token: string, id: string, shareWith: "all" | string[]): Promise<void> {
  const r = await http({ url: `${base}/api/device/providers/${encodeURIComponent(id)}/assign`, method: "PUT", headers: auth(token, { "content-type": "application/json" }), body: json({ shareWith }) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) throw new NotFoundError();
  if (r.status === 400) throw new InvalidFieldError("shareWith");
  if (r.status < 200 || r.status >= 300) throw new CloudError("assign-provider", r.status);
}

export type PutPrefsResult = { status: "ok" } | { status: "stale"; prefs: CloudPrefs } | { status: "unknown" };

/** Publie les réglages d'affichage d'une source. 409 « stale » : le cloud a une version plus récente (à appliquer). */
export async function putPrefs(base: string, token: string, providerId: string, prefs: Omit<CloudPrefs, "by">): Promise<PutPrefsResult> {
  const r = await http({ url: `${base}/api/device/providers/${encodeURIComponent(providerId)}/prefs`, method: "PUT", headers: auth(token, { "content-type": "application/json" }), body: json(prefs) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) return { status: "unknown" };
  if (r.status === 409) {
    const o = parse<{ prefs?: CloudPrefs }>(r);
    if (!o.prefs) throw new CloudError("bad-response", 409);
    return { status: "stale", prefs: o.prefs };
  }
  if (r.status < 200 || r.status >= 300) throw new CloudError("put-prefs", r.status);
  return { status: "ok" };
}

export interface SharedFav { p: string; k: string; r: string; on: boolean; at: number }
export interface SharedHist { p: string; k: string; r: string; t: string; img: string | null; pos: number; dur: number; at: number; par: string | null }
export interface SharedState { fav: SharedFav[]; hist: SharedHist[] }

/** Échange l'état partagé d'une source (favoris, reprises, derniers vus) ; renvoie l'état fusionné, null si inconnue. */
export async function syncState(base: string, token: string, providerId: string, body: SharedState): Promise<SharedState | null> {
  const r = await http({ url: `${base}/api/device/providers/${encodeURIComponent(providerId)}/state`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json(body) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("sync-state", r.status);
  const o = parse<Partial<SharedState>>(r);
  return { fav: Array.isArray(o.fav) ? o.fav : [], hist: Array.isArray(o.hist) ? o.hist : [] };
}

/** Échange la liste des profils (nom, couleur, enfants, langue ; jamais de PIN) ; renvoie la liste fusionnée, null si le Worker ne connaît pas la route. */
export async function syncProfilesRemote(base: string, token: string, profiles: unknown[]): Promise<unknown[] | null> {
  const r = await http({ url: `${base}/api/device/profiles`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json({ profiles }) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("sync-profiles", r.status);
  const o = parse<{ profiles?: unknown }>(r);
  return Array.isArray(o.profiles) ? o.profiles : [];
}

/** Renomme l'appareil courant dans le compte (le tableau de bord et les autres appareils le voient). */
export async function renameDevice(base: string, token: string, name: string): Promise<void> {
  const r = await http({ url: `${base}/api/device`, method: "PATCH", headers: auth(token, { "content-type": "application/json" }), body: json({ name }) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) throw new NotFoundError();
  if (r.status < 200 || r.status >= 300) throw new CloudError("rename", r.status);
}

/** `everywhere` : supprime la source du compte (les autres appareils la retirent) ; sinon retire seulement cet appareil de l'affectation. */
export async function deleteProvider(base: string, token: string, id: string, everywhere = false): Promise<void> {
  const r = await http({ url: `${base}/api/device/providers/${encodeURIComponent(id)}${everywhere ? "?all=1" : ""}`, method: "DELETE", headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) throw new NotFoundError();
  if (r.status < 200 || r.status >= 300) throw new CloudError("delete-provider", r.status);
}

/** « K7Q2M9XF » → « K7Q2-M9XF » ; un code déjà tiré est conservé. */
export const groupPairingCode = (code: string) =>
  code.includes("-") || code.length < 6 ? code : `${code.slice(0, code.length / 2)}-${code.slice(code.length / 2)}`;

export type PairingEvent =
  | { type: "code"; code: string; expiresInSec: number }
  | { type: "paired"; token: string; deviceId: string }
  | { type: "expired" }
  | { type: "failed"; error: unknown };

/** Déroulé de l'appairage : code -> interrogation jusqu'à la saisie sur le tableau de bord. */
export async function runPairing(
  base: string, label: string, onEvent: (e: PairingEvent) => void, signal: AbortSignal,
  sleep: (ms: number) => Promise<void> = (ms) => new Promise((r) => setTimeout(r, ms)),
): Promise<void> {
  let session: PairingSession;
  try { session = await startPairing(base, label); } catch (error) { onEvent({ type: "failed", error }); return; }
  onEvent({ type: "code", code: session.code, expiresInSec: session.expiresInSec });
  let waited = 0;
  const limit = session.expiresInSec * 1000;
  let interval = Math.min(30, Math.max(1, session.intervalSec)) * 1000;
  while (waited <= limit) {
    await sleep(interval);
    if (signal.aborted) return;
    waited += interval;
    try {
      const r = await pollPairing(base, session);
      if (r.state === "gone") { onEvent({ type: "expired" }); return; }
      if (r.state === "paired") { onEvent({ type: "paired", token: r.token, deviceId: r.deviceId }); return; }
    } catch (e) {
      if (e instanceof RateLimitedError) { interval = Math.min(60, Math.max(1, e.retryAfterSec)) * 1000; continue; }
      onEvent({ type: "failed", error: e });
      return;
    }
  }
  onEvent({ type: "expired" });
}


/** Recherche TMDB via le proxy du Worker (clés côté serveur). Renvoie le chemin d'affiche (`/abc.jpg`) ou null. */
export async function tmdbPosterPath(base: string, token: string, kind: "movie" | "tv", query: string, year?: number | null, language = "fr-FR"): Promise<string | null> {
  const q = new URLSearchParams({ query: query.slice(0, 120), language });
  if (year && year >= 1900 && year <= 2099) q.set(kind === "tv" ? "first_air_date_year" : "year", String(year));
  const r = await http({ url: `${base}/api/tmdb/search/${kind}?${q}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status < 200 || r.status >= 300) return null;
  const o = parse<{ results?: { poster_path?: string | null }[] }>(r);
  const hit = (o.results ?? []).find((x) => typeof x.poster_path === "string" && /^\/[\w.-]+$/.test(x.poster_path));
  return hit?.poster_path ?? null;
}

export type ScrobbleAction = "start" | "pause" | "stop";
export interface ScrobbleBody {
  action: ScrobbleAction;
  /** 0..100. */
  progress: number;
  kind: "movie" | "episode";
  /** Titre du film, ou de la SÉRIE pour un épisode. */
  title: string;
  year?: number;
  /** Identifiant TMDB du film, ou de la série pour un épisode (le Worker le retrouve par titre + année sinon). */
  tmdb?: number;
  season?: number;
  episode?: number;
}
export interface ScrobbleResult { linked: boolean; matched?: boolean; ok?: boolean }

/** Scrobble Trakt via le Worker. Lève sur erreur (401 / 429 / réseau) : l'appelant (le lecteur) les ignore. */
export async function traktScrobble(base: string, token: string, body: ScrobbleBody): Promise<ScrobbleResult> {
  const r = await http({ url: `${base}/api/device/trakt/scrobble`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json(body) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status < 200 || r.status >= 300) throw new CloudError("scrobble", r.status);
  const o = parse<Partial<ScrobbleResult>>(r);
  return { linked: o.linked === true, matched: o.matched, ok: o.ok };
}

export interface TraktItem { type: "movie" | "show"; tmdb: number | null; year: number | null; title: string; keys: string[] }
export type TraktShowItem = TraktItem & { episodes: string[]; lastWatchedAt?: number };
export type TraktRatedItem = TraktItem & { rating: number };
export interface TraktList { id: string; name: string; items: TraktItem[] }
/** Lecture en pause chez Trakt ; épisode : `type: "show"` (titre de la série) avec saison / épisode. */
export type TraktPlayback = TraktItem & { progress: number; pausedAt: number; runtime: number | null; season?: number; episode?: number };
export type TraktLibraryResult =
  | { linked: false }
  | {
    linked: true; updatedAt: number; /** Service de suivi dont vient la bibliothèque (Trakt par défaut). */ service?: "trakt" | "simkl"; watchlist: TraktItem[]; recommendations: TraktItem[]; trending: TraktItem[]; popular: TraktItem[];
    watched: { movies: TraktItem[]; shows: TraktShowItem[] };
    ratings: { movies: TraktRatedItem[]; shows: TraktRatedItem[] }; lists: TraktList[]; playback: TraktPlayback[];
  };

const asItems = (v: unknown): TraktItem[] => (Array.isArray(v) ? (v as TraktItem[]).filter((i) => i && (i.type === "movie" || i.type === "show") && Array.isArray(i.keys)) : []);
const num = (v: unknown, d = 0): number => (typeof v === "number" && Number.isFinite(v) ? v : d);
const asRated = (v: unknown): TraktRatedItem[] => asItems(v).map((i) => ({ ...i, rating: num((i as TraktRatedItem).rating) })).filter((i) => i.rating >= 1 && i.rating <= 10);
const asLists = (v: unknown): TraktList[] => (Array.isArray(v) ? v : [])
  .filter((l): l is { id: unknown; name: unknown; items: unknown } => !!l && typeof l === "object")
  .map((l) => ({ id: String(l.id ?? ""), name: String(l.name ?? ""), items: asItems(l.items) }))
  .filter((l) => l.id && l.name);
const asPlayback = (v: unknown): TraktPlayback[] => asItems(v).map((i) => {
  const o = i as Partial<TraktPlayback>;
  const p: TraktPlayback = { ...i, progress: num(o.progress), pausedAt: num(o.pausedAt), runtime: num(o.runtime) > 0 ? num(o.runtime) : null };
  if (i.type === "show") { p.season = num(o.season, -1); p.episode = num(o.episode, -1); }
  return p;
}).filter((p) => p.progress > 0 && p.progress < 100 && (p.type === "movie" || (p.season! >= 0 && p.episode! >= 0)));

/** Normalise une bibliothèque liée (réponse du Worker ou copie gardée sur disque, éventuellement d'un ancien format). */
export function normalizeTraktLibrary(o: Record<string, unknown>): Extract<TraktLibraryResult, { linked: true }> {
  const w = (o.watched ?? {}) as { movies?: unknown; shows?: unknown };
  const r = (o.ratings ?? {}) as { movies?: unknown; shows?: unknown };
  return {
    linked: true, updatedAt: typeof o.updatedAt === "number" ? o.updatedAt : 0,
    service: o.service === "simkl" ? "simkl" : "trakt",
    watchlist: asItems(o.watchlist), recommendations: asItems(o.recommendations),
    trending: asItems(o.trending), popular: asItems(o.popular),
    watched: {
      movies: asItems(w.movies),
      shows: asItems(w.shows).map((i) => ({
        ...i, episodes: Array.isArray((i as TraktShowItem).episodes) ? (i as TraktShowItem).episodes.filter((e) => typeof e === "string") : [],
        lastWatchedAt: num((i as TraktShowItem).lastWatchedAt),
      })),
    },
    ratings: { movies: asRated(r.movies), shows: asRated(r.shows) },
    lists: asLists(o.lists),
    playback: asPlayback(o.playback),
  };
}

/** Bibliothèque Trakt (watchlist, recommandations, déjà vu, notes, listes, reprises) via le Worker. Lève sur 401 / 429 / erreur : l'appelant garde sa dernière valeur. */
export async function traktLibrary(base: string, token: string, lang: string): Promise<TraktLibraryResult> {
  const r = await http({ url: `${base}/api/device/trakt/library?lang=${encodeURIComponent(lang)}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status < 200 || r.status >= 300) throw new CloudError("trakt-library", r.status);
  const o = parse<Record<string, unknown>>(r);
  if (o.linked !== true) return { linked: false };
  return normalizeTraktLibrary(o);
}

export type TraktWritePath = "watchlist" | "history" | "rating";
export type TraktWriteResult = "ok" | "not-linked" | "unmatched" | "failed" | "unsupported";

/** Écriture Trakt via le Worker (watchlist, vu / non vu, note). Ne lève jamais : tout échec donne "failed". */
export async function traktWrite(base: string, token: string, path: TraktWritePath, body: Record<string, unknown>): Promise<TraktWriteResult> {
  try {
    const r = await http({ url: `${base}/api/device/trakt/${path}`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json(body) });
    if (r.status < 200 || r.status >= 300) return "failed";
    const o = parse<{ linked?: boolean; matched?: boolean; ok?: boolean; error?: string }>(r);
    if (o.linked !== true) return "not-linked";
    if (o.matched === false) return "unmatched";
    // Le service choisi ne sait pas faire ce geste (Simkl : retirer un titre de la watchlist).
    if (o.error === "unsupported") return "unsupported";
    return o.ok === true ? "ok" : "failed";
  } catch { return "failed"; }
}

/** Service de suivi du compte : actif (null = aucun), choix enregistré, services proposés (Simkl absent tant que le Worker n'est pas configuré) et reliés. */
export interface TrackingStatus { service: "trakt" | "simkl" | null; choice: "trakt" | "simkl" | "none"; available: ("trakt" | "simkl")[]; linked: { trakt: boolean; simkl: boolean } }

export function normalizeTracking(o: Record<string, unknown>): TrackingStatus {
  const svc = (v: unknown): "trakt" | "simkl" | null => (v === "trakt" || v === "simkl" ? v : null);
  const l = (o.linked ?? {}) as { trakt?: unknown; simkl?: unknown };
  return {
    service: svc(o.service), choice: svc(o.choice) ?? "none",
    available: (Array.isArray(o.available) ? o.available : []).map(svc).filter((x): x is "trakt" | "simkl" => x !== null),
    linked: { trakt: l.trakt === true, simkl: l.simkl === true },
  };
}

/** Service de suivi du compte (GET /api/device/tracking). Lève sur 401 / 429 / erreur : l'appelant ignore. */
export async function trackingStatus(base: string, token: string): Promise<TrackingStatus> {
  const r = await http({ url: `${base}/api/device/tracking`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status < 200 || r.status >= 300) throw new CloudError("tracking", r.status);
  return normalizeTracking(parse<Record<string, unknown>>(r));
}

/** Change le service de suivi (POST /api/device/tracking). null pour tout échec. */
export async function setTrackingService(base: string, token: string, service: "trakt" | "simkl" | "none"): Promise<TrackingStatus | null> {
  try {
    const r = await http({ url: `${base}/api/device/tracking`, method: "POST", headers: auth(token, { "content-type": "application/json" }), body: json({ service }) });
    if (r.status < 200 || r.status >= 300) return null;
    return normalizeTracking(parse<Record<string, unknown>>(r));
  } catch { return null; }
}

/** Notes externes (Worker → OMDb). Champ absent = inconnu. */
export interface ExternalRatings { imdb?: number; rt?: number; mc?: number; imdbId?: string }

/**
 * Notes IMDb / Rotten Tomatoes d'un film ou d'une série : par identifiant TMDB, sinon titre + année.
 * null : Worker sans clé OMDb (503), titre inconnu. Lève sur 401 / 429 / réseau (l'appelant ignore).
 */
export async function fetchRatings(base: string, token: string, q: { kind: "movie" | "tv"; tmdb?: number; title?: string; year?: number }): Promise<ExternalRatings | null> {
  const p = new URLSearchParams({ kind: q.kind });
  if (q.tmdb) p.set("tmdb", String(q.tmdb));
  else { if (!q.title) return null; p.set("title", q.title.slice(0, 120)); if (q.year) p.set("year", String(q.year)); }
  const r = await http({ url: `${base}/api/ratings?${p}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 503 || r.status === 404) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("ratings", r.status);
  const o = parse<{ ratings?: ExternalRatings | null }>(r);
  return o.ratings ?? null;
}

/** GET via le proxy TMDB du Worker (chemins autorisés par le Worker). null : introuvable / non configuré. */
export async function tmdbGet(base: string, token: string, pathAndQuery: string): Promise<unknown | null> {
  const r = await http({ url: `${base}/api/tmdb/${pathAndQuery}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404 || r.status === 503) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("tmdb", r.status);
  return parse<unknown>(r);
}

/**
 * Logo / fond Fanart.tv via le Worker : film par identifiant TMDB, série par identifiant TheTVDB.
 * Corps brut (à passer à `parseFanart`) ; null : Worker sans clé Fanart (503) ou introuvable. Lève sur 401 / 429 / réseau.
 */
export async function fanartGet(base: string, token: string, kind: "movie" | "tv", id: number, lang: string): Promise<unknown | null> {
  if (!Number.isInteger(id) || id <= 0) return null;
  const r = await http({ url: `${base}/api/fanart/${kind}/${id}?lang=${encodeURIComponent(lang)}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404 || r.status === 503) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("fanart", r.status);
  return parse<unknown>(r);
}

/** Série TVmaze (statut, épisodes précédent / prochain) via le Worker, par IMDb (`tt…`) ou TheTVDB. Corps brut ; null si refusé / introuvable. */
export async function tvmazeGet(base: string, token: string, q: { imdb?: string | null; tvdb?: number | null }): Promise<unknown | null> {
  const p = new URLSearchParams();
  if (q.imdb && /^tt[0-9]{5,10}$/.test(q.imdb)) p.set("imdb", q.imdb);
  else if (q.tvdb && Number.isInteger(q.tvdb) && q.tvdb > 0) p.set("tvdb", String(q.tvdb));
  else return null;
  const r = await http({ url: `${base}/api/tvmaze/show?${p}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404 || r.status === 503) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("tvmaze", r.status);
  return parse<unknown>(r);
}

/**
 * Écusson d'une équipe (TheSportsDB via le Worker) : seul le nom d'équipe tiré du titre du programme est envoyé.
 * Corps brut `{team:{name,short,badge,league,sport}|null}` ; nom refusé par le Worker (404) = `{team:null}` (équipe
 * inconnue, à mémoriser) ; null : Worker sans service (503). Lève sur 401 / 429 / réseau (rien n'est alors mémorisé).
 */
export async function sportsTeamGet(base: string, token: string, name: string): Promise<unknown | null> {
  const r = await http({ url: `${base}/api/sports/team?name=${encodeURIComponent(name)}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) return { team: null };
  if (r.status === 503) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("sports", r.status);
  return parse<unknown>(r);
}

/**
 * Scores, calendriers, classements et feuilles de match (Worker, TheSportsDB en amont). `path` : « league?id=ligue1&view=live|schedule|table »
 * ou « match?id=2489551 ». Corps JSON brut ; null : Worker sans service ou amont indisponible (404 / 502 / 503). Lève sur 401 / 429 / réseau.
 */
export async function sportsDataGet(base: string, token: string, path: string): Promise<unknown | null> {
  const r = await http({ url: `${base}/api/sports/${path}`, headers: auth(token) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404 || r.status === 502 || r.status === 503) return null;
  if (r.status < 200 || r.status >= 300) throw new CloudError("sports", r.status);
  return parse<unknown>(r);
}

/** Adresse du site à AFFICHER (tableau de bord) pour une adresse d'API : nos hôtes → ultratv.dpdns.org ; un Worker
 *  auto-hébergé garde la sienne. */
export function siteHost(worker: string): string {
  const host = worker.replace(/^https?:\/\//, "").replace(/\/.*$/, "").toLowerCase();
  return host === PRIMARY_HOST || host === LEGACY_HOST ? "ultratv.dpdns.org" : host;
}

// ---------------- Reprise de la lecture d'un appareil à l'autre ----------------

/** Référence envoyée à l'autre appareil : jamais d'URL de flux ni d'identifiants, seulement de quoi retrouver l'élément dans SON catalogue. */
export interface HandoffRef {
  /** Identifiant cloud (8 hexadécimaux) de la source. */
  src: string;
  t: "live" | "movie" | "episode";
  /** Identifiant du flux / du film / de l'épisode chez le fournisseur. */
  id: string;
  /** Épisode : identifiant de la série chez le fournisseur. */
  par?: string;
  /** Position en millisecondes (0 pour le direct). */
  pos: number;
  /** Titre affiché dans la question de l'appareil cible. */
  n: string;
}
/** Demande reçue (en-tête x-utv-handoff) : `i` identifiant de la demande, `f` nom de l'appareil émetteur, `a` heure d'envoi (ms). */
export interface HandoffRequest { i: string; f: string; s: string; t: "live" | "movie" | "episode"; r: string; p?: string; o: number; n: string; a: number }

/** Décode l'en-tête (JSON UTF-8 en base64url) ; toute anomalie donne une liste vide. */
export function parseHandoffHeader(h: string | null | undefined): HandoffRequest[] {
  if (!h || h.length > 8192) return [];
  try {
    const bin = atob(h.replace(/-/g, "+").replace(/_/g, "/"));
    const list = JSON.parse(new TextDecoder().decode(Uint8Array.from(bin, (c) => c.charCodeAt(0)))) as unknown;
    if (!Array.isArray(list)) return [];
    const ok = (x: unknown): x is HandoffRequest => {
      const o = x as HandoffRequest | null;
      return !!o && typeof o === "object" && typeof o.i === "string" && typeof o.s === "string" && typeof o.r === "string" && ["live", "movie", "episode"].includes(o.t);
    };
    return list.filter(ok).slice(0, 3).map((x) => ({ ...x, f: String(x.f ?? "").slice(0, 64), n: String(x.n ?? "").slice(0, 100), o: Number(x.o) > 0 ? Number(x.o) : 0, a: Number(x.a) || 0 }));
  } catch { return []; }
}

/** POST /api/device/handoff : dépose la demande dans la file (2 min) de l'appareil `to`. */
export async function sendHandoff(base: string, token: string, to: string, ref: HandoffRef): Promise<void> {
  const r = await http({ url: `${base}/api/device/handoff`, method: "POST", headers: auth(token, HJSON), body: json({ to, ref }) });
  if (r.status === 401) throw new TokenRejectedError();
  common(r);
  if (r.status === 404) throw new NotFoundError();
  if (r.status === 400) throw new InvalidFieldError(parse<{ field?: string }>(r).field ?? "body");
  if (r.status < 200 || r.status >= 300) throw new CloudError("handoff", r.status);
}

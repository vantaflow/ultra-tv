// Construction des URL de lecture à partir de la source (identifiants déchiffrés) et de l'élément choisi.
import type { Source } from "@/db/types";
import { credsOf, stalkerOf } from "@/sync/core";
import { db } from "@/db/db";
import { isManualStreamId } from "@/db/manual";
import { isStalkerLink, parseStalkerLink, stalkerLink, type StalkerClient } from "@/net/stalker";
import { MediaClient, isMediaLink, isMediaType, numericId, parseMediaLink, resumeSeconds, type MediaApi } from "@/net/mediaServer";
import { PlexClient } from "@/net/plex";
import { isNasLink, nasPlayUrl, parseNasLink } from "@/net/nas";
import { currentTransport } from "@/net/transport";
import { episodeUrl, liveUrl, movieUrl, timeshiftUrl } from "@/net/xtream";
import type { Format } from "./engine";

export type PlayKind = "live" | "movie" | "episode";

export interface PlayTarget {
  kind: PlayKind;
  sourceId: number;
  /** Génération de catalogue au moment de l'ouverture (pour zapper). */
  cid: number;
  /** stream_id (direct, film) ou identifiant d'épisode. */
  refId: number;
  title: string;
  subtitle?: string;
  image?: string | null;
  ext?: string;
  /** Direct : position dans le catalogue et métadonnées. */
  channel?: { ord: number; catExt: string | null; num: number; epg: string | null; archive: boolean; q: number; flags?: number; logo: string | null };
  /** M3U : URL de flux de la playlist. */
  url?: string;
  /** Flux protégé (DRM) : jamais lu sur ordinateur. */
  protectedStream?: boolean;
  seriesId?: number;
  season?: number;
  episode?: number;
  startAt?: number;
  /** Rediffusion (catch-up). */
  replay?: { start: number; minutes: number };
}

export interface Candidate { url: string; format: Format; label: string }

export function candidates(source: Source, t: PlayTarget, opts: { liveFormat: "m3u8" | "ts"; preferMp4: boolean; nativeHls?: boolean }): Candidate[] {
  // Portail Stalker : le lien n'existe qu'au moment de jouer (voir stalkerCandidate, asynchrone).
  if (source.type === "stalker" || isMediaType(source.type) || source.type === "nas") return [];
  if (t.protectedStream) return [];
  const c = credsOf(source);
  const out: Candidate[] = [];
  const add = (url: string, format: Format, label: string) => { if (!out.some((o) => o.url === url)) out.push({ url, format, label }); };
  // HLS natif (TV) : même adresse que le candidat hls.js, mais lue par la couche média de la TV
  // (pas de CORS, pas de proxy). Dernier recours quand hls.js et mpegts.js butent sur CORS.
  const addNative = (url: string) => { if (!out.some((o) => o.url === url && o.format === "hlsn")) out.push({ url, format: "hlsn", label: "HLS natif" }); };
  if (t.url) {
    const f = t.url.split("?")[0]!.toLowerCase();
    const fmt = f.endsWith(".m3u8") ? "hls" : f.endsWith(".ts") ? "ts" : t.kind === "live" ? "hls" : "native";
    add(t.url, fmt, "M3U");
    if (opts.nativeHls && fmt === "hls") addNative(t.url);
    return out;
  }
  if (t.kind === "live") {
    if (t.replay) { add(timeshiftUrl(c, t.refId, t.replay.start, t.replay.minutes), "ts", "TS"); return out; }
    const order: Array<["m3u8" | "ts", Format]> = opts.liveFormat === "ts" ? [["ts", "ts"], ["m3u8", "hls"]] : [["m3u8", "hls"], ["ts", "ts"]];
    for (const [ext, fmt] of order) add(liveUrl(c, t.refId, ext), fmt, ext.toUpperCase());
    if (opts.nativeHls) addNative(liveUrl(c, t.refId, "m3u8"));
    return out;
  }
  // Le container_extension annoncé par l'API passe en premier : un .mp4 deviné pour un fichier mkv fait répondre 551 (#202).
  const exts = [t.ext || "mp4"];
  if (opts.preferMp4 && !exts.includes("mp4")) exts.push("mp4");
  if (!exts.includes("mkv")) exts.push("mkv");
  const vod = (ext: string) => (t.kind === "movie" ? movieUrl(c, t.refId, ext) : episodeUrl(c, t.refId, ext));
  for (const ext of exts) add(vod(ext), "native", ext.toUpperCase());
  // Dernier recours : beaucoup de panneaux Xtream servent aussi le VOD en HLS (remux/transcodage audio AAC),
  // seule voie quand le conteneur natif joue sans son (AC-3/DTS non décodables par Chromium).
  add(vod("m3u8"), "hls", "M3U8");
  if (opts.nativeHls) addNative(vod("m3u8"));
  return out;
}

/** Playlist M3U : adresse d'un épisode, relue dans la fiche de la série rangée à la synchro (reprise depuis l'historique). */
export async function m3uEpisodeUrl(t: PlayTarget): Promise<string | null> {
  if (t.url) return t.url;
  if (t.kind !== "episode" || t.seriesId == null) return null;
  const info = (await db.details.get(`series:${t.sourceId}:${t.seriesId}`))?.json as { media?: Array<{ id: number; url: string }> } | undefined;
  return info?.media?.find((e) => e.id === t.refId)?.url ?? null;
}

// ---------------------------------------------------------------- portail Stalker

/** Adresse interne `stalker:…` de l'élément à jouer : celle de la cible, sinon relue dans le catalogue (reprise, favoris). */
export async function stalkerLinkOf(t: PlayTarget): Promise<string | null> {
  if (isStalkerLink(t.url)) return t.url;
  if (t.kind === "live") return (await db.channels.where("[sourceId+streamId]").equals([t.cid, t.refId]).first())?.url ?? null;
  if (t.kind === "movie") return (await db.movies.where("[sourceId+streamId]").equals([t.cid, t.refId]).first())?.url ?? null;
  if (t.seriesId == null) return null;
  // Épisode : liste mise en cache par la fiche série, sinon commande de la série + numéro d'épisode.
  const info = (await db.details.get(`series:${t.sourceId}:${t.seriesId}`))?.json as { stalker?: Array<{ id: number; url: string }> } | undefined;
  const hit = info?.stalker?.find((e) => e.id === t.refId)?.url;
  if (hit) return hit;
  const row = await db.series.where("[sourceId+seriesId]").equals([t.cid, t.seriesId]).first();
  const base = row?.url ? parseStalkerLink(row.url) : null;
  return base && t.episode != null ? stalkerLink(base.type === "series" ? "series" : "vod", base.cmd, t.episode) : null;
}

const clients = new Map<string, StalkerClient>();

/** Client gardé par source (le jeton du portail est réutilisé d'une chaîne à l'autre). */
export async function stalkerClientFor(source: Source): Promise<StalkerClient> {
  const key = `${source.id}|${source.server}|${source.username}|${source.password}`;
  let c = clients.get(key);
  if (!c) { c = stalkerOf(await currentTransport(), source); clients.set(key, c); }
  return c;
}

/** Lien de lecture demandé au portail (create_link) juste avant d'ouvrir le flux ; format deviné d'après l'adresse. */
export async function stalkerCandidate(source: Source, t: PlayTarget): Promise<Candidate | null> {
  // Chaîne ajoutée à la main : son adresse est directe (aucun create_link auprès du portail).
  if (t.kind === "live" && isManualStreamId(t.refId)) {
    const url = t.url ?? (await db.channels.where("[sourceId+streamId]").equals([t.cid, t.refId]).first())?.url;
    return url ? { url, format: stalkerFormat(url, "live"), label: "URL" } : null;
  }
  const link = await stalkerLinkOf(t);
  const p = link ? parseStalkerLink(link) : null;
  if (!p) return null;
  const url = await (await stalkerClientFor(source)).createLink(p.type, p.cmd, p.series);
  return { url, format: stalkerFormat(url, t.kind), label: "Stalker" };
}

export function stalkerFormat(url: string, kind: PlayKind): Format {
  const path = url.split("?")[0]!.toLowerCase();
  if (path.endsWith(".m3u8") || /[?&]extension=m3u8/i.test(url)) return "hls";
  if (path.endsWith(".ts") || /[?&]extension=ts/i.test(url)) return "ts";
  return kind === "live" ? "ts" : "native";
}

// ---------------------------------------------------------------- serveur Jellyfin / Emby

const mediaClients = new Map<string, MediaApi>();

/** Client gardé par source (la connexion est réutilisée d'un titre à l'autre). */
export async function mediaClientFor(source: Source): Promise<MediaApi> {
  const key = `${source.id}|${source.server}|${source.username}|${source.password}`;
  let c = mediaClients.get(key);
  if (!c) {
    const creds = { server: source.server, username: source.username, password: source.password };
    const t = await currentTransport();
    c = source.type === "plex" ? new PlexClient(t, creds) : new MediaClient(t, creds);
    mediaClients.set(key, c);
  }
  return c;
}

/** Identifiant sur le serveur de l'élément à jouer : lien de la cible, sinon relu dans le catalogue (film) ou dans la fiche de la série (épisode). */
export async function mediaItemIdOf(source: Source, t: PlayTarget): Promise<string | null> {
  if (isMediaLink(t.url)) return parseMediaLink(t.url);
  if (t.kind === "movie") {
    const url = (await db.movies.where("[sourceId+streamId]").equals([t.cid, t.refId]).first())?.url;
    return url ? parseMediaLink(url) : null;
  }
  if (t.kind !== "episode" || t.seriesId == null) return null;
  const info = (await db.details.get(`series:${t.sourceId}:${t.seriesId}`))?.json as { media?: Array<{ id: number; url: string }> } | undefined;
  const hit = info?.media?.find((e) => e.id === t.refId)?.url;
  if (hit) return parseMediaLink(hit);
  // Fiche absente (reprise depuis l'historique) : épisodes relus sur le serveur.
  const row = await db.series.where("[sourceId+seriesId]").equals([t.cid, t.seriesId]).first();
  if (!row?.portalId) return null;
  const eps = await (await mediaClientFor(source)).episodes(row.portalId);
  return eps.find((e) => numericId(e.id) === t.refId)?.id ?? null;
}

export interface MediaPlay {
  candidates: Candidate[];
  /** Reprise (secondes) : position du serveur d'abord, sinon position locale. */
  resumeAt?: number;
}

/** Lecture d'un élément du serveur : directe, puis HLS (le serveur remuxe ou transcode) ; reprise lue sur le serveur. */
export async function mediaPlayback(source: Source, t: PlayTarget): Promise<MediaPlay | null> {
  const id = await mediaItemIdOf(source, t);
  if (!id) return null;
  const { urls, item } = await (await mediaClientFor(source)).playback(id);
  const resume = resumeSeconds(item, t.startAt);
  return {
    candidates: [
      { url: urls.direct, format: "native", label: (item?.container ?? "direct").toUpperCase() },
      { url: urls.hls, format: "hls", label: "HLS" },
    ],
    resumeAt: resume && resume > 20 ? resume : undefined,
  };
}

// ---------------------------------------------------------------- partage NAS (bureau)

/** Chemin relatif (dans le dossier monté) du fichier à jouer : lien de la cible, sinon relu dans le catalogue (film) ou la fiche de la série (épisode). */
export async function nasRelOf(source: Source, t: PlayTarget): Promise<string | null> {
  if (isNasLink(t.url)) return parseNasLink(t.url);
  if (t.kind === "movie") {
    const url = (await db.movies.where("[sourceId+streamId]").equals([t.cid, t.refId]).first())?.url;
    return url ? parseNasLink(url) : null;
  }
  if (t.kind !== "episode" || t.seriesId == null) return null;
  const info = (await db.details.get(`series:${t.sourceId}:${t.seriesId}`))?.json as { media?: Array<{ id: number; url: string }> } | undefined;
  const hit = info?.media?.find((e) => e.id === t.refId)?.url;
  return hit ? parseNasLink(hit) : null;
}

/** Lecture d'un fichier du partage : le fichier d'origine servi par le proxy local, par plages (recherche instantanée). */
export async function nasCandidate(source: Source, t: PlayTarget): Promise<Candidate | null> {
  const rel = await nasRelOf(source, t);
  if (!rel) return null;
  const url = await nasPlayUrl(source.server.trim(), rel);
  if (!url) return null;
  const ext = rel.slice(rel.lastIndexOf(".") + 1).toUpperCase();
  return { url, format: "native", label: ext };
}

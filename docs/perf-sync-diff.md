# Perf : synchro de playlist par diff + ETag (branche perf/sync-diff)

Objectif : le chargement/resynchro d'une playlist M3U ne réécrit plus tout le
catalogue. Une playlist inchangée ne coûte plus aucune écriture (304), une
playlist peu modifiée n'écrit que le delta. Effet attendu : 10-30 s → 1-2 s
sur les resynchronisations de grandes playlists (30-50 000 chaînes).

## Ce qui a été modifié

| Fichier | Modification |
|---|---|
| `data/m3u/EtagStore.kt` (nouveau) | `EtagStore` (ETag / Last-Modified par URL, persisté) et `M3uFetch` (résultat avec support 304). |
| `data/m3u/M3uParser.kt` | Nouvelle surcharge `fetch(url, providerId, etagStore)` : envoie `If-None-Match` / `If-Modified-Since` ; sur 304, `M3uFetch.result == null` (aucun parse, aucune écriture). L'ancienne surcharge reste inchangée pour les autres appelants. |
| `data/repo/CatalogDiff.kt` (nouveau) | `ChannelFingerprint`, `ChannelDiffDao` (lecture des empreintes + suppressions ciblées, même table `channel`) et `CatalogDiff.plan` : clé d'identité = `tvg-id` sinon URL ; produit insert / update / delete ; `id` et `remoteId` Room des lignes conservées, donc favoris, programmes EPG et numéros survivent. |
| `data/db/UltraDb.kt` | Enregistrement du nouveau DAO : `abstract fun channelDiffDao()`. Pas de migration : aucune entité ni colonne ajoutée, version inchangée (25). |
| `data/repo/ProviderRepository.kt` | `syncM3u` : (1) téléchargement avec reprise conditionnelle, retour anticipé sur 304 en marquant la partie LIVE synchronisée ; (2) avant écriture, diff via `CatalogDiff` ; (3) la transaction n'efface plus tout : suppressions ciblées par `id`, insert du delta, reconstruction FTS seulement s'il y a eu des écritures. `EtagStore` injecté avec valeur par défaut (aucun appelant ni test cassé). |

Comportements conservés : `CatalogGuard` (rien n'est effacé si la liste
s'effondre), filtrage des catégories / langues / masquées, `ChannelSeq`,
réinjection des chaînes manuelles, transaction atomique unique.

## Ce qui reste à modifier (prochaines étapes)

1. **Zapping : préchargement du voisin** (`PlaybackSession.kt`) — le plus gros
   écart avec TiviMate. Aujourd'hui un seul moteur vivant, `release()` avant
   chaque ouverture : chaque zap détruit et recrée le décodeur. À faire : une
   instance « fantôme » de Media3 qui prépare le MediaSource de la chaîne
   voisine pendant la lecture, puis échange des deux instances au zap.
2. **Diff sur Xtream** (`syncAll`, partie `get_live_streams`) : même schéma
   `fingerprints` + `CatalogDiff`, clé = `epg_channel_id`.
3. **TTL du direct M3U** (`SyncPolicy.ttl`) : 6 h → 24 h (ou réglable), le
   coût d'une resynchro étant devenu négligeable avec le diff.
4. **ETag pour le XMLTV** (`XmltvParser`) : même reprise conditionnelle sur
   `xmltv.php` (le prefetch existe déjà, il manque le 304).
5. **Chaînes masquées manuellement** : vérifier que `HiddenChannelsStore` ne
   génère pas de faux `toDelete` (les masquées sont filtrées de `incoming` ;
   les exclure explicitement de `toDelete` si nécessaire).
6. **Réglages SQLite** (`UltraDb`) : vérifier `journal_mode=WAL` +
   `synchronous=NORMAL` pour accélérer les gros lots sur eMMC.
7. **Fenêtre EPG paramétrable** (`XmltvParser.defaultWindow`) : aujourd'hui
   fixe -2 h / +24 h, ce qui limite le guide/catch-up au-delà d'un jour.

## Test

- `M3uParserTest` : inchangé (le parseur ne change pas).
- À ajouter : test de `CatalogDiff.plan` (1 ajout, 1 modif, 1 suppression,
  3 inchangées → plan (+1, ~1, −1, unchanged=3), id Room conservé).
- Mesure : synchro forcée sur une playlist réelle, chronomètre avant/après ;
  logs `Diff: +… ~… −… =…` dans le flux de progression.

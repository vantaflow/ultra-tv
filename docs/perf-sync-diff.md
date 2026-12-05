# Perf : synchro de playlist M3U par différences + reprise conditionnelle

Objectif : une resynchro de playlist M3U ne réécrit plus tout le catalogue.

- **Playlist inchangée** (le serveur répond 304 à `If-None-Match` / `If-Modified-Since`) : rien n'est téléchargé, lu ni écrit. Seulement si les réglages qui filtrent l'écriture (catégories actives et verrouillées, langues, chaînes masquées, code parental) sont les mêmes qu'à la dernière écriture : une catégorie réactivée retrouve ses chaînes même si la playlist n'a pas bougé.
- **Playlist peu modifiée** : seules les chaînes ajoutées, modifiées ou disparues sont écrites (comparaison ligne à ligne par `remoteId`, clé unique en base). L'id Room des chaînes gardées ne change pas (favoris, guide). L'index de recherche n'est reconstruit en bloc qu'au-delà de 2 000 lignes écrites ; en dessous, il est tenu à jour.
- Inchangés : garde anti-effacement (`CatalogGuard`), filtrage catégories / langues / masquées, numérotation `ChannelSeq`, chaînes manuelles (jamais supprimées par le diff, réinjectées), transaction unique.

| Fichier | Rôle |
|---|---|
| `data/m3u/EtagStore.kt` | Validateurs HTTP + clé des réglages par source (SharedPreferences ; en mémoire dans les tests). |
| `data/m3u/M3uParser.kt` | `fetchConditional` : en-têtes conditionnels, 304 → aucun parse. |
| `data/repo/CatalogDiff.kt` | `ChannelDiffDao` et `CatalogDiff.plan` (à écrire / à supprimer / inchangées). |
| `data/repo/ProviderRepository.kt` | `syncM3u` : 304 sûr, diff, écriture du delta. |

Pistes suivantes : même diff pour le direct Xtream, reprise conditionnelle du XMLTV.

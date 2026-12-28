# Changelog

Format inspiré de [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/). Versions suivant `VERSION`.

Chaque version Android peut finir par une sous-section `### In English` : quelques puces courtes en anglais, reprises en tête des notes de la release GitHub (« English summary ») par `.github/release-notes.sh` ; le reste de la section y figure en français. Uniquement des puces sous ce titre, sans autre sous-titre.

## [Non publié] (Android)

### Corrigé
- Fiche d'un film sur tablette : l'affiche s'affiche en entier à gauche, au lieu d'un détail très agrandi de l'image de fond (#353).

## [1.3.88] — 2026-12-27 (Android)

### Technique
- Mise à jour des dépendances (Dependabot) : Bump com.google.zxing:core from 3.5.4 to 3.6.0 in /android-native in the android-mineures group (#366).

## [1.3.87] — 2026-12-27 (Android)

### Ajouté
- Menu latéral personnalisable (TV et tablette) : Réglages › Affichage › « Rubriques du menu latéral » masque les entrées dont on ne se sert pas. Accueil et Réglages restent toujours visibles (#347).
- Une seule ligne par chaîne dans le Direct, en option : Réglages › Affichage › « Regrouper les qualités d'une chaîne ». La ligne garde sa place et son numéro et montre la meilleure qualité. « Tout », les Favoris et le Guide ne sont pas regroupés (#347).
- Changer de qualité sans quitter le direct : panneau « Lecteur » du lecteur, regroupement activé ou non (#347).
- Guide TV jusqu'à 7 jours, en option : Réglages › Synchronisation › « Étendue du guide », 24 h (par défaut), 3 jours ou 7 jours à venir selon ce que le fournisseur envoie. « 7 jours » garde aussi jusqu'à 15 jours passés pour les chaînes avec replay (#341).
- Reprendre un épisode ou le revoir depuis le début : appui long sur un épisode commencé. Sur un épisode pas commencé, l'appui long télécharge comme avant à la télécommande (#342).
- Catégories du Direct en colonne sur tablette, en option : liste verticale à gauche au lieu des étiquettes en haut (#347).

### Corrigé
- Accueil vide au démarrage pendant plusieurs dizaines de secondes sur une box modeste, surtout en rouvrant l'appli après plusieurs jours : l'ancien guide était effacé en une seule fois et bloquait la base. Il l'est maintenant par petits lots.
- Un épisode vu en entier ne pouvait plus être revu : il reprenait à sa toute fin et passait aussitôt au suivant. Un film ou un épisode terminé repart maintenant du début (#342).
- Guide : seuls les jours qui ont des programmes sont proposés. « Après-demain » était toujours affiché et toujours vide (#341).
- Guide complémentaire limité aux prochaines 24 h : il suit maintenant l'étendue choisie. Avec 3 ou 7 jours, il prolonge aussi les chaînes dont le fournisseur n'envoie qu'une journée, sans remplacer ses programmes (#341).
- Adresse de source saisie sans « http:// » : elle est complétée au lieu d'être refusée, comme sur le bureau (Xtream, M3U, Stalker) (#353).
- Réglages à la télécommande : après avoir fermé une fenêtre de choix, la sélection revient sur la ligne ouverte au lieu de repartir dans la colonne de gauche.

### In English
- Finished episodes and movies start over instead of jumping to the next one. Long-press a started episode to resume, start over or download.
- TV guide: choose 24 h, 3 days or 7 days ahead (Settings › Sync).
- New display options: hide side menu items, group a channel's qualities, Live categories in a column on tablets.
- Home screen no longer stays empty for a long time on low-end boxes while the old TV guide is being cleaned up.
- Switch channel quality inside the player. Server addresses are accepted without http://.

## [Bureau 1.2.80] — 2026-12-28

### Corrigé
- User-Agent et Referer d'une source ignorés pendant la lecture en direct (HLS et MPEG-TS) : le fournisseur recevait toujours celui de VLC, et ceux qui le refusent renvoyaient une erreur 403. Ils sont maintenant transmis, comme pour la synchro. Les portails Stalker en profitent aussi (#368).
- Les mentions RAW, HEVC, HDR, 50/60 FPS, LQ et BACKUP étaient retirées du nom des chaînes sans être affichées : les versions d'une même chaîne se confondaient. Elles sont affichées à côté de la qualité dans le Direct, les Favoris, la Recherche et le lecteur, comme sur Android (#343).

## [1.3.86] — 2026-12-05 (Android)

### Amélioré
- Resynchro des playlists M3U beaucoup plus rapide. Playlist inchangée (le serveur le signale) et mêmes réglages : rien n'est téléchargé ni écrit. Playlist peu modifiée : seules les chaînes ajoutées, modifiées ou disparues sont écrites, au lieu de tout le catalogue. Favoris et guide restent rattachés aux chaînes gardées (#335, reprise de #332).

### Corrigé
- Réglages › Synchronisation › « Quand mettre à jour » : les choix avaient chacun un fond arrondi et un fond plus clair pour le choix coché, et on voyait le fond de la carte entre les lignes. Dans une carte de réglages, ils s'affichent maintenant à plat comme les autres lignes. Le choix coché reste marqué par la coche et sa couleur.

### In English
- Much faster M3U playlist resync: an unchanged playlist is skipped, a lightly changed one only writes the channels that changed.
- Settings › Sync › "When to update": options no longer show their own rounded backgrounds inside the settings card.

## [1.3.85] — 2026-12-05 (Android)

### Corrigé
- Suppression de profil sans effet, appli qui ne répond plus au choix du profil : sur une box modeste, la purge du contenu des catégories désactivées (des dizaines de milliers de films en un seul effacement) gardait la base verrouillée plusieurs minutes après chaque synchro, et toute autre écriture attendait derrière. La purge se fait maintenant par petits lots, hors transaction, et la base reste disponible entre deux lots.
- Profil « Principal » qui revenait après sa suppression : le « Principal » créé automatiquement par une installation neuve, daté du jour, l'emportait sur la suppression faite sur un autre appareil. Il compte maintenant comme le plus ancien, comme sur le bureau, et une suppression n'est plus annulée.

### In English
- Profile deletion not taking effect, and the app not responding when picking a profile, on low-end boxes: purging disabled categories locked the database for minutes. It now runs in small batches.
- A deleted "Principal" profile no longer comes back when another device is freshly installed.

## [1.3.84] — 2026-12-03 (Android)

### Ajouté
- Sous-titres : deux positions de plus, « Plus haut » et « Très haut » (Lecteur › Sous-titres › Position) (#329, #330).

### Corrigé
- Sous-titres trop bas et en partie coupés, même en position « Haut », avec le lecteur intégré : la position choisie ne déplaçait que les sous-titres texte simples. Ceux que le flux place lui-même (ligne imposée, sous-titres en image DVB/PGS) restaient en bas de l'image, parfois rognée par la TV. La hauteur choisie remonte maintenant toute la zone des sous-titres (#329, #330).

### In English
- Subtitles: two new, higher positions, "Higher" and "Very high".
- Subtitles too low or cut off even on "High" (built-in player): the chosen height now lifts the whole subtitle area, including subtitles positioned by the stream and image-based subtitles.

## [1.3.83] — 2026-12-02 (Android)

### Ajouté
- VPN WireGuard intégré (Réglages › Lecture › Réseau privé) : seule Ultra TV passe par le tunnel, le reste de l'appareil n'est pas touché. La configuration vient du fournisseur VPN de l'utilisateur ou de son propre serveur : import depuis le téléphone (page « Envoyer à mon appareil », type « VPN WireGuard », texte collé ou fichier .conf), depuis un fichier .conf sur l'appareil, ou collée directement. Elle est chiffrée sur l'appareil (clé de l'Android Keystore) et la clé privée n'est jamais affichée. Le VPN est rallumé au lancement s'il était activé, après l'affichage du premier écran et avant la synchro. Une box sans fenêtre système d'autorisation VPN affiche un message clair.
- Bandeau d'erreur d'une source (identifiants refusés, serveur injoignable…) : bouton « Masquer ». L'alerte ne revient plus pour cette erreur de cette source, jusqu'à ce qu'une synchro réussisse de nouveau.
- Réglages › Sources › une source › « Désactiver cette source » : la source est gardée (identifiants, partage) mais n'est plus synchronisée, ne déclenche plus d'alerte et disparaît du catalogue, de la recherche et des choix de source. « Réactiver cette source » la resynchronise. Au moins une source reste active. Réglage propre à l'appareil.
- TV en direct : pause et retour arrière sur les chaînes HLS et DASH lues par le lecteur intégré, dans la fenêtre de retour arrière que propose la chaîne (sauts de 30 s, « Retour au direct ») ; pause simple sur les chaînes HLS sans fenêtre. Aucun tampon ni seconde connexion au fournisseur (#314).

- Lecteur (direct) : le bandeau affiche la qualité réellement reçue, mesurée sur le flux (SD, HD, FHD, 4K, 8K), et sa cadence (« FHD · 50 fps »). Dans la liste du Direct, la pastille d'une chaîne déjà regardée reprend cette mesure au lieu de ce qu'annonce son nom (#312, #323).

### Modifié
- Démarrage plus rapide : le rafraîchissement du Guide, la synchro cloud et deux mises à jour internes de la base attendent l'affichage du premier écran. Ils bloquaient la lecture des réglages et des sources au lancement (jusqu'à plusieurs dizaines de secondes sur certaines box) (#316).
- Synchro plus légère : l'index de recherche des chaînes est reconstruit une seule fois à la fin au lieu de ligne par ligne, l'import du Guide rafraîchit l'écran environ 5 fois moins souvent, et le nombre de requêtes simultanées et le délai de connexion s'adaptent à la box et au réseau (#317).

- Réglages › VPN : une seule ligne « Configuration WireGuard », qui ouvre les choix d'import (téléphone, fichier, collage) et « Supprimer » ; la section est visible aussi au niveau Simple (#320, #321).
- Mises à jour internes : Gradle 9.9.3, Compose BOM 2026.11.01, LibVLC 3.7.8, plugin Android 9.5.3 (#322).

### Corrigé
- Source active : un passage par un profil qui ne voit pas la source choisie (ou l'écran « Qui regarde ? » au lancement) la remplaçait définitivement par une autre. Chaque profil retient maintenant sa source choisie à la main et la retrouve en revenant (#327).
- VPN : « Connecté » n'apparaît plus qu'après la réponse du serveur ; sans réponse en 20 s (clé refusée, serveur hors ligne), le tunnel est coupé et « Le serveur VPN ne répond pas » s'affiche, au lieu de bloquer toutes les chaînes. Un autre « VPN permanent » réglé sur l'appareil (même déconnecté) est signalé, puisqu'Android refuse alors tout nouveau VPN (#325).
- Box Android TV sans sélecteur de fichiers ou sans fenêtre d'autorisation VPN : « Importer un fichier .conf » et l'activation du VPN expliquent que l'appareil ne le permet pas, au lieu de ne rien faire ou d'annoncer un refus (#321).
- Gels de l'appli (« ne répond pas ») avec le lecteur VLC : la position, la durée et les pistes ne sont plus demandées au lecteur depuis le fil principal, et ses bibliothèques se chargent en arrière-plan (#318).
- Films et séries en double dans les rangées de l'accueil chez certains fournisseurs : un nom écrit « Titre - 2026 [MULTI-SUB] » n'était pas reconnu comme le même titre que « Titre (2026) », et une copie sans année (« Titre - ») restait à part de la copie datée. Les deux forment maintenant une seule carte, sauf si plusieurs années existent pour ce titre (homonymes). Les clés déjà enregistrées sont recalculées une fois en tâche de fond.

### In English
- Each profile now keeps its chosen source: switching profiles no longer replaces it for good (#327).
- VPN: shows "Connected" only once the server answers; a silent server turns the tunnel off after 20 s instead of blocking every channel. Another always-on VPN on the device is reported (#325).
- Player (live): the info bar shows the quality actually received (SD to 8K) and its frame rate; channel badges in Live TV use the measured quality once a channel has been watched (#323).
- Faster startup: guide refresh, cloud sync and internal database updates now wait for the first screen (#316).
- Lighter sync: faster channel indexing, fewer screen refreshes while importing the guide, network-aware parallel requests and timeouts (#317).
- Live TV: pause and rewind on HLS/DASH channels that offer a rewind window (#314).
- Fixed app freezes ("not responding") with the VLC player (#318).
- Built-in WireGuard VPN for the app only (Settings › Playback › Private network): import your provider's .conf from your phone, a file or by pasting it; the rest of the device is not affected.
- Fixed duplicate movies and series in home rows with providers that write names like "Title - 2026 [MULTI-SUB]" or omit the year on one copy.
- Source error banner: new "Hide" button; the alert stays hidden until that source syncs successfully again.
- Settings › Sources: a source can be disabled without deleting it (no sync, no alerts, hidden everywhere) and enabled again later.

## [1.3.82] — 2026-12-02 (Android)

### Corrigé
- Films et Séries (télé) : l'affiche focalisée, agrandie, était coupée par le bord de la grille (première et dernière colonnes, première ligne, ligne du haut après défilement) depuis le passage de la grille en pleine largeur. La grille garde maintenant la place de l'agrandissement, et l'affiche focalisée passe au-dessus de ses voisines (#308, #309).

### In English
- Movies and Series (TV): the focused, enlarged poster is no longer cut off by the edges of the grid (#308, #309).

## [1.3.81] — 2026-12-01 (Android)

### Modifié
- Films et Séries (télé, affichage « liste + grille ») : les catégories passent en bande horizontale au-dessus de la grille, qui prend toute la largeur (7 affiches par ligne en mode Auto au lieu de 5). ◀ ▶ parcourent les catégories, ▼ entre dans la grille, ▲ depuis la première ligne revient à la catégorie choisie, Retour ramène à la bande (#304).
- Versions d'un même titre : un film ou une série proposé par la source en plusieurs copies (qualités, langues…) n'apparaît plus qu'une fois dans les rangées, les grilles et la recherche. La fiche montre une rangée « Version » pour choisir la copie (choix retenu par profil) ; lecture, reprise, historique, téléchargements et Trakt suivent la copie choisie. Les titres déjà enregistrés sont regroupés en tâche de fond après l'ouverture du premier écran (base de données en version 25) (#306).

### Corrigé
- Sport : NBA, NHL, NFL et MLB affichaient des calendriers presque vides (un seul match par appel chez la source gratuite, souvent indisponible). Calendriers, scores en direct, classements et feuilles de match sont maintenant lus chez ESPN depuis l'appareil, le serveur restant en secours (#305).
- Sport : nouveaux onglets Hockey, Football américain et Baseball ; les matchs écrits « Équipe A at Équipe B » ou « A @ B » dans le guide sont reconnus (#305).

### In English
- Movies and Series (TV, list + grid view): categories now sit in a horizontal strip above a full-width poster grid (7 posters per row in Auto) (#304).
- Duplicate titles (same movie or series in several qualities) now show as a single card in rows, grids and search; pick the version from the details page (#306).
- Sports: NBA, NHL, NFL and MLB schedules, live scores, standings and match sheets now load in full (they were nearly empty) (#305).
- Sports: new Hockey, American football and Baseball tabs; "Team A at Team B" and "A @ B" listings are recognized (#305).

## [1.3.80] — 2026-11-29 (Android)

### Corrigé
- Chaînes dont le lien n'a pas d'extension et redirige vers un flux HLS (par exemple les chaînes RAI, via leur « relinker ») : elles affichaient « Ce format ne peut pas être lu ». Sur cette erreur, le lecteur réessaie une fois en HLS, à la même position (#297).

### In English
- Channels whose link has no extension and redirects to an HLS stream (e.g. RAI channels) no longer fail with "This format cannot be played" (#297).

## [Worker] — 2026-11-24

### Ajouté
- Tableau de bord › Sources : bouton « Modifier » sur chaque source Xtream, M3U ou Stalker (sauf celles d'un revendeur) : type, nom, adresse complète, identifiant, mot de passe et MAC, chargés à l'ouverture du volet (jamais écrits dans la page). Même type : la source est mise à jour en place sur les appareils (favoris et réglages gardés). Autre type (M3U → Xtream…) : elle est remplacée, avec les mêmes appareils affectés. Les boutons de la carte restent alignés, le volet ouvert s'affiche dessous. Passer de M3U à Xtream découpe le lien de playlist (`get.php?username=…&password=…`) : serveur, identifiant et mot de passe vont chacun dans leur champ ; l'inverse reconstruit le lien.
- Tableau de bord › source Xtream › Catégories favorites : champ de recherche (sans tenir compte des accents ni des majuscules) et onglets Tout / Direct / Films / Séries avec le nombre de catégories (#249). Une catégorie cochée puis masquée par le filtre reste enregistrée.

### Modifié
- Alertes : traduction automatique par un modèle de langage (Llama 3.3 70B, Workers AI, gratuit), plus naturelle ; m2m100 reste en secours. Une alerte saisie dans une autre langue que l'anglais est désormais traduite en anglais aussi (les appareils en anglais recevaient le texte source).

### In English
- Dashboard › Sources: new "Edit" button to change everything in a source (type, name, full address, credentials, MAC), including switching M3U ↔ Xtream ↔ Stalker; devices pick it up at their next sync.
- Dashboard favourite categories: search box and All / Live / Movies / Series tabs (#249).
- Alerts are auto-translated by an LLM (free Workers AI), English included when the alert is written in another language.

## [Site] — 2026-11-23

### Ajouté
- Maquettes de la refonte façon streaming (24 écrans, export autonome) en ligne sur `/maquettes/`.

### Modifié
- Bouton flottant « Me soutenir » : la section Soutenir s'ouvre en fenêtre par-dessus la page (Fermer, Échap ou clic à côté), sans faire défiler jusqu'en bas. Rien n'est déplacé ni dupliqué : les boutons PayPal déjà chargés servent tels quels. Sans JavaScript, le lien mène toujours à la section.

## [Worker et site] — 2026-11-23

### Ajouté
- Dons : page de remerciement `/donate/merci` (fr, en, es, ar, pl ; non indexée). Le don mensuel y mène après l'accord PayPal, depuis `/donate` et depuis le site vitrine (`?m=1` ajoute la ligne sur la résiliation) ; elle sert aussi d'URL de retour au bouton PayPal et au lien de paiement. Liens « Retour au site Ultra TV » et « Faire un autre don ».
- Dons ponctuels : la carte bancaire est signalée clairement. Le bouton hébergé la propose sous le nom « Checkout » ; une ligne l'indique, et le lien de secours devient « Payer par carte bancaire ou PayPal » (sa page affiche « Carte bancaire »).
- Dons : lien PayPal.Me (paypal.me/pitivi) en plus, sur `/donate` et dans la section Soutenir du site.

## [1.3.79] — 2026-11-26 (Android)

### Corrigé
- Heure du Maroc : le Maroc est revenu à l'heure GMT le 20 septembre 2026, mais beaucoup de box gardent l'ancienne règle (GMT+1). L'horloge, le Guide, le lecteur, les rappels et le Replay avaient une heure d'avance ; l'appli applique maintenant GMT. Une box déjà à jour n'est pas touchée.
- Démarrage lent sur les box peu puissantes : l'écran « Le démarrage est bloqué » n'apparaît plus qu'après 30 secondes au lieu de 12 (l'appli finissait souvent par s'ouvrir seule), et la synchronisation de démarrage attend que le premier écran soit affiché.
- « Réinitialiser les données locales » demande une confirmation et, sur un appareil non associé au cloud, prévient que les sources, favoris et réglages seront perdus. Après réinitialisation, l'appli redémarre vraiment (elle pouvait planter ensuite avec « Database is closed »).
- Box Android 7 : le rappel « appui long pour quitter » ne fait plus planter l'appli.

### Technique
- Télémétrie : détail du démarrage (élément en retard, durée avant le premier écran).

### In English
- Morocco time: the app now uses GMT in Morocco (back to GMT since 20 September 2026) even on boxes whose time zone data still says GMT+1; clock, Guide, player, reminders and Replay were one hour ahead.
- Slow boxes: the "Startup is stuck" screen now waits 30 seconds, and the startup sync waits for the first screen.
- "Reset local data" asks for confirmation and warns when sources would be lost; the app now restarts properly afterwards.
- Android 7 boxes: no more crash on the "hold Back to exit" hint.

## [1.3.78] — 2026-11-26 (Android)

### Ajouté
- Recherche : rangée « Acteurs et réalisateurs ». Taper au moins 3 lettres d'un nom (sans tenir compte des accents ni des majuscules) propose les personnes citées dans les distributions de la playlist, et, sur un appareil appairé, celles trouvées sur TMDB qui ont des titres dans la playlist. Elle ouvre la page de la personne. Le profil Enfants et les catégories masquées ou verrouillées sont respectés, sur la page personne aussi.
- Direct : deux réglages par profil dans Réglages › Affichage, sous « Afficher les numéros ». « Numérotation des chaînes » : Automatique (comme avant), Numéros de la source ou Continue (1, 2, 3… sur les catégories visibles du profil). « Tri des chaînes » : Ordre de la source (comme avant), Par numéro, A → Z ou Dernières regardées en premier. Le numéro choisi s'affiche partout (Direct, Guide, bandeau du lecteur, favoris) et sert à la saisie à la télécommande. Le Guide garde l'ordre de la source ; l'ordre personnel (« Déplacer ») l'emporte sur le tri.

### Modifié
- Stalker : synchronisation plus rapide. Les pages du portail sont demandées en continu (4 à 6 à la fois selon l'appareil et le réseau) au lieu de paquets de 3, et les films et séries s'affichent catégorie par catégorie pendant la lecture. Une catégorie en échec garde son contenu précédent.
- Télémétrie : durée de chaque synchronisation (Direct, films, séries) pour mesurer les lenteurs signalées.

### In English
- Search: new "Actors & directors" row (3+ letters, accent-insensitive), from the playlist's cast lists and TMDB on paired devices; Kids profile and hidden categories respected.
- Live TV: per-profile channel numbering (automatic, provider numbers, continuous) and sorting (provider order, by number, A→Z, recently watched first) in Settings › Display.
- Stalker: faster sync, with movies and series appearing category by category while loading.

## [1.3.77] — 2026-11-24 (Android)

### Ajouté
- De retour : rubrique « Replay » dans le menu latéral, après le Guide (téléphone et tablette : rail latéral et « Plus ») : les chaînes de la source active qui ont une archive (Xtream, M3U avec rattrapage), filtrables par catégorie, puis le jour (aujourd'hui, hier… jusqu'à la durée d'archive de la chaîne, 7 jours au plus) et la liste des programmes passés de ce jour (heure, titre, durée, description). OK lit le programme depuis le début ; un programme sorti de l'archive est grisé « Indisponible ». Le profil est respecté : catégories masquées ou désactivées absentes, chaînes et catégories verrouillées derrière le code parental, adultes exclus du profil Enfants. L'entrée n'apparaît que si la source propose une archive ; sinon l'écran l'explique. Lien direct `ultratv://replay`. Elle était dans la pré-version 1.3.75-rc1 mais pas dans les versions 1.3.75 et 1.3.76.
- Mode simple : « Soutenir Ultra TV » apparaît aussi dans ses réglages (cœur, avant « Tous les réglages »). Même comportement que Réglages › À propos : QR code PayPal sur TV, lien de paiement direct sur téléphone et tablette.

### Corrigé
- Synchro : la barre de progression ne recule plus quand plusieurs catégories de films ou de séries sont lues en même temps (par exemple 40 % puis 33 % sur un portail Stalker).
- Textes passés sur deux lignes (tuile « Guide TV », noms de chaînes longs…) : interligne proportionné à la taille du texte, plus de grand vide entre les deux lignes sur TV.
- Accueil : l'heure est de nouveau calée au bord droit du bandeau de salutation.

### In English
- Replay is back in the side menu (it was in the 1.3.75-rc1 pre-release but missing from 1.3.75 and 1.3.76).
- Simple mode: "Support Ultra TV" (PayPal QR code on TV, direct link on phones) is now in the simple-mode settings too.
- Sync: the progress bar no longer goes backwards while several movie or series categories are read in parallel.
- Two-line texts no longer show a large gap between lines on TV; the home clock is right-aligned again.

## [1.3.76] — 2026-11-23 (Android)

### Ajouté
- Dons : PayPal seul (Ko-fi et Liberapay retirés partout). Réglages › À propos › Soutenir Ultra TV ouvre le lien de paiement PayPal (montant libre, PayPal ou carte) sur téléphone et tablette ; sur TV, le QR code (généré sur l'appareil) y mène. Cette page et le site vitrine (section Soutenir) : bouton PayPal hébergé du compte Business (montant libre, PayPal ou carte bancaire, réglé dans le tableau de bord PayPal), lien de paiement PayPal en secours ; choix « Une fois / Chaque mois » : dons mensuels de 3, 5 ou 10 € par abonnement PayPal (résiliables depuis le compte PayPal). Tableau de bord, README et bouton Sponsor : PayPal seul.
- Catégories favorites (#249, avec la modification depuis le tableau de bord web) : une étoile dans Réglages › Catégories marque ou démarque une catégorie du Direct, des Films ou des Séries ; les favorites remontent en tête des listes de catégories (avec ★), les autres gardent leur ordre personnalisé. Partagées entre appareils par le champ `favCats` des réglages d'affichage ; un appareil qui ne l'a pas lu n'efface jamais les favorites du compte.

### Modifié
- Interface TV : « Grande » et « Très grande » passent à x1,15 et x1,3 (comme le texte) ; « Petite » et « Normale » inchangées. Le menu de gauche suit la taille du texte (hauteur des entrées, largeur déployée) au lieu d'être écrasé.
- Lecteur en direct : l'action « Ma liste » est renommée « Favoris », comme la rubrique qu'elle ouvre (les fiches film et série gardent « Ma liste »).

### Corrigé
- Écran noir permanent après le passage de la pré-version 1.3.75-rc1 à la 1.3.75 : la base locale rétrogradée (25 → 24) était reconstruite sans profil par défaut, donc « Qui regarde ? » et les préférences n'émettaient jamais. Le profil Principal est désormais recréé à chaque ouverture s'il manque (les appareils déjà touchés sont réparés au lancement suivant).
- Premier écran : plus jamais un écran vide. Au bout de 3 s, l'écran de chargement ; au bout de 12 s, un écran d'erreur avec « Réessayer » et « Réinitialiser les données locales » (la configuration revient du cloud). Une exception dans les flux de démarrage est journalisée et donne une valeur de repli au lieu d'un blocage.
- Accueil TV : « Votre catalogue se charge… » n'apparaît que pendant une synchronisation réelle ; une source sans film ni série (direct seul, M3U) n'affiche plus ce message indéfiniment.
- Couleur d'accent : le schéma Material ne teinte plus les surfaces avec l'accent (surfaceTint neutralisé) ; l'accent reste réservé au focus, aux sélections et aux progressions.

### Technique
- Numéro de version interne (versionCode) : une pré-version -rcN est désormais strictement inférieure à la stable du même numéro (major×1 000 000 + minor×10 000 + patch×100 + rcN, ou 99 pour une stable ; 1.3.76-rc1 → 1037601, 1.3.76 → 1037699), tous supérieurs à celui de la 1.3.75 (10375). La mise à jour automatique (sans base de données) est inchangée.

### In English
- Fixes the permanent black screen after updating from the 1.3.75-rc1 pre-release to 1.3.75 (the app now recreates its default profile); the first screen is never blank again (loading screen, then an error screen with Retry / Reset).
- Donations: PayPal only (Ko-fi and Liberapay removed). Settings › About › Support Ultra TV opens the PayPal payment link; on TV, the QR code leads to it. The /donate page and the website offer one-time and monthly donations (3, 5 or 10 €).
- Favourite categories (#249): star a Live, Movies or Series category in Settings › Categories (or from the web dashboard); favourites move to the top of the lists.
- TV: "Large" and "Extra large" interface sizes now scale like the text (x1.15 / x1.3), and the side menu grows with the text size.
- Home: "Your catalog is loading…" only shows during a real sync (no more endless message for live-only sources).
- Live player: "My list" is renamed "Favorites"; the accent colour no longer tints the whole theme.

## [1.3.75] — 2026-11-23 (Android)

### Technique
- Mise à jour des dépendances (Dependabot) : Bump the android-mineures group in /android-native with 7 updates (#254).

## [Non publié]

## [Bureau 1.2.79] — 2026-11-29

### Bureau
- Séries et films dont le son est converti (E-AC3, AC3, DTS) : changer de sous-titre ne fait plus passer à l'épisode suivant. Quand le fournisseur coupe le flux converti (une seule connexion autorisée alors que l'extraction du sous-titre en ouvre une seconde), la lecture repart de la même position au lieu de prendre la coupure pour la fin de l'épisode (#295). Au-delà de 3 coupures en 2 minutes, la lecture s'arrête sur une erreur.

## [Bureau 1.2.78] — 2026-11-24

### Bureau
- Direct sur ordinateur (flux MPEG-TS) : rattrapage du direct adouci. Le lecteur ne saute plus en avant dès 8 s de retard en ne gardant que 1,5 s de réserve (coupures et mises en mémoire tampon répétées sur Mac avec les serveurs qui envoient par à-coups) ; il ne rattrape plus qu'au-delà de 30 s, en gardant 6 s de réserve. Les conversions du bureau et la VOD ne changent pas.
- Accueil : aucune rangée (à la une, en direct, reprises, nouveautés, mieux notés, Trakt, nouveaux épisodes, sport) ne montre plus de contenu d'une catégorie masquée, verrouillée ou adulte ; un profil Enfants ne voit les catégories adultes nulle part (case « Profil Enfants » dans Réglages › Profils).
- Contrôle parental : verrou par catégorie entière (Réglages › Catégories, Direct, Films et Séries), code exigé partout où un contenu peut s'ouvrir (listes, guide, panneau des chaînes, recherche, favoris, fiches, reprise, zapping qui la saute) ; déverrouillé pour la session seulement.
- Abonnement : l'écran affiche l'adresse saisie par l'utilisateur, plus celle déclarée par le panneau du fournisseur.
- Thèmes : choix du thème et de la couleur d'accent en tête de Réglages › Affichage et dans l'assistant de première source.
- Affichage : « Taille de l'interface » de 90 % à 150 % (application de bureau).
- Groupes de chaînes personnalisés dans le Direct et le Guide, par profil et par source (créer, renommer, supprimer, ajouter une chaîne par clic droit ou le bouton « Groupes »).
- Réglages : niveaux Essentiel / Standard / Expert ; Expert d'office pour un utilisateur existant, Standard pour une installation neuve ; un réglage modifié reste toujours affiché.
- Rail latéral : sélecteur de source rapide quand le profil voit plusieurs sources.

### In English
- Live TV on desktop (MPEG-TS streams): gentler live catch-up, no more stuttering and repeated buffering on Mac with servers that send data in bursts.
- Home: no row shows content from a hidden, locked or adult category anymore; a Kids profile never sees adult categories.
- Parental control: lock whole categories, with the PIN required everywhere the content can be opened.
- Subscription screen shows the address you entered instead of the one declared by the provider's panel.
- Themes and accent colour, in Settings › Display and in the first-source wizard.
- Display: interface size from 90 % to 150 %.
- Custom channel groups in Live TV and the Guide, per profile and per source.
- Settings: Essential / Standard / Expert levels; a changed setting always stays visible.
- Side rail: quick source switcher when the profile sees several sources.

## [1.3.74] — 2026-11-23 (Android)

### Ajouté
- Réglages › Messages : bouton « Rafraîchir » en tête de la rubrique, qui va chercher tout de suite les annonces de l'équipe au serveur (télécommande et toucher). « Actualisation… » pendant l'appel (un seul appel à la fois), puis la liste à jour ; message clair hors ligne ou serveur injoignable, avec « Réessayer » ; « Dernière vérification : HH:MM » affichée (chiffres latins en arabe). Une annonce reçue ainsi suit les règles habituelles (affichée une fois par appareil, niveaux, ciblage version / appareil / langue) et fonctionne sans appairage ; la vérification automatique toutes les 15 minutes est inchangée.

### Modifié
- Releases GitHub : cinq fichiers de moins à chaque version (12 au lieu de 17) et des notes plus claires. Le tableau « Which file should I download? / Quel fichier télécharger ? » en tête dit quel APK prendre selon l'appareil, quels noms sont les mêmes fichiers (noms fixes pour les liens) et lesquels ignorer (mise à jour intégrée, sommes de contrôle) ; un résumé en anglais (`### In English` du CHANGELOG) précède les notes en français. Retirés : `UltraTV.apk.sha256` et les `.sha256` des noms fixes `UltraTV-arm64-v8a.apk`, `UltraTV-armeabi-v7a.apk`, `UltraTV-android7.apk` (lus par personne, couverts par `SHA256SUMS.txt`), et le `.dm` de l'APK android7 (profil Android 12+, jamais lu sous Android 7). Tous les autres noms restent publiés : la mise à jour intégrée de chaque version encore en circulation, Kairo, le Worker et les liens existants en dépendent.
- Écran d'accueil Android TV / Google TV : les films, séries et épisodes publiés (« Continuer à regarder », Nouveautés, Nouveaux films, Nouvelles séries, Top 10, Mieux notés, Ma liste) montrent de nouveau leur affiche en 2:3 au lieu d'une photo de scène en 16:9 ; un épisode montre l'affiche de sa série. Sans affiche seulement, le fond du titre apparaît entier dans une vignette 2:3, le titre dessous.

### Corrigé
- Aperçu du Direct et du Guide : à l'entrée de l'écran, la première chaîne montre son image dans l'encadré en ~1 s au lieu du son seul pendant ~30 s (box Amlogic). Le décodeur vidéo n'est plus configuré sur une surface factice avant que l'encadré ne soit à l'écran : il attend la surface de l'encadré et s'y configure directement (le son démarre tout de suite). Filet de sécurité : surface de l'encadré affichée, son qui avance et toujours aucune image au bout de 2 s → la sortie vidéo est rebranchée sur cette surface (une fois par écran, sans recharger le flux ni changer de décodeur). Une surface n'est jugée prête que si sa vue est attachée à la fenêtre, visible et dimensionnée. Journal `UltraPlay` : `surface host=… take`, `surface attach host=… id=…`, `surface detach host=…`, `surface reattach host=…`.
- Direct : le bouton « Recharger » ne reste plus affiché sur une vidéo qui joue (chaîne dont les horodatages reculent, passage de l'aperçu au plein écran). L'état « chargement » repasse à faux dès que des images sont rendues ou que la lecture avance, et « Recharger » n'est proposé qu'après 3 s de chargement sans aucune progression.
- « Qui regarde ? » : le focus revient sur le dernier profil utilisé quand il se pose ailleurs sans action de l'utilisateur (profil courant connu un instant après la liste, focus par défaut sur la première tuile) ; jamais après une flèche.
- Accueil, « Dernières chaînes regardées » : chaque chaîne regardée au moins 5 s y entre, zapping compris (avant : seule la chaîne affichée en quittant le lecteur). Une chaîne lancée depuis l'écran Favoris (une seule source) ou les favoris du mode simple est enregistrée au lieu de l'élément regardé avant. « Ouvrir sur la dernière chaîne » prend la source active.
- Accueil, « Dernières chaînes regardées » : plus de carte au nom d'une chaîne avec le logo (et l'adresse) d'une autre après une synchro entre appareils ; l'image et l'adresse locales ne sont reprises que pour une chaîne du même nom.
- Réglages, « Niveau des réglages » : la description garde un interligne normal (plus de grand vide entre ses deux lignes) et passe sur autant de lignes qu'il faut, dans toutes les langues et à toutes les tailles de texte et d'interface.
- Réglages (TV) : le titre et la carte « Niveau des réglages » restent en tête de la colonne, avec la marge du haut ; seules les rubriques défilent (avant, la carte se retrouvait collée au bord haut dès qu'une rubrique basse avait le focus). « À propos » reste atteignable.
- Réglages : un utilisateur existant mis à jour arrive en niveau Expert. Les pré-versions rc8 / rc9 et la 1.3.73 enregistraient d'elles-mêmes « Simple » quand des sources existaient déjà sans que l'assistant ait été passé ; ces valeurs automatiques ne comptent plus comme un choix (les sources présentes suffisent à reconnaître un utilisateur existant). Un niveau choisi dans le sélecteur est désormais mémorisé comme tel et n'est jamais modifié.
- Écran d'accueil Android TV / Google TV : le logo des chaînes (Chaînes récentes, Favoris, catégories choisies, Sport en direct, direct de « Continuer à regarder ») s'affiche en entier, centré sur un fond sombre (ou clair pour un logo sombre), au lieu d'être agrandi et coupé ; sans logo, le nom de la chaîne. Les vignettes sont préparées par l'appli au fil de l'eau (jamais juste après le démarrage de la box) et vidées avec le cache d'images.

### In English
- GitHub releases: clearer notes, starting with a "Which file should I download?" table (which APK for which device, which files are identical copies, which to ignore), then this English summary, then the full notes in French. Four unused checksum files and one unused startup profile are no longer published (12 files instead of 17).

## [1.3.73] — 2026-11-23 (Android)

### Ajouté
- Réglages › Affichage › Bords de l'écran : Aucun / Petit (2,5 %, par défaut) / Moyen (5 %) / Grand (7,5 %), pour les téléviseurs qui coupent les bords de l'image (barre latérale tronquée). Toute l'interface tient dans la zone visible ; la vidéo plein écran reste bord à bord.
- Mise à jour : « Canal de mise à jour » dans Réglages › À propos. « Stable » (par défaut) garde le comportement d'avant ; « Pré-version » propose aussi les versions de test (-rcN), la plus récente des deux. Même appli, même signature : l'installation se fait par-dessus. En revenant à « Stable » depuis une pré-version, l'appli ne propose jamais une version plus ancienne : vous restez sur la pré-version jusqu'à la prochaine version stable plus récente (c'est indiqué sous le réglage). L'invite de mise à jour signale clairement une pré-version.
- Réglages : niveau des réglages « Simple / Expert » en tête de la page, par appareil, à la place de l'interrupteur « Afficher les réglages avancés » de Lecture. Simple masque dans toutes les rubriques les réglages techniques (Lecture : moteur, décodage, tampon, qualité, fréquence, tunnel, surface vidéo, DNS ; Synchronisation : contenus, Wi-Fi seul, guide XMLTV supplémentaire ; Affichage : fuseau horaire, format de l'heure, logos locaux ; Langues : MULTI et langue inconnue ; Sources : adresse du Worker ; Mémoire : détail de l'espace, journaux, RAM, actions fines et réglages du cache, « Tout nettoyer » restant ; À propos : canal de mise à jour et diagnostic). Expert montre tout. Installation neuve : Simple ; utilisateur existant : Expert (et l'ancien « afficher » enregistré donne Expert) ; un réglage modifié reste toujours visible ; rien n'est supprimé.
- Stockage : « Tout nettoyer » vide d'un coup le cache d'images, les fichiers temporaires et le tampon de pause du direct, après confirmation, puis affiche la place libérée. Sources, favoris, historique, réglages, enregistrements et téléchargements ne sont jamais touchés.
- Affichage : « Taille de l'interface » Petite / Normale / Grande / Très grande agrandit ou réduit toute l'interface (cadres, images et texte), en plus de « Taille du texte », qui est conservée. « Normale » (par défaut) donne le même rendu qu'avant.
- Mes bibliothèques : deux filtres combinables en haut de l'écran, par type (Tout, Films, Séries) et par source (Toutes, puis chaque bibliothèque Plex, Jellyfin, Emby ou NAS), en pastilles comme le catalogue, utilisables à la télécommande et au toucher. « Reprendre » les respecte, un filtre sans résultat affiche un message, et le choix est gardé tant que l'appli tourne.
- Google TV / Android TV : Ultra TV sur l'écran d'accueil du système. « Continuer à regarder » et « Nouveautés » montrent le fond du titre en 16:9, « Nouveautés » suit le profil actif (rien de masqué, verrouillé ou adulte), et une rangée « Chaînes récentes » s'ajoute, distincte de « Favoris ».
- Réglages › Affichage › « Chaînes sur l'écran d'accueil Android TV » : Nouveaux films, Nouvelles séries, Top 10, Mieux notés, Ma liste (films et séries favoris), Sport en direct et jusqu'à 3 catégories du Direct au choix, chacune dans sa propre chaîne (le système demande confirmation à l'activation). Un contenu verrouillé n'y est jamais publié ; les favoris et l'historique ne sont pas filtrés par le masquage des catégories.
- Réglages › Sources › « Modifier » : une source existante se modifie sans être supprimée puis recréée ; ses favoris et ses réglages sont conservés.
- Lanceur Kairo : liens directs vers les rubriques (ultratv://home, live, guide, movies, series, et live?category=…) et lecture du programme en cours / suivant, réservée à l'application Kairo signée.
- Contrôle parental : verrou par catégorie entière (Gérer les catégories, Direct, Films et Séries), code demandé pour verrouiller comme pour déverrouiller ; une chaîne d'une catégorie verrouillée demande le code partout où elle peut se lancer (listes, mode simple, Sport, Guide sans aperçu, recherche, accueil, lien profond, rappel).
- Guide : jours passés selon l'archive des chaînes de la source (jusqu'à 7 jours ; hier seulement sans archive), dans les puces de jours, avec ⏪ / ⏩ et sur téléphone et tablette. Les programmes passés des chaînes avec archive sont gardés dans la limite de leur archive et se revoient depuis le début ; ils sont indisponibles sinon (#248).
- Recherche (TV) : touche « Clavier du système » (Gboard, texte envoyé depuis l'appli télécommande du téléphone, tout texte Unicode) et touche « عربي / ABC » pour un clavier arabe à l'écran, arabe par défaut quand l'appli est en arabe, choix mémorisé (#247).
- Réglages › À propos : l'option « Télémétrie et rapports de plantage » est de retour et le choix de l'utilisateur est de nouveau respecté (active par défaut).
- Menu latéral : à partir de deux sources (hors serveurs multimédias et NAS), une entrée affiche la source active et ouvre la liste des sources ; OK la rend active comme « Définir par défaut », Retour ferme sans rien changer.
- Accueil : carrousel « À la une » contrôlable. Boutons « ‹ » « › » à côté des pastilles (Regarder → Plus d'infos → ‹ → ›), OK = page précédente / suivante en boucle ; ⏪ / ⏩ et Précédent / Suivant quand le focus est dans le bloc. Le défilement automatique s'arrête tant que le focus y est et repart de zéro après un changement manuel. Téléphone et tablette : balayage et pastilles touchables. Sens inversé en arabe.
- Accueil : réorganiser les rangées sans passer par les Réglages. Appui long sur OK (ou touche Menu) sur une rangée : « Monter la rangée », « Descendre la rangée » (grisées si impossible), « Masquer la rangée » (confirmation et indication pour la réafficher) et « Réglages des rangées… ». Même réglage que Réglages › Affichage › Rangées de l'accueil ; le focus suit la rangée ; « À la une » et les tuiles ne se déplacent pas. Téléphone et tablette : appui long sur le titre de la rangée.
- Catégories : après la première synchro d'une source Xtream, M3U ou Stalker, une catégorie qui apparaît chez le fournisseur arrive masquée (désactivée pour tous les profils, rien n'est téléchargé) ; les catégories existantes ne changent pas, une catégorie renommée garde son état (même identifiant, ou même nom si l'identifiant change), une liste refusée par la garde anti-effacement ne crée rien. Ligne discrète « N nouvelles catégories masquées » dans Réglages › Catégories, qui ouvre directement la gestion des catégories. Les bibliothèques Jellyfin, Plex, Emby et NAS ne sont pas concernées.

### Modifié
- Télécommande (TV) : sur l'Accueil, le Guide, le Direct, Films, Séries et les autres écrans du menu, Retour ouvre le menu latéral avec le focus sur l'écran courant, au lieu d'afficher seulement « Maintenez Retour pour quitter ». Menu ouvert, Retour garde la règle d'avant (retour à l'accueil, puis le message de sortie). Fenêtres et sous-niveaux gardent la priorité.
- Guide TV : un réglage « Aperçu : Activé / Désactivé » dans la rangée des jours (même réglage que Réglages › Lecture › Aperçu vidéo dans le Direct). Activé, l'aperçu démarre dès l'ouverture du Guide sur la première chaîne, sans délai, avec le son en même temps que l'image ; désactivé, aucun flux ne démarre et l'encadré montre le logo.
- Guide TV, télécommande : les déplacements ◀ ▶ ▼ ▲ sont plus fluides (seules les cases touchées sont redessinées, plus tout le guide à chaque arrivée de programmes), ◀ / ▶ au bord de la plage horaire fait défiler le temps en gardant la même chaîne, et l'aperçu de la chaîne démarre plus vite quand on s'arrête dessus (0,7 s au lieu de 1,5 s, toujours 1,5 s tant qu'on parcourt la liste).
- TV en direct, télécommande : dans la liste des chaînes (ou l'aperçu), Retour ramène sur la catégorie en cours, même quand elle est loin dans une longue liste (la colonne y défile, et elle est déjà affichée à l'ouverture du Direct ou au retour du plein écran) ; depuis les catégories, Retour ouvre le menu latéral sur « TV en direct », comme Films et Séries. Fenêtres ouvertes, téléphone et mode simple inchangés.
- Écran de démarrage : icône vectorielle dédiée, nette sur tablette et sous Android 8 (elle était pixelisée).
- Releases GitHub : les notes commencent par « Quel fichier télécharger ? » (anglais puis français), avec le fichier à prendre selon l'appareil.
- Télémétrie : les tests automatiques n'envoient plus rien vers le serveur ; côté serveur, toute adresse est réduite à une empreinte d'hôte et les identifiants, jetons, adresses MAC, IP et e-mails sont masqués.

### Corrigé
- Stalker : la synchronisation ne reste plus bloquée vers 23 % ; les films et les séries arrivent dès la première synchronisation, qui est aussi plus rapide.
- Contrôle parental : un film ou un épisode d'une catégorie verrouillée lancé depuis l'écran d'accueil du système ou depuis « Continuer à regarder » demande le code avant la lecture.
- Direct : l'aperçu n'est plus noir avec le son à la première entrée, et une chaîne ne reste plus bloquée sur un moteur de lecture choisi à tort.
- Accueil : « Dernières chaînes regardées » montre de nouveau toutes les chaînes regardées, même celles d'une catégorie masquée ou désactivée ; seules les chaînes verrouillées (et l'adulte pour un profil Enfants) en sont exclues.
- Contrôle parental : effacer ou changer le code demande d'abord le code actuel (mêmes essais limités que le déverrouillage) ; sans lui, rien ne change.
- Mise à jour : la fenêtre « Mettre à jour » couvre tout l'écran d'un voile opaque sur une carte opaque (on voyait les menus derrière), dans les 10 thèmes, qu'elle s'ouvre depuis À propos ou depuis une alerte ; le focus reste dedans, les appuis ne la traversent plus et Retour la ferme.
- Profils : retirer ou changer le code d'un profil protégé demande d'abord le code de ce profil (comme le code parental) ; mauvais code ou annulation : rien ne change.
- Télémétrie : plus aucun journal, plantage, blocage ni relevé anonyme n'est envoyé pendant les tests automatiques (interrupteur général coupé sous Robolectric) ; aucun changement sur un vrai appareil.
- Lecteur VLC : l'arrêt du flux au changement de chaîne et la coupure de la piste vidéo au changement d'écran ne bloquent plus l'interface (blocages « l'application ne répond pas » sur certaines TV TCL) : ils passent par un fil dédié au moteur.
- Interface plus réactive sur les box lentes : le nettoyage des journaux se fait en arrière-plan et le nettoyage des noms de chaînes est mémorisé (blocages relevés sur une Sharp Google TV).
- Direct, Guide, catalogues : plus de plantage « clé déjà utilisée » quand une page de la liste arrive pendant l'affichage (Chromecast HD).
- Direct : le titre du programme en cours tient sur une ligne (« … »), les cartes de chaîne ont toutes la même hauteur et les pastilles FR / HD / 4K ne touchent plus le bord haut.
- Ajout de source sur Fire TV : le clavier système plein écran ne bloque plus la saisie ; « Suivant » passe au champ suivant et « Précédent » revient au champ d'avant sans refermer le clavier, au toucher comme à la télécommande.
- Abonnement : l'écran affiche l'adresse du serveur saisie par l'utilisateur, plus celle déclarée par le panneau du fournisseur.
- Fiches film et série : une catégorie masquée volontairement n'empêche plus d'ouvrir un titre depuis Ma liste ou une reprise ; seuls le verrou (code), le profil Enfants et l'adulte ferment la fiche.
- Recherche et Ma liste : plus d'affiche ni de titre d'un contenu verrouillé, ni de contenu adulte pour un profil Enfants ; les chaînes de la recherche suivent les catégories masquées, désactivées et verrouillées.
- Accueil (TV, téléphone et tablette) : aucune rangée (Top 10, mieux notés, nouveautés, reprises, chaînes) ne montre plus de contenu d'une catégorie masquée, verrouillée, désactivée ou adulte, ni de titre adulte, selon le profil actif.
- Fiches film et série : le contenu d'une catégorie verrouillée demande le code parental, y compris en mode simple. Un titre retiré par le fournisseur affiche « Ce titre n'est plus disponible » et des épisodes impossibles à charger un message, au lieu d'un chargement sans fin.
- Synchronisation : quand le fournisseur refuse une liste (compte expiré, liste partielle), les catégories ne sont plus perdues (chaînes, catégories masquées et verrous conservés) ; une partie refusée (films vides) n'arrête plus la lecture des séries ni du guide ; un changement durable et volontaire du fournisseur est accepté ; les petits délais du portail Stalker ne valent plus que pour le zapping.
- Arabe : tous les nombres s'affichent en chiffres latins (1 2 3), jamais en chiffres arabo-indiens, y compris sous Android 7 et 8 et après une rotation, le branchement d'une manette ou d'un clavier, un changement HDMI ou de langue du système : compteurs (dont ceux du Direct), durées des fiches et du hero, temps restant de « Reprendre », position et durée du lecteur, direct différé, statistiques, date de l'OSD, « S02E05 », dates de l'accueil du mode simple et de Sport, pourcentages, textes de Réglages et textes à nombre (temps d'écran, enregistrements en cours, onglets). Une locale d'affichage unique sert à tous les formatages. Les adresses de replay et les valeurs enregistrées (durées Plex, Jellyfin, Emby, titres d'épisodes) sont toujours écrites en chiffres latins, et celles enregistrées en chiffres arabo-indiens par une version précédente sont relues correctement. Une traduction mal formée n'interrompt plus l'affichage (texte brut).
- Plantage à l'ouverture d'une liste quand le fournisseur envoie deux fois le même élément (deux chaînes de même nom, une catégorie, un épisode, un programme ou un film répétés) : toutes les listes et grilles dont la clé vient des données suivent maintenant une règle commune qui départage les doublons, sans perdre le focus ni la position (« Key … was already used », vu sur Freebox Player POP en 1.3.72).
- Arabe, télécommande : à l'ouverture des Réglages, le focus est sur la rubrique choisie (et non plus sur le premier réglage) ; ◀ entre dans le volet, ▶ revient aux rubriques. Dans le Direct, OK sur une catégorie passe bien aux chaînes (et non plus vers le menu), et dans Films et Séries ◀ vers la grille choisit la catégorie comme ▶ le fait en français.
- Guide TV : dans l'en-tête, « Regarder » et « Enregistrer » ne sont plus rognés quand le programme est en cours avec un titre long. Le titre reste sur une ligne (« … »), et la description cède la place avant les boutons, y compris avec une grande taille de texte.
- Guide : dans la fenêtre d'actions d'un programme, un libellé de bouton long ne rogne plus l'indication dessous ; dans le guide du téléphone, un titre long ne cache plus l'horaire de la case.
- Guide TV, télécommande : quand la première chaîne de la liste n'a aucun programme dans la plage affichée (chaîne « événement », « Demain » le soir), le focus se pose à l'ouverture sur la première chaîne qui en a un, et ▼ depuis les jours ou les catégories entre bien dans la grille. Une chaîne sans programme à cette heure se traverse avec ▼ / ▲. Si aucune chaîne visible n'a de programme, le Guide affiche « Aucun programme pour cette période » avec « Revenir à maintenant » (et « Toutes les chaînes » dans une catégorie) au lieu d'une grille vide. À l'ouverture du Guide (depuis le menu latéral compris), le focus va sur le programme en cours de la première chaîne même quand les programmes arrivent après l'affichage, au lieu de rester sur la pastille « Hier » avec « Aucune information de programme » ; si vous avez déjà appuyé sur une touche, il reste où vous l'avez mis. Il y a toujours un élément sélectionné : ⏪ vers un jour sans programme sélectionne « Revenir à maintenant », « Toutes les chaînes » sélectionne une case de la grille revenue, une mise à jour du guide qui décale un programme garde la sélection sur la même chaîne à la même heure, et une case sélectionnée qui ne revient pas laisse la place à la chaîne voisine à la même heure. Sur le message, ◀ / ▶ passent d'un bouton à l'autre (sans faire défiler l'heure) et ▲ remonte aux jours. Une touche pressée juste après un défilement (▲, Retour) n'est plus contredite par le Guide qui reprenait le focus.
- Guide TV, télécommande : à la fin d'une mise à jour du guide, le focus reste sur le programme sélectionné au lieu de partir sur « Regarder » ou de disparaître.
- Guide TV, télécommande : ◀ / ▶ restent sur la chaîne. Au bout des programmes disponibles (programmes passés effacés, fin du guide), la plage horaire s'arrête au lieu de défiler dans le vide et de perdre la sélection ; ◀ au début de la plage recule bien dans le temps au lieu de sauter sur les jours, et ▶ sur le dernier programme d'une chaîne ne saute plus en biais sur une autre chaîne. Une chaîne sans programme pendant plusieurs heures (la nuit) : ◀ / ▶ sautent directement au programme suivant (ou précédent) de la même chaîne au lieu de partir sur une autre chaîne. Au début des programmes disponibles, un nouvel appui sur ◀ (▶ en arabe) ouvre le menu latéral sur « Guide », comme sur les autres écrans ; une touche maintenue ne l'ouvre jamais.
- Guide TV : la liste des chaînes reste la même quelle que soit l'heure ou le jour affichés (toutes les chaînes qui ont un guide). Passer minuit avec ▶ ne fait plus remonter la liste ni perdre la sélection au-delà de la 30e chaîne ; une chaîne sans aucun programme ce jour-là apparaît en ligne fine et estompée « Pas de programme ce jour-là » (annoncée au lecteur d'écran), traversée d'un seul appui ▼ / ▲, et sa hauteur ne change pas en faisant défiler l'heure. Même liste et même ligne sur téléphone et tablette.
- Guide TV, télécommande : ⏩ / ⏪ (jour suivant / précédent) gardent la même heure et la même chaîne. Pendant le chargement de l'autre jour, la sélection reste sur le programme en cours ; elle passe ensuite au programme de la même chaîne à la même heure, ou, si la chaîne n'a rien ce jour-là, sur la chaîne voisine la plus proche.
- Guide TV, aperçu : à l'ouverture, le Guide se place sur l'heure actuelle avec le focus sur le programme en cours, et l'aperçu s'affiche aussitôt (une seule ouverture du flux). L'aperçu ne s'entend plus sans son image : le son reste coupé jusqu'à ce que la vidéo s'affiche dans l'encadré (« audio seul » n'est conclu que 1,5 s après « prêt » sans image) et se coupe dès que la sélection change de chaîne ; le son et l'image de la chaîne précédente ne passent plus sous le titre de la nouvelle le temps de sa lecture en base ; un flux radio (sans image) s'entend de nouveau avec le logo. Appuyer sur Accueil juste après avoir changé de chaîne n'ouvre plus de flux muet en arrière-plan (il occupait la connexion du fournisseur) ; au retour dans le Guide, l'aperçu de la chaîne sélectionnée repart aussitôt au lieu de rester sur le logo, et revenir sur une chaîne dont l'aperçu était tombé en erreur le relance. Un seul essai par chaîne : plus de cascade d'un autre décodeur puis d'un autre lecteur (trois ouvertures du flux en une demi-minute chez un fournisseur à connexion unique), le logo reste affiché et l'aperçu repart au changement de chaîne ; il ne conclut plus à une panne tant que la vidéo n'est pas à l'écran, et la même chaîne n'est jamais rouverte deux fois en moins d'une seconde. Le plein écran garde ses replis habituels.
- Démarrage : une tâche de fond qui échoue au lancement (lecture des réglages, état du réseau, synchronisation, journal) est notée dans le journal au lieu de fermer l'appli, et n'empêche plus les tâches suivantes de démarrer.
- Synchronisation : un abonnement expiré ou des identifiants refusés n'effacent plus vos chaînes, films et séries. Quand le fournisseur répond « compte refusé » ou « expiré », renvoie une liste vide (ou une page vide / une page d'erreur pour une playlist M3U), ou une liste qui s'effondre d'un coup (moins de 2 % d'un catalogue d'au moins 1 000 éléments), le catalogue en place est gardé tel quel et le bandeau indique la cause : « Abonnement expiré », « Identifiants refusés » ou « Le fournisseur a renvoyé une liste vide ». Une catégorie qui se vide seule et la suppression d'une source restent possibles.
- Lecteur : l'ouverture d'une chaîne ou d'un film d'un portail Stalker (et d'un serveur Jellyfin, Emby ou d'un NAS) ne reste plus des minutes sur « Chargement » quand le portail ne répond pas. Au bout de 12 s pour une chaîne (20 s pour un film ou un épisode) depuis l'appui, l'écran d'erreur « Le flux ne démarre pas » s'affiche, une seule fois, avec « Réessayer » et « Chaîne suivante ». Les petits appels du portail pendant la lecture abandonnent plus vite (5 s pour se connecter, 10 s au plus) ; la synchronisation du catalogue garde ses délais. Une lecture déjà commencée n'est jamais coupée : une demande de lien muette pendant une reconnexion compte comme un essai et la reconnexion continue.
- Fiche film (TV) : le bouton « Noter » de Trakt n'est plus réduit à son étoile, et « Télécharger » n'est plus coupé au bout de la rangée des boutons. Quand la place manque, les boutons (Lecture ou Reprendre, Depuis le début, Bande-annonce, favori, Télécharger, puis les gestes Trakt) passent à la ligne au lieu d'être écrasés : chaque libellé reste entier, en français, espagnol, arabe et anglais, même en grande taille de texte. À la télécommande, ◀ ▶ restent dans la ligne, ▲ ▼ passent d'une ligne à l'autre, et le focus reste sur le bouton après un appui qui change son libellé. Sur téléphone et tablette, les trois tuiles Trakt écrivent leur libellé sur plusieurs lignes au lieu de le couper.
- Recherche : les titres arabes sont trouvés quelle que soit la graphie (hamza, ة/ه, ى/ي, voyelles), pour les chaînes, films, séries et programmes du guide, en respectant les catégories masquées, désactivées et verrouillées et le profil Enfants. Le texte injecté d'un coup par une télécommande n'est plus ignoré (#247).
- Direct : une chaîne dont le fournisseur relance le flux (horodatages qui repartent en arrière) tournait en boucle entre passages répétés, image figée et reconnexions. Le lecteur suit maintenant le retour en arrière et continue de lire. Une position immobile n'est plus prise pour un gel tant que les images ou les données arrivent encore.
- Direct : les reconnexions ne repartent plus à zéro au bout de 30 s. Les délais s'allongent sur 2 minutes, avec un plafond de 8 reconnexions en 2 minutes ou 16 en 10 minutes, puis l'écran d'erreur s'affiche. Après 3 pannes d'ExoPlayer en 2 minutes sur une même chaîne, la lecture passe sur VLC pour cette chaîne jusqu'à la fermeture de l'appli, sauf si ExoPlayer est imposé dans les réglages, si le flux est protégé ou s'il vient d'un portail Stalker.

### In English
- Settings › Display: screen-edge margin (None / Small / Medium / Large) for TVs that crop the picture, and an interface size setting (Small to Extra large).
- Update channel in Settings › About: Stable (default) or Pre-release (test builds, installed over the current app).
- Settings level Simple / Expert, a one-click "Clean everything" in Storage, and editing an existing source without deleting it.
- Android TV / Google TV home screen: Continue watching, New releases, Recent channels and optional channels (Top 10, My list, live sport, chosen live categories).
- Parental control: lock whole categories; the PIN is asked everywhere a locked item can start, and to change or remove a PIN.
- TV Guide: past days from the channel archive, smoother remote navigation, instant preview with sound in sync.
- Remote: Back opens the side menu on the main screens; Arabic search keyboard and system keyboard key.
- Many fixes: Stalker sync stuck at 23 %, an expired subscription no longer wipes channels, fewer freezes on slow boxes and TCL TVs, crash on duplicate items, Arabic digits, Fire TV keyboard.

## [1.3.72] — 2026-11-21 (Android)

### Modifié
- Lecteur : l'écran d'erreur dit la cause et quoi faire, au lieu de « Problème de réseau » pour tout. Panne du serveur du fournisseur (5xx), trop de lectures simultanées (429), demande rejetée, serveur injoignable, chaîne retirée, format illisible, décodage impossible sur l'appareil et « du son mais pas d'image » ont chacun leur message et leur conseil ; le code HTTP est rappelé en petit quand il aide le support.
- Synchronisation : trois causes ont maintenant leur propre message. Adresse du réseau local injoignable (« connectez l'appareil au même réseau et désactivez le VPN »), trop de demandes (429, auparavant présenté à tort comme un refus du type d'accès) et réponse illisible (page web à la place de la liste, auparavant « La synchronisation a échoué »).
- Télémétrie : un appareil sans compte envoie désormais ses rapports de plantage et ses lignes d'erreur ou d'avertissement (jamais les lignes d'information), avec le modèle de l'appareil, la version et un identifiant aléatoire d'installation. Avant, rien ne partait sans appairage : une panne chez quelqu'un qui venait d'installer l'appli restait invisible. Worker : routes `/api/anon/crash` et `/api/anon/events`, débit borné par adresse IP, par un plafond global et par installation.

### Corrigé
- Rapports de plantage : un fichier de plantages en attente devenu trop gros était refusé à chaque démarrage et plus rien ne remontait ; seuls les plantages les plus récents de la dernière version partent, dans la limite acceptée.
- Direct : « Autres qualités » ne plante plus quand le fournisseur propose deux variantes de même qualité et de même nom (plantage « Key "HD · HBO" was already used », 1.3.67). Toutes les boîtes de choix acceptent désormais deux options au même libellé.
- Bibliothèques (Jellyfin, Emby, Plex, NAS) : la rangée « Reprendre » n'affiche qu'une tuile par série, même avec plusieurs épisodes entamés (deux tuiles identiques pouvaient faire planter l'écran).
- Mode simple : la grille des films et séries ne plante plus si une synchronisation présente un instant le même titre sur deux pages.
- Sport : une ligne de classement ou un match en direct répété par le serveur n'est affiché qu'une fois.
- Démarrage avec l'appareil : une erreur au lancement automatique ne fait plus planter l'appli.

### In English
- Player: the error screen now explains the cause and what to do (provider server down, too many simultaneous streams, unreachable server, removed channel, unreadable format, sound without picture…).
- Sync: dedicated messages for an unreachable local address, too many requests (429) and an unreadable reply.
- Crash reports from devices without an account now reach us (errors and warnings only).
- Fixed crashes: duplicate quality names in Live TV, duplicate tiles in libraries' Continue watching, simple-mode grid, repeated Sport rows, auto-start on boot.

## [1.3.71] — 2026-11-21 (Android)

### Modifié
- Télémétrie : toujours active sur Android, le réglage est retiré.
- Amélioration de télémétrie.

### Corrigé
- Stalker : si le portail refuse l'identité de boîtier calculée depuis la MAC, l'appli réessaie avec la MAC seule (portails enregistrés sans identité). Les portails qui fonctionnent déjà ne changent pas.
- Stalker : un profil renvoyé « bloqué » par le portail (conflit de boîtier, compte bloqué) est reconnu comme un refus ; l'appli essaie alors les autres formes d'identité (MAC seule, Device ID en minuscules). Si la MAC est liée à un autre boîtier, le portail n'est pas ajouté : il faut saisir l'identité de ce boîtier.
- Stalker : dans l'essai avec la MAC seule, le profil suit la forme standard du protocole (première étape, valeur de la poignée de main reprise) ; avec un identifiant de portail, le profil est redemandé après l'authentification.

### Ajouté
- Stalker : champs facultatifs « Identité du boîtier » (numéro de série, Device ID 1/2, signature) dans le formulaire d'ajout, à recopier depuis un autre lecteur quand le fournisseur lie l'abonnement à ces valeurs.

### In English
- Stalker: retries with the MAC alone when the portal rejects the computed box identity, recognises "blocked" profiles and tries the other identity forms.
- Stalker: optional "Box identity" fields (serial number, Device ID 1/2, signature) in the add form, for providers that bind the subscription to them.

## [1.3.70] — 2026-11-21 (Android)

### Corrigé
- Stalker : quand plusieurs adresses du serveur répondent, l'appli retient celle où le portail accepte la MAC, au lieu de la première qui répond (la synchronisation échouait ensuite avec « identifiants refusés »).
- Catégories : le tri A → Z se défait. Une fois trié, le bouton propose « Ordre du fournisseur » pour retrouver l'ordre d'origine.

### In English
- Stalker: when several server addresses answer, the app keeps the one where the portal accepts the MAC (sync no longer fails with "credentials refused").
- Categories: A → Z sorting can be undone with "Provider order".

## [1.3.69] — 2026-11-20 (Android)

### Corrigé
- Fire TV : on voit de nouveau ce qu'on tape dans les formulaires (adresse, identifiant, mot de passe). Le clavier Amazon reste en grand par-dessus l'écran : il garde maintenant sa zone de texte, avec le nom du champ
- Portail Stalker : une MAC complète tapée derrière le préfixe prérempli 00:1A:79 donnait 00:1A:79:00:1A:79 et le portail refusait la connexion. La MAC tapée est maintenant gardée

## [Bureau 1.2.77] — 2026-11-20

### Ajouté
- Bureau : version Mac pour macOS 12 Monterey (fichiers « mac12-universal »). Les versions récentes d'Electron exigent macOS 13 ; celle-ci est construite avec Electron 43, le dernier compatible, et sa mise à jour intégrée reste sur ce build
- Lien de téléchargement /download/mac12 pour la version macOS 12 (/download/mac reste la version habituelle)

### In English
- Mac version for macOS 12 Monterey ("mac12-universal" files, built with Electron 43), with the /download/mac12 link.

## [1.3.68] — 2026-11-19 (Android)

### Corrigé
- Téléphone : le direct est de nouveau fluide (depuis la 1.3.67, la lecture « Auto » visait la résolution physique de l'écran, souvent 1440p, au lieu de 1080p ; ce calcul est désormais réservé aux TV)
- Téléphone : les rangées cochées dans Affichage › Rangées de l'accueil s'affichent toutes (dernières chaînes regardées, derniers films et séries ajoutés, Top 10, ajoutés récemment des serveurs)

## [Bureau 1.2.76] — 2026-11-19

### Corrigé
- Windows et Linux : clic droit dans un champ (adresse, identifiant, mot de passe…) → Couper, Copier, Coller, Tout sélectionner. Electron n'affiche aucun menu par défaut et l'appli n'a pas de barre de menus hors macOS : on ne pouvait coller qu'au clavier (Ctrl+V)

### In English
- Windows and Linux: right-click in a text field now offers Cut, Copy, Paste and Select all.

## [1.3.67] — 2026-11-19 (Android)

### Corrigé
- Lecture « Auto » : la 4K n'est plus bridée à 1080p sur une box 4K reliée à une TV 4K (l'appli lisait la résolution de l'interface, toujours 1080p sur Android TV, au lieu de celle de la sortie vidéo)

### Ajouté
- Réglages › Lecture › Qualité maximale : vrai choix (Auto, 4K, 1080p, 720p, 480p), prioritaire sur l'automatique

## [1.3.66] — 2026-11-19 (Android)

### Corrigé
- Formulaires (ajout d'une source…) sur TV : le clavier système, souvent plein écran, ne montrait que le texte tapé sans dire quel champ on remplissait (adresse, utilisateur, mot de passe). Le nom du champ est maintenant transmis au clavier, qui ne masque plus le formulaire.

## [1.3.65] — 2026-11-18 (Android)

### Modifié
- OSD du Direct sur TV allégé : une carte compacte en bas (numéro, logo, chaîne, programme sur une ligne avec horaires, progression et « Ensuite », heure, date, qualité). Les chaînes récentes restent juste au-dessus ; les commandes (pistes, sous-titres, guide, enregistrer…), la soirée et la carte « Ensuite » passent derrière le bouton « Plus » (Retour le referme).

## [1.3.64] — 2026-11-18 (Android)

### Corrigé
- Serveur Jellyfin, Emby, NAS ou Plex du compte injoignable depuis l'appareil (autre réseau, VPN) : nouvel essai avec des délais croissants (2 min, 10 min, 30 min, puis toutes les 2 h) au lieu d'une attente de 10 s à chaque synchro, et la configuration du compte n'est plus relue et réappliquée en entier toutes les 2 minutes (lenteurs).

### Modifié
- Serveur Jellyfin, Emby, NAS ou Plex du compte non connecté : le message dit maintenant la cause et quoi faire (TV sur un autre réseau ou derrière un VPN, serveur qui ne répond pas, connexion refusée, identifiants refusés, adresse introuvable, certificat) avec l'adresse du serveur et le délai avant le prochain essai ; il reste affiché plus longtemps.

## [1.3.63] — 2026-11-18 (Android)

### Corrigé
- Direct qui se fige puis écran noir au lancement d'une chaîne, puis lenteur : en direct, la fréquence de l'écran ne change plus en pleine lecture d'après une cadence mesurée (seulement d'après la cadence déclarée par le flux, comme avant le 16/11). Et un gel juste après un changement de fréquence recharge la chaîne avec le même décodeur au lieu de passer au décodage logiciel.

## [1.3.62] — 2026-11-18 (Android)

### Corrigé
- Première chaîne figée puis écran noir, et lecture lente ensuite : le noir de 1 à 3 s pendant le changement de fréquence de l'écran était pris pour une panne de décodeur, et l'appli passait en décodage logiciel puis sur VLC, retenus pour la chaîne. Ce noir est maintenant ignoré, et les choix de décodeur retenus à tort sont oubliés une fois à la mise à jour.

## [1.3.61] — 2026-11-18 (Android)

### Corrigé
- Affichage saccadé après une vidéo : avec la fréquence d'image automatique, l'écran passait par exemple de 120 Hz à 50 Hz pour une vidéo à 25 i/s et y restait dans toute l'appli. La fréquence n'est plus adaptée que dans le lecteur plein écran (plus dans l'aperçu du Direct) et l'écran retrouve sa fréquence d'origine en quittant le lecteur.

## [1.3.60] — 2026-11-18 (Android)

### Corrigé
- Fiche d'une série : passer d'une saison à l'autre ne fait plus glisser toute la rangée des saisons ; elle ne bouge que si la saison visée est hors de l'écran.

## Bureau 1.2.75 — 2026-11-18

### Ajouté
- Bureau : style des sous-titres (taille de 85 à 150 %, contour ou fond), minuteur d'arrêt de la lecture (30, 60 ou 120 min) et bouton pour effacer la mémoire du lecteur (pistes, décalages et sous-titres en cache) dans le panneau Affichage. Contribution de PlaNeiT.

## [1.3.59] — 2026-11-18 (Android)

### Corrigé
- Décodage matériel : sur certains boîtiers (Google TV Streamer), une chaîne jouait une seconde puis se figeait. Le mode Matériel ne concerne plus que la vidéo : l'audio (AC-3, E-AC-3, MP2…) reste décodé par FFmpeg comme en mode Logiciel. Et un direct qui se fige juste après son démarrage passe à un autre décodeur au lieu de se reconnecter en boucle.

## [1.3.58] — 2026-11-18 (Android) · Bureau 1.2.74 · Worker

### Ajouté
- Favoris : puce « Toutes les sources » (Android et bureau) pour voir les favoris de toutes les sources du profil au même endroit, sans changer de source active ; la source est indiquée sur chaque élément, le choix est mémorisé par profil et le zapping suit la liste réunie.
- Ajouter à la main une chaîne (nom, adresse du flux, logo et identifiant de guide facultatifs, catégorie existante ou « Mes chaînes ») à une source Xtream, M3U ou Stalker, puis la modifier ou la supprimer (Paramètres › Catégories, Android et bureau). Ces chaînes sont conservées à chaque synchronisation ; pas de partage entre appareils pour l’instant.

### Corrigé
- Synchronisation du compte entre la TV Android et l'ordinateur : favoris, reprises, catégories, chaînes masquées et ordre des chaînes se retrouvent maintenant des deux côtés pour les playlists M3U et les portails Stalker (identifiants traduits à la frontière du compte) ; un profil sans nom s'appelle « Principal » sur la TV comme sur l'ordinateur.

### Modifié
- Android : chaînes masquées et ordre des catégories propres à chaque profil. Une chaîne masquée par un profil reste visible pour les autres (elle n'est supprimée de l'appareil que si tous les profils la masquent) ; chaque profil garde son ordre de catégories. Les réglages actuels sont attribués à tous les profils existants, rien ne réapparaît ni ne bouge. Partagé entre appareils par nom de profil, sans gêner les versions plus anciennes.
- Bureau : les chaînes masquées et l'ordre des catégories sont désormais propres à chaque profil, comme sur Android. Une chaîne masquée par un profil reste visible pour les autres (elle n'est retirée du catalogue que si tous les profils la masquent), la numérotation des chaînes suit le profil actuel, et les réglages sont partagés avec le compte par nom de profil. Les chaînes déjà masquées le restent pour tous les profils.
- Numéros de chaîne par profil : les chaînes masquées par le profil courant ne laissent plus de trou (masquer les chaînes 1 et 2 fait de la 3 la chaîne 1) dans Direct, Guide, Favoris, mode simple, affichage du lecteur, récentes et saisie du numéro à la télécommande.

## Bureau 1.2.73 — 2026-11-18

### Ajouté
- Bureau : jauge de volume verticale (avec le pourcentage) au survol de l'icône son, et croix de fermeture sur le panneau latéral du lecteur.

### Corrigé
- Bureau : les sous-titres des fichiers convertis ne dérivent plus après une reprise ou un saut. Vidéo et sous-titres gardent les temps du fichier, et les repères s'alignent sur la vraie image-clé de départ de la conversion, y compris quand ils viennent du cache. Les repères qui se chevauchaient ne s'empilent plus sur deux lignes.

## [1.3.57] — 2026-11-18 (Android)

### Modifié
- Numéros de chaînes : les chaînes masquées ne comptent plus. Masquer les chaînes 1 et 2 fait de la 3 la chaîne 1, dans la liste comme à la télécommande. Les playlists M3U sans tvg-chno reçoivent aussi des numéros, utilisables au zapping.

## [1.3.56] — 2026-11-18 (Android)

## Bureau 1.2.72 — 2026-11-18

### Ajouté
- Bureau : les pistes choisies (audio, sous-titres) d'un film ou d'un épisode sont mémorisées et réappliquées à la réouverture — la conversion démarre directement sur la piste audio choisie et le sous-titre se réactive (instantané s'il est déjà en cache, extraction rapide sinon). 60 derniers titres mémorisés.

### Corrigé
- Bureau : la boucle de chargement en lecture convertie (après une à deux minutes de lecture, la vidéo patinait jusqu'à la fermeture/réouverture, sans cesse) — la conversion était servie à pleine vitesse : le tampon du lecteur se remplissait, il cessait de lire, ffmpeg restait bloqué et son fournisseur coupait sa connexion devenue inactive. La conversion est servie au rythme réel de la lecture (`-re` côté ffmpeg) — plus d'interruption si la source coupe les connexions inactives, et la lecture ne tire plus des dizaines de giga-octets du compte à chaque séance.
- Bureau : les sous-titres d'un fichier MKV/MP4 s'affichent en quelques secondes au lieu de quelques minutes, même en reprenant au milieu d'un épisode. L'extraction WebVTT part de la position de lecture (`-ss`, les pistes sont entrelacées dans le conteneur : sans lui, la position demandée n'est atteinte qu'après une longue lecture du fichier — mesuré : 5-6 minutes pour un épisode de 2 Go) et est servie au fil de l'eau : les premiers repères apparaissent presque aussitôt. Le panneau Pistes montre un indicateur d'extraction pendant la lecture. Choisir une autre piste (ou éteindre les sous-titres) annule la précédente : une extraction lente ne peut plus finir après coup et écraser un choix plus récent. Les repères extraits sont conservés en cache par média et piste : réouverture, retour en arrière ou saut = instantané quand c'est déjà en cache.
- Synchro des playlists M3U : elle échouait sur certains téléphones et box (NoClassDefFoundError) à cause d'une expression des formats de replay refusée par le moteur de regex d'Android ; même correction pour les noms de fichiers NAS.
- Mémoire : la recherche du programme d'une chaîne décalée ne charge plus des milliers de chaînes du même nom (manque de mémoire sur les TV à 128 Mo).

## [1.3.55] — 2026-11-17 (Android) · Bureau 1.2.71 · Worker

## Bureau 1.2.70 — 2026-11-17

### Corrigé
- Bureau : films et séries sans son quand le MP4 est refusé (HTTP 551) puis lus en MKV : la sonde ffmpeg est refaite sur l'adresse courante et l'audio est converti en AAC (remux), même si la sonde est impossible ; le container_extension annoncé passe avant un .mp4 deviné ; « Ouvrir dans VLC » reçoit l'adresse qui fonctionne (#202)
- Tableau de bord : le QR code d'appairage scanné sur la TV ouvre directement la confirmation quand on est déjà connecté sur le téléphone (cookie de session SameSite=Lax au lieu de Strict).
- Sans compte, la carte des Réglages › Sources propose d'envoyer une source depuis le téléphone (QR vers /envoyer, OK affiche le code) au lieu d'un QR vers la page de connexion ; les QR et adresses d'envoi et d'appairage affichent le site ultratv.dpdns.org et plus l'adresse de l'API

## [1.3.54] — 2026-11-17 (Android)

### Modifié
- Fiche série (TV) : « Aller à l'épisode » retiré, seul « Télécharger la saison » reste ; Haut et Bas suivent l'ordre de l'écran (onglets de saison, puis Télécharger la saison, puis épisodes).
### Corrigé
- Fiche film (TV) : Haut depuis « Titres similaires » remonte sur la distribution juste au-dessus, et non plus sur « Lecture ».
- Admin › Journaux : messages sur plusieurs lignes, identifiants et empreintes réduits ; le tableau ne déborde plus.

## [1.3.53] — 2026-11-17 (Android)

### Corrigé
- Fiche série (TV) : tous les onglets de saison restent accessibles (rangée pleine largeur qui défile, barre « Aller à l'épisode » / « Télécharger » sur sa ligne), Gauche/Droite passent à la saison voisine, Haut depuis le premier épisode va à l'onglet de la saison active, Bas mène au premier épisode, Gauche depuis la première saison revient à la colonne de gauche

## [1.3.52] — 2026-11-17 (Android)

### Corrigé
- Fiche série (TV) : Droite depuis le dernier élément d'une ligne de la colonne gauche (Lecture, étoile, dernier acteur) mène à l'épisode à reprendre (ou au premier), Gauche depuis un épisode revient sur « Lecture » ; plus de descente vers l'acteur ; noms de la distribution sur deux lignes à interligne normal et cellules alignées

## [1.3.51] — 2026-11-17 (Android) · Bureau 1.2.69 · Worker

### Corrigé
- Sport : le football du jour (scores des directs hors ligues suivies, ex. qualifications CAN) est lu directement chez ESPN depuis la TV, avec un User-Agent honnête, une requête par minute au plus et un recul en cas d'erreur ; la feuille d'un match ESPN est lue de la même façon. La route du Worker reste en secours (ESPN bloque les adresses Cloudflare).
- Télécommande : les flèches vont à l'élément le plus proche dans leur direction (navigation 2D), sans passer au bouton suivant ; redirections forcées retirées de la fiche série, du catalogue, de la recherche et du bandeau du Direct

## [1.3.50] — 2026-11-17 (Android) · Worker

### Ajouté
- Accueil : une rangée « Ajouts récents · serveur » par serveur Plex, Jellyfin, Emby ou NAS visible du profil (20 titres au plus, bibliothèques masquées exclues) et reprises de lecture des serveurs mêlées à « Reprendre la lecture »
### Modifié
- Tableau de bord, serveurs multimédias : un clic sur un serveur Plex l'ajoute (sans bouton Add), liste des serveurs configurés (type, badge, date, appareils, partage, suppression), retour sur la carte avec un message clair et refus des doublons (Plex, Jellyfin, Emby, NAS)
- Tableau de bord : les serveurs Jellyfin, Emby, Plex et NAS ne sont plus listés en double dans « Sources » ; ils n'apparaissent que dans la carte « Media servers ».

### Corrigé
- Tableau de bord : sur les cartes des serveurs multimédias et des sources Stalker, la note passe au-dessus des boutons ; Partager et Supprimer restent alignés sur une ligne.
- Synchro cloud : un même serveur Plex ajouté deux fois sur le site n'est plus lié deux fois, supprimer l'un des deux ne retire plus la source de la TV, une source du site absente de la TV est rajoutée même après une suppression (première lecture complète à chaque lancement), journal UtvCloud toujours écrit, même en 304
- Fiche série (TV) : Droite depuis « Reprendre », les boutons ou la distribution mène directement à l'épisode en cours, sans parcourir les acteurs un par un.

## [1.3.49] — 2026-11-17 (Android) · Bureau 1.2.68 · Worker

### Corrigé
- Plex, Jellyfin, Emby et NAS : « Mes bibliothèques » dans le menu latéral, rangées courtes par serveur avec « Tout voir », serveurs choisissables dans Films et Séries, indexation toujours faite (même si Films/Séries IPTV sont désactivés), serveur ajouté sur le site réessayé à chaque synchro avec message d'erreur, un même serveur Plex lié sur la TV et le site n'est plus dupliqué, liste des serveurs Plex du site mieux présentée
- Bureau : la lecture n'affichait aucune image quand la vidéo est en MPEG-2, en HEVC sans décodeur matériel ou en H.264 10 bits / 4:2:2 ; avec ffmpeg, la vidéo est maintenant convertie en H.264 (1080p maximum) et le son AAC reste converti à part. Une seule conversion ffmpeg reste vivante par hôte
- Bureau : le message d'échec de lecture indique la vraie cause (code HTTP du fournisseur, codec vidéo non pris en charge, serveur injoignable) au lieu de toujours évoquer la limite de connexions ; en cas de refus 403 / 458 / 509, l'autre format (m3u8 ou ts) est essayé avant de conclure
- Bureau : sans User-Agent choisi dans la source, les flux sont demandés avec celui de VLC (les fournisseurs refusent souvent celui d'Electron et de ffmpeg)
- Bureau : sans ffmpeg complet (Linux : encodeur H.264 absent du ffmpeg embarqué), le message dit comment l'installer (apt / dnf install ffmpeg, brew install ffmpeg sous macOS)
- Playlist M3U : les fichiers vidéo (.mp4, .mkv, .avi…), les chemins /movie/ et /series/ et les types tvg-type / group-title VOD sont rangés dans Films et Séries et lus comme de la VOD (position, durée, reprise) au lieu d'être pris pour des chaînes du Direct, pour un lien comme pour un fichier local
- Bureau, VOD : un film ou un épisode que Chromium ne lit pas (conteneur MKV / AVI, audio AC-3 / E-AC-3 / DTS) est remuxé par ffmpeg (vidéo copiée, audio AAC) avec sa durée, ou converti en H.264 si la vidéo est illisible ; le diagnostic couvre aussi la VOD

### Ajouté
- Bureau : « Ouvrir dans VLC » pour le direct, les films et les séries (panneau Lecteur et message d'échec), avec le User-Agent et le Referer de la source ; VLC est détecté dans Program Files et le registre (Windows), /Applications (macOS), le PATH, flatpak et snap (Linux)
- Bibliothèques Plex, Jellyfin, Emby et NAS : serveurs et bibliothèques visibles par profil (synchronisés avec les appareils), « Tout voir » ouvre la bibliothèque choisie, journaux de diagnostic UtvCloud/UtvMedia/UtvSync/UtvSport/UtvPlay sans secret
- Bureau : journal de lecture détaillé (format, conteneur, codecs sondés, décision de repli, code HTTP, redirections, User-Agent, délai jusqu'à la première image, erreurs du lecteur) dans le dossier des journaux, rotation à 5 Mo sur 3 fichiers, identifiants et jetons masqués ; bouton « Ouvrir le dossier des journaux » dans Réglages › À propos et dans le message d'échec

## [1.3.48] — 2026-11-17 (Android)

### Ajouté
- Enregistrements : emplacement au choix (mémoire interne, stockage de l'appareil, clé USB ou disque branché, partage NAS où le fichier est copié à la fin) ; deux enregistrements en même temps quand l'abonnement autorise deux connexions, programmation refusée avec un message au-delà (#180)

### Corrigé
- Deux enregistrements simultanés : la fin du premier ne coupe plus le second

## [1.3.47] — 2026-11-17 (Android)

### Ajouté
- Jellyfin, Emby, Plex et NAS (SMB) configurés depuis le tableau de bord du site : ils arrivent seuls sur les appareils du compte, qui s'y connectent sans aucune saisie à la télécommande (Plex : liaison du compte plex.tv sur le site, puis choix du serveur)
- Turc (premier jet à relire sur Weblate)

## [Bureau 1.2.67] — 2026-11-17

### Corrigé
- Windows, macOS et Linux : l'application démarre de nouveau (« Cannot find module './discovery.cjs' » en 1.2.66) ; le module de détection des serveurs du réseau local manquait dans l'installeur. Un test vérifie désormais que chaque module chargé au démarrage est empaqueté (#187)

## [1.3.46] — 2026-11-17 (Android)

### Corrigé
- Logo Ultra TV visible sur tous les thèmes : un liseré aux couleurs du thème détoure la tuile, qui se fondait dans les fonds sombres (Noir OLED, Bleu nuit, Forêt, Turquoise…)

## [1.3.45] — 2026-11-17 (Android)

### Ajouté
- Sport : scores et minute en direct de tout le football du jour (sélections nationales, qualifications CAN et Coupe du monde, matchs amicaux, championnats étrangers) via une source gratuite, pour les directs du guide qu'aucune ligue suivie ne couvre ; feuille de match avec temps forts et statistiques ; noms des sélections reconnus en français, anglais, espagnol et arabe
- Thème Turquoise (fond ardoise, accent bleu-vert des maquettes)

## [1.3.44] — 2026-11-17 (Android)

### Corrigé
- Sport : OK sur n'importe quelle carte « En direct » ouvre la feuille avec « Regarder sur vos chaînes » (meilleure qualité d'abord), y compris pour les compétitions sans score relié (qualifications CAN, etc.) : équipes, programme du guide et choix de la chaîne au lieu de lancer directement la première ; la feuille d'un match relié liste toutes les chaînes trouvées et affiche le nom de la compétition

## [1.3.43] — 2026-11-17 (Android)

### Corrigé
- Sport : les cartes « En direct » du filtre Tout affichent le score et la minute de tous les championnats (NHL, Champions League, matchs internationaux…) et ouvrent la feuille de match avec le bouton pour regarder la chaîne ; puces de chaînes de même hauteur et lisibles au focus, noms d'équipes sur une seule ligne, suffixe « - U21 » ignoré dans les titres

## [1.3.42] — 2026-11-17 (Android)

### Corrigé
- Sport (TV) : choisir une ligue figeait l'appli plusieurs secondes jusqu'à sa fermeture (analyse de tout le guide pour chaque match) ; les cartes « En direct » ont toutes la même hauteur.

## [1.3.41] — 2026-11-17 (Android) · Bureau 1.2.66 · Worker

### Corrigé
- Direct (TV) : un titre de programme contenant un retour à la ligne (données du guide) restait sur deux lignes et poussait le programme suivant hors de la carte.
- Réglages (TV) : espace vide supprimé entre le menu de gauche et la liste des rubriques.
- Sport : le nombre de matchs s'accorde correctement (« 1 match », « 2 matchs ») dans les 14 langues, sur Android et sur le bureau.
- Bureau : la lecture des VOD converties (AC-3 / E-AC-3 / DTS) restait figée sur la première image avec le chargeur au centre jusqu'au repli muet — le flux converti est un MPEG-TS continu qui n'annonce aucune durée ; ouvert comme un VOD, MSE restait sans durée et l'horloge de lecture ne démarrait jamais. Il est désormais ouvert comme un flux continu (durée infinie côté MSE), sans rattrapage de latence : la lecture démarre normalement.
- Bureau : une seule conversion ffmpeg vivante par hôte — le lecteur relançait une conversion (saut, changement de piste, tentative suivante) sans toujours fermer la requête suspendue précédente ; chaque ffmpeg orphelin gardait une connexion du compte (souvent limité en connexions) et le fournisseur finissait par ne plus rien servir. La nouvelle conversion remplace l'ancienne du même hôte.
- Espace Sport : plus d'erreur 502 sur la NBA, la Botola et la F1 — les requêtes vers les fournisseurs sportifs envoient désormais un User-Agent, une réponse vide de TheSportsDB (classements NBA, NHL, NFL, Ligue des champions…) n'est plus prise pour une panne, et chaque échec amont est journalisé sans clé

### Modifié
- Tableau de bord : une seule carte « Service de suivi » (service actuel et son état, Trakt et Simkl avec Connecter / Déconnecter, choix du service actif) ; nouvelle section « Profils » pour choisir les sources visibles de chaque profil, synchronisée avec les appareils.
- Site et tableau de bord : mise en page revue (plus de vide en fin de rangée, cartes côte à côte à la même hauteur avec boutons alignés, appairage sur deux colonnes, pages à carte unique centrées, mobile en pleine largeur).

### Ajouté
- Jellyfin et Emby : ajoute un serveur Jellyfin ou Emby comme source de bibliothèque (films, séries, reprise), sur Android et sur le bureau.
- Plex : liaison d'un compte Plex et lecture des bibliothèques du serveur (Android et bureau).
- NAS : parcours d'un partage réseau (dossiers, films et séries) comme source de bibliothèque, avec noms de fichiers nettoyés pour retrouver les affiches.
- Assistant d'ajout de bibliothèque en 3 étapes (trouver le serveur, se connecter, choisir les bibliothèques) avec détection des serveurs sur le réseau local.
- Écran « Mes bibliothèques » : état de chaque serveur (en ligne, relais, hors ligne), affiches avec progression et vue par dossiers pour le NAS.
- Sport multi-fournisseurs côté Worker : football-data, API-Football, Jolpica-F1 et TheSportsDB, avec repli d'un fournisseur à l'autre.
- Écran Sport unifié selon la maquette (Android et bureau) : feuille de match, classement complet, « Mes ligues » et mode sans spoiler.
- Bureau : « Depuis le début » sur le direct (Xtream avec archive), bouton « Retour au direct » pendant le rattrapage et « Regarder depuis le début » dans le guide (#176).

## [1.3.40] — 2026-11-16 (Android) · Bureau 1.2.65 · Worker

### Corrigé
- Direct (TV) : liste des chaînes, le nom prend toute la largeur libre (« CANAL+ Cinema » ne passe plus sur deux lignes) et le programme en cours n'affiche que son heure de début, pour laisser la place au titre.
- Casque Bluetooth : suivant / précédent changent de chaîne ou d'épisode ; son déclaré en flux média ; pause quand le casque est coupé.
- Le réglage « Numéros de chaîne » est respecté partout (listes, guide, favoris, sport, lecteur), sur téléphone comme sur TV.
- Mode simple (TV) : grandes icônes centrées dans les tuiles (elles paraissaient vides) et symboles des touches dessinés au lieu de glyphes absents de certaines polices.
- Bureau : en VOD, le panneau Pistes liste les pistes audio et les sous-titres du fichier (MP4/MKV, audio AC-3/DTS converti compris) ; changer de piste audio ou activer un sous-titre passe par l'ffmpeg embarqué.

### Ajouté
- Tableau de bord, alertes : traductions par langue (13 langues de l'appli) ; chaque appareil reçoit l'alerte dans sa langue, l'anglais sert de texte par défaut.
- Service de suivi au choix : Trakt ou Simkl (Réglages › Service de suivi, Android et bureau ; liaison depuis le tableau de bord). Simkl apparaît quand le serveur est configuré pour lui.
- « Disponible de ta liste » : quand un titre de ta watchlist apparaît dans ta playlist, une rangée de l'accueil et une notification te préviennent (comparaison faite sur l'appareil).
- Sport : « Aussi sur » regroupe les chaînes du guide qui diffusent le même match (équipes, compétition, horaire), avec qualité et langue (Android et bureau).
- Lecteur Android : « Diagnostic du flux » dans Statistiques (Bon / Moyen / Mauvais avec cause probable) et « Copier le rapport » sans identifiants.
- Rattrapage façon Kodi PVR (Android) : en replay, barre −10 s / +10 s, −1 min / +1 min, programme précédent / suivant, heure réelle, bouton « Direct » ; « Reculer de 5 min » sur un direct à archive ; formats M3U catchup (default, append, shift, flussonic, xc) ; heure Xtream dans le fuseau du serveur.
- Reprise d'un appareil à l'autre : « Envoyer vers… » dans le lecteur, et « Reprendre sur cet appareil ? » sur l'appareil choisi, à la même position (Android et bureau).
- Profils : chaque profil choisit les sources qu'il voit, et la source active suit le profil ; synchronisé entre appareils (Android et bureau).
- Recherche dans toutes les sources visibles du profil, avec la source indiquée sur chaque résultat (option dans Réglages › Sources).
- Horaires de visionnage et temps d'écran quotidien par profil (plages par jour, limite en minutes, écran de blocage, déverrouillage par code parental, avertissement 5 min avant) ; code parental ajouté au bureau.
- Simkl : connexion par le nouveau système Simkl (jetons renouvelés automatiquement).
- Android 7.1 et 8 (Fire TV Stick sous Fire OS 6) : l'appli s'installe désormais ; APK 32 bits dédié « android7 », choisi automatiquement par la mise à jour intégrée.

### Modifié
- Android : les grilles ne gardent en mémoire qu'une fenêtre du catalogue (gros catalogues) et le zapping depuis « Tout » ne charge plus tous les identifiants de chaînes.
- Direct sur téléphone : un toucher en plein écran n'affiche qu'une barre minimale ; pistes, sous-titres, guide et chaînes récentes derrière « Plus ».
- Mode simple : l'entrée « Télé » ouvre la liste des chaînes ; « Ouvrir sur » est respecté au démarrage ; option masquée sur téléphone et tablette.

## [1.3.39] — 2026-11-16 (Android) · Bureau 1.2.64 · Worker

### Ajouté
- Site ultratv.dpdns.org entièrement multilingue (anglais, français, espagnol, arabe, polonais) : connexion, inscription, tableau de bord, appairage, téléchargement ; sélecteur de langue en pied de page.
- Lecture : réglage « Qualité de lecture » (Auto / Maximale) ; le lecteur ne démarre plus sur la variante la plus basse (240p-360p) grâce à un débit initial réaliste et une montée plus rapide.
- Lecture : option « Lecture tunnelisée » (désactivée par défaut) pour les décodeurs matériels Google TV / Fire TV ; sans effet avec VLC.
- Le lecteur publie une session média système (titre, chaîne ou série, image, durée) et répond aux commandes lecture / pause / avance / retour de Google TV, Fire TV et des touches média.
- Favoris : export des chaînes en M3U (Android : fichier ou partage ; bureau : téléchargement), avec avertissement sur les identifiants contenus dans les liens.
- Réglages › Ouvrir sur : explication des choix, dont « Dernier écran ».
- Huit nouvelles langues (premier jet à relire sur Weblate), dans l'appli Android et sur le bureau : roumain, norvégien bokmål, tchèque, finnois, danois, grec, thaï, vietnamien.

### Modifié
- Dons : seulement Ko-fi et Liberapay. Le paiement par carte marocaine (ChariPay) est retiré de la page /donate ; l'ancienne adresse /donate/merci renvoie vers /donate.
- Worker : tout le stockage (comptes, appareils, synchro, télémétrie) passe de Cloudflare D1 + KV à Turso (région Francfort), sans perte : double écriture, copie et vérification à zéro écart avant la bascule. Les lignes de télémétrie d'info sont échantillonnées (1 sur 10) et dédoublonnées ; erreurs et plantages toujours gardés.
- Site : icônes, polices, manifeste, service worker et lecteur de QR servis comme fichiers statiques par Cloudflare, sans passer par le Worker (hors quota de requêtes).
- Changement automatique de fréquence d'écran plus fiable : cadence réelle détectée avant de changer de mode (23,976 à 60), aucun changement si elle est inconnue.
- Appairage et envoi : interrogation toutes les 5 s au lieu de 3 s.
- Journaux envoyés par lots (nouvelle route /api/events : un envoi toutes les 5 min, en arrière-plan ou à 50 lignes, erreurs sous 60 s) ; lignes d'info échantillonnées dès l'appareil.
- Synchro du compte adaptative : toutes les 2 min pendant 10 min après un changement, puis toutes les 10 min ; synchro au retour sur l'appli ; profils, favoris et reprises renvoyés seulement s'ils ont changé.
- Android : recherches TMDB économes pendant le défilement (anti-rebond, titres qui ne sont pas des films ignorés, « rien trouvé » mémorisé 30 jours, pause selon Retry-After).
- Android TV : caches vidés quand la mémoire manque, cache d'images selon la mémoire de l'appareil, tas et mémoire libre joints aux rapports de plantage.

### Corrigé
- Tailles des APK à jour sur la page /apk et dans le README (arm64 ≈ 36 Mo, 32 bits ≈ 34 Mo, universel ≈ 58 Mo, au lieu de 67, 52 et 227 Mo).
- Worker : panne générale (erreurs 500 sur la synchro, la configuration, les fiches et le guide) quand le quota gratuit quotidien des Durable Objects était épuisé. La limitation de débit des appareils passe par le limiteur natif de Cloudflare, et un Durable Object indisponible ne bloque plus les requêtes.
- Worker : plus d'appel Durable Object à chaque requête d'appareil (vérification de blocage IP) ; seuls les jetons faux sont comptés, par le limiteur natif.
- Synchro : la configuration n'était jamais renvoyée en « inchangée » (304) à cause de l'ETag faible ajouté par la compression de Cloudflare ; chaque appareil la retéléchargeait entièrement toutes les 2 minutes.
- Administration : la page /admin répondait « internal » depuis le passage à Turso (une requête par compte dépassait la limite de 50 sous-requêtes du Worker) ; lectures et suppressions groupées.
- Worker : recherches TMDB en série refusées (429) depuis le limiteur natif ; marge élargie pour retrouver les rafales permises auparavant.
- Android : manque de mémoire possible sur les TV à petit tas (128 Mo) en gérant les catégories ; l'appli demande désormais un tas élargi et l'ordre des catégories est appliqué sans allocation par comparaison.
- Worker (Turso) : les clés expirées (anciens caches KV) sont purgées chaque nuit, comme le faisait KV ; outil de migration des anciens comptes paginé pour rester sous la limite de sous-requêtes.
- Recherche Films / Séries : les titres des catégories désactivées ou masquées par le profil n'apparaissent plus (filtrage en mémoire, sans limite de paramètres SQL) ; réglages : chaque volet repart en haut ; annonces relues au retour sur l'appli.
- Plantage à l'ouverture du lecteur quand le titre ou l'adresse contient un « % » littéral (box waipu.tv) : décodage tolérant.
- Supprimer une source sur un appareil ou depuis le tableau de bord la retire partout ; une suppression faite hors ligne est renvoyée plus tard.
- Affectation des playlists aux appareils réparée (Android et bureau) : la fenêtre de partage affiche l'affectation actuelle, une même playlist peut aller sur plusieurs appareils, aussi depuis le tableau de bord.
- Fire TV : filtres de lancement séparés, bannière et icône déclarées sur l'activité, fonction Fire TV marquée facultative.

## [1.3.38] — 2026-11-16 (Android)

### Technique
- Mise à jour des dépendances (Dependabot) : Bump the android-mineures group in /android-native with 5 updates (#163).

## [1.3.37] — 2026-11-14 (Android)

### Corrigé
- Plantage sur les box sans appli « Fichiers » (sélecteur système absent) en choisissant le dossier de logos, une sauvegarde à exporter ou importer, ou un fichier M3U : un message s'affiche à la place.

## [1.3.36] — 2026-11-14 (Android, TV Samsung / LG)

### Ajouté
- **Samsung TV (Tizen)** et **LG TV (webOS)** : paquets natifs `.wgt` et `.ipk` de la même application web (Samsung Tizen 5.5+, modèles 2020+ ; LG webOS 6+, modèles 2021+). Transposition des touches de la télécommande (Retour, lecture/pause, chaînes +/−, Exit ; touches média enregistrées auprès de Tizen, Retour livré à l’appli sur webOS), HLS natif en dernier recours sans proxy CORS, polyfills Chromium 76, workflow `tv.yml` (artefacts, publication sur tag `tv-v*`). Voir `docs/tv.md`.

### Modifié
- « Appareil » au lieu de « TV » quand il s'agit de l'appareil (appairage, dissocier, liste des appareils), dans l'appli et sur le site : un téléphone ou une tablette n'est plus appelé TV.

## [1.3.35] — 2026-11-14 (Android)

### Ajouté
- Lecteur : résolution réelle et débit du flux dans la fiche d'infos ; bouton « Recharger » après 3 s de mise en mémoire tampon.

### Corrigé
- Ajout d'une source (Xtream, M3U, Stalker) : libellé de chaque champ toujours visible, formulaire au-dessus du clavier sur téléphone.

### Modifié
- Téléphone : marges latérales réduites (accueil, Direct, Films / Séries, Réglages).

## [1.3.34] — 2026-11-14 (Android)

### Ajouté
- Mode simple › Réglages : taille de l'affichage (petite, normale, grande), propre à chaque appareil.

## [1.3.33] — 2026-11-14 (Android)

### Corrigé
- Accueil : bandeau « À la une » bloqué sur « Chargement du catalogue… » pour un profil qui masque beaucoup de catégories (la sélection pioche maintenant dans un lot plus large).

## [1.3.32] — 2026-11-14 (Android)

### Modifié
- Bureau : paquets plus légers (seules les langues de l'appli embarquées pour Chromium, compression maximale des installeurs).

### Corrigé
- Interface en arabe : « Chargement du catalogue… » sans fin ; les chiffres arabo-indiens se retrouvaient dans les requêtes et les dates construites par l'appli (régression de la 1.3.30). Chiffres latins pour les calculs internes, textes arabes inchangés.

## [1.3.31] — 2026-11-14 (Android)

### Corrigé
- Réglages faits sur un autre appareil (Mac, autre TV) : la box les vérifie toutes les 2 min appli ouverte (avant : jusqu'à 10 min, ou au changement de profil).
- Accueil : les rangées (nouveautés, Top, chaînes, À la une) n'affichent que les catégories du profil courant.

## [bureau 1.2.63] — 2026-11-14

### Corrigé
- Bureau : réglages faits sur une TV (catégories, profils, langue), favoris et reprises vérifiés toutes les 2 min fenêtre visible et au retour sur la fenêtre (avant : configuration relue toutes les 6 h).

## [1.3.30] — 2026-11-14 (Android)

### Modifié
- Langue du profil : la langue choisie avant qu'elle appartienne au profil est reprise une fois par le profil courant, puis partagée (un profil en arabe sur une box s'affichait en français ailleurs).
- Changer de profil relance la synchro : catégories, langue et réglages du profil faits sur un autre appareil s'appliquent aussitôt.

## [bureau 1.2.62] — 2026-11-14

### Modifié
- Bureau › Catégories : les catégories actives s'affichent en premier, sans bouger quand on les active ou désactive.
- Bureau : catégories propres à chaque profil (comme sur TV), partagées avec les autres appareils ; Direct, Films, Séries, Guide, recherche et accueil n'affichent que celles du profil.

## [bureau 1.2.61] — 2026-11-14

### Ajouté
- Bureau : synchro des profils avec les autres appareils (création, renommage, suppression, couleur, langue de l'interface du profil ; jamais de code PIN).

## [1.3.29] — 2026-11-14 (Android)

### Ajouté
- Worker : langue de l'interface des profils et catégories masquées par profil partagées entre appareils.
- Profils : la langue de l'interface appartient au profil et suit sur tous les appareils.

### Modifié
- Gérer les catégories : les catégories sont propres à chaque profil (une catégorie masquée par tous les profils n'est plus téléchargée) et synchronisées ; activer / désactiver ne déplace plus la sélection.

### Corrigé
- Synchro : profils, favoris et reprises échangés à chaque synchro, même quand la configuration du compte n'a pas changé (un profil créé sur une autre TV n'apparaissait parfois jamais).
- Téléphone et tablette : deux Retour rapprochés à l'accueil ferment l'appli (l'appui long ne marche pas avec le geste Retour) ; sur TV, appui long inchangé.

## [bureau 1.2.60] — 2026-11-14

### Ajouté
- Bureau : ordre des catégories, ordre des chaînes (par profil) et chaînes masquées partagés avec les autres appareils ; Réglages › Catégories : ▲ ▼, « Trier de A à Z » et « Chaînes » (masquer, réordonner). Les réglages venus d'appareils que le bureau ne sait pas lire sont conservés et renvoyés tels quels.
- Bureau : adresse du site ultratv.dpdns.org affichée à l'appairage.

## [1.3.28] — 2026-11-14 (Android)

### Modifié
- Adresse du site : ultratv.dpdns.org (tableau de bord, téléchargements, dons) ; tv.weedy.dpdns.org reste l'adresse de l'API des applis et redirige ses pages vers le nouveau site.
- Applis (Android et bureau) : l'adresse du tableau de bord affichée et le QR d'appairage montrent ultratv.dpdns.org ; l'API reste sur tv.weedy.dpdns.org.

### Corrigé
- Box en arabe avec l'appli dans une autre langue : les chiffres (nombres de chaînes, compteurs, heures) s'affichaient en chiffres arabo-indiens ; ils suivent maintenant la langue choisie dans l'appli.
- Gérer les catégories : la catégorie en cours de déplacement est mise en évidence et affiche sa place (« 12 / 878 ») ; la liste la garde à l'écran.
- Profils synchronisés : un profil renommé est renommé sur les autres appareils (avant : supprimé puis recréé vide).

### Ajouté
- Ordre des chaînes d'une catégorie réglable depuis Gérer les catégories › Chaînes (▲ ▼), et synchronisé entre appareils (par profil), comme le « Déplacer » du Direct.
- Mode simple › Réglages : langue, taille du texte, thème et changement de profil.

## [1.3.27] — 2026-11-14 (Android)

### Ajouté
- Dons réguliers via Liberapay (page /donate, bouton Sponsor, README et site).
- Worker : ordre des catégories, chaînes masquées et profils (nom, couleur, profil Enfants, jamais le code PIN) partagés entre les appareils du compte ; un appareil plus ancien n'efface ni l'ordre ni les chaînes masquées.
- Mode simple : écran Réglages avec « Revenir au mode complet » (code parental demandé s'il existe) et « Tous les réglages ».
- Gérer les catégories : poignée d'ordre accessible à la télécommande (Droite puis OK, ▲ ▼), bouton « Trier de A à Z », et bouton « Chaînes » sur chaque catégorie du Direct pour masquer une ou plusieurs chaînes (retirées partout : liste, zapping, guide, recherche).
- Synchronisés entre appareils : profils (créés, modifiés ou supprimés sur une TV, ils le sont sur les autres ; le code PIN reste local), ordre des catégories et chaînes masquées.
- Tableau de bord : encart « Soutenir Ultra TV » (liens Ko-fi et Liberapay, sans script tiers).

### Corrigé
- Gérer les catégories : le filtre se refermait aussitôt ouvert, impossible d'y taper ; réordonner depuis une liste filtrée mélangeait l'ordre des autres catégories.
- Tableau de bord : menu du haut coupé (« Administration ») sur un écran moyen ou zoomé ; icônes seules quand la place manque.

### Modifié
- Touche Retour : un appui court ne ferme plus jamais l'appli (à l'accueil, il rappelle « Maintenez Retour pour quitter ») ; un appui long la ferme depuis n'importe quel écran.
- Serveur : comptes, appareils, jetons et caches stockés dans D1 au lieu de KV (100 fois plus d'écritures possibles en gratuit) ; migration automatique à la première utilisation de chaque compte.
- Site principal sur ultratv.dpdns.org ; tv.weedy.dpdns.org reste l'adresse de l'API des applis (pages redirigées vers le site principal), comme l'ancienne adresse workers.dev ; QR d'appairage des TV acceptés quelle que soit l'adresse affichée.

## [1.3.26] — 2026-11-14 (Android)

### Corrigé
- Télécommande : en revenant du menu latéral (Droite), le focus retourne sur l'élément qu'on avait quitté (ex. « Regarder » du bandeau) au lieu de l'élément le plus proche du menu.
- Appairage : « error: internal » quand le quota quotidien d'écritures du serveur était atteint ; la dernière activité des appareils et l'état partagé (favoris, reprise) ne consomment plus ce quota.
- Films, Séries et Direct : un nom de catégorie long passe sur deux lignes au lieu d'être coupé par « … ».
- Mode simple : le titre de l'affiche sélectionnée n'est plus rogné par l'anneau de sélection.

### Ajouté
- Page de dons (/donate) : montant au choix en dirhams, paiement par carte sur la page sécurisée de ChariPay ; aucune donnée bancaire ne passe par Ultra TV.
- Réglages › À propos › « Soutenir Ultra TV » : QR code Ko-fi sur TV (carte ou PayPal), ouverture de la page Ko-fi sur téléphone.

### Modifié
- Page de dons : Ko-fi (carte ou PayPal, depuis n'importe quel pays) proposé en premier ; ChariPay (cartes marocaines) en complément quand il sera ouvert.
- Téléphone : « Raccourcis » (Réglages › Affichage) remplace les trois lignes « Barre du bas · Onglet 2/3/4 » : un seul écran pour choisir les rubriques de la barre du bas et les ranger dans l'ordre voulu (▲ ▼), avec Réinitialiser.

## [1.3.25] — 2026-11-13 (Android)

### Modifié
- APK environ quatre fois plus légers : bibliothèques natives compressées et débarrassées de leurs symboles de débogage, versions publiées réduites aux processeurs ARM (box, téléphones, tablettes) — APK universel 218 → 55 Mo, arm64 66 → 34 Mo, armeabi-v7a 54 → 33 Mo. Plus d'APK x86_64 (émulateurs seulement).

## [1.3.24] — 2026-11-13 (Android)

### Modifié
- Base de données : moteur SQLite 3.49 embarqué dans l'application (au lieu de celui, souvent ancien, du système ; repli automatique sur le système si besoin) et cache de pages porté à 8 Mo — listes, guide et recherche plus rapides sur les box modestes.
- Démarrage et navigation plus rapides : profil de compilation enregistré sur une box Android TV réelle en parcourant les écrans principaux (accueil, Direct, Guide, Films, Séries, fiches, Recherche, Favoris, Réglages), au lieu d'une courte liste écrite à la main.

### Corrigé
- Zapping : maintenir CH+ / CH− (ou appuyer très vite) n'ouvre plus un flux par chaîne survolée — seule la chaîne finale est ouverte ; un appui isolé reste immédiat. Certains fournisseurs bloquaient le compte quelques minutes après une rafale d'ouvertures.

## [1.3.23] — 2026-11-13 (Android)

### Corrigé
- Stabilité : plusieurs plantages possibles évités (relecture d'un programme sur une adresse de chaîne inattendue, bandeau « À la une » sans catégorie, focus du lecteur, sous-titres et pause du direct pendant un changement d'état, durée de film aberrante).

### Modifié
- Performances : expressions de normalisation des noms de chaînes et d'association du guide compilées une seule fois (synchro et guide plus rapides sur les box modestes) ; épisodes de la série simple filtrés une fois.
- Ménage : environ 180 lignes de code mort retirées (anciens composants de fiche, fonctions et requêtes jamais appelées) et une dépendance inutilisée (journal OkHttp).

## [1.3.22] — 2026-11-13 (Android)

### Ajouté
- Mode simple sur tous les écrans : Films et Séries (onglets Nouveautés / Les mieux notés / De A à Z, grosses affiches, bouton Recherche), fiche d'un film (gros bouton Regarder, favori), série (épisode suivant en grand, saisons, épisodes « Vu »), Mes favoris (chaînes et titres, appui long pour retirer) et Recherche (micro, clavier en grandes touches, résultats en liste) ; sans menu latéral, Retour revient à l'écran précédent.

### Corrigé
- Boutons écrasés en simples traits (carrousel « À la une » de l'accueil : Regarder / Plus d'infos ; clavier de la recherche simple) : le passage à la ligne automatique ne s'applique plus qu'aux textes d'une ligne, et jamais dans les bandeaux « À la une » ni dans la surcouche du direct.
- Réglages : après une validation, le focus reste sur la ligne choisie au lieu de remonter en haut ; réglages sans effet retirés (« Menu : barre latérale / barre du haut ») ainsi que « Colonne des chaînes du guide » (largeur normale pour tous).

## [1.3.21] — 2026-11-13 (Android)

### Modifié
- Textes : la règle « passer à la ligne plutôt que couper » s'applique à tous les textes limités à 1, 2 ou 3 lignes (une ligne de plus quand ils dépassent) ; un mot n'est jamais coupé en deux (« Recherch / er ») : il reste sur sa ligne et réduit légèrement sa taille.
- Tableau de bord : les plantages déjà corrigés (versions antérieures à la correction) sont marqués « Réglé en x.y.z », masqués par défaut et exclus du compteur sur 24 h ; un plantage qui revient sur une version corrigée reste visible.

### Corrigé
- Mode simple : prénom affiché seulement s'il y a plusieurs profils, aides des tuiles en entier.

### Ajouté
- Recherche : appui long sur un résultat (chaîne, film, série) pour l'ajouter aux favoris ou l'en retirer, sans ouvrir la fiche ; un cœur marque les résultats déjà en favoris.

## [1.3.20] — 2026-11-13 (Android)

### Modifié
- Mode simple redessiné : accueil avec la date, « Bonsoir » et le prénom du profil, grande horloge, grande carte « Reprendre » (affiche, progression, temps restant) et cinq grandes tuiles sur une rangée ; liste des chaînes à gros caractères avec numéro, logo et programme en cours, onglets Toutes / Mes favoris et, sur TV, l'aperçu « En ce moment » (horaire, progression, programme suivant). Rappel des touches utiles en bas de l'écran.

## [1.3.19] — 2026-11-13 (Android)

### Ajouté
- Films et Séries : bouton « Recherche » (pastille en tête des onglets sur TV, loupe sur téléphone) qui ouvre une recherche limitée à la rubrique — « Recherche · Films » / « Recherche · Séries » ; seule la rubrique est interrogée (ni chaînes, ni guide), donc plus rapide.

## [1.3.18] — 2026-11-13 (Android)

### Corrigé
- Recherche : l'application pouvait être fermée par Android en pleine recherche (« ne répond pas ») sur une box chargée : le tri et le dédoublonnage des résultats tournaient sur le fil de l'affichage. Ils tournent désormais en arrière-plan.

## [1.3.17] — 2026-11-13 (Android)

### Corrigé
- Recherche : « Aucun résultat » (ou les résultats de la saisie précédente) s'affichait un moment avant les vrais résultats ; la liste est maintenant calculée avant la fin de la recherche, et le chargement reste affiché tant que l'écran n'a pas les résultats de la saisie en cours.

## [1.3.16] — 2026-11-13 (Android)

### Modifié
- Règle commune à tous les écrans et tous les appareils (TV, téléphone, tablette) : un texte qui dépasse sa ligne passe à la ligne (deux lignes) au lieu d'être coupé ; si la place manque en hauteur, il reste sur une ligne (et sur téléphone réduit d'abord sa taille avant « … »).

### Corrigé
- Recherche : plus aucun résultat quand l'index de recherche était incomplet et qu'une synchro tournait à l'ouverture (réparation abandonnée, jamais retentée depuis 1.3.5). Réparation retentée à chaque recherche et après chaque synchro, et recherche par début de titre si l'index ne rend rien.
- Lecteur, liste des chaînes : colonne des catégories plus large, noms longs (« FRANCE GÉNÉRALISTES ») sur deux lignes au lieu d'être coupés.
- Plantage quand une liste de chaînes, du guide ou d'affiches raccourcissait pendant l'affichage (resynchro, changement de catégorie) : « index 0 in ItemSnapshotList of size 0 ».

## [1.3.15] — 2026-11-13 (Android) et bureau 1.2.59

### Corrigé
- Réglages › Synchronisation : les quatre modes (Automatique, À chaque lancement, Planifiée, Manuelle) sont en liste avec leur description en entier, sur TV comme sur téléphone (les cartes côte à côte coupaient les textes, même sur un grand téléviseur).
- Bureau, Films et Séries : dans « À la une », l'affiche était posée sur le texte quand le titre n'a pas d'image paysage ; elle sert désormais de fond au rectangle, en fondu.
- Bureau, accueil : le carrousel « À la une » n'affichait parfois que le logo (image du fournisseur introuvable) ; il prend la première image qui se charge : fond Fanart, image paysage du fournisseur, puis affiche.

## [1.3.14] — 2026-11-13 (Android)

### Corrigé
- Téléphone, Réglages › Synchronisation : titre en double et coupé, bouton « Synchroniser maintenant » serré contre le texte, quatre modes tronqués côte à côte. L'état et le bouton sont l'un sous l'autre, et les modes forment une liste avec leur description en entier ; les boutons-pilules s'agrandissent avec leur libellé (2 lignes au plus).

### Ajouté
- Téléphone et tablette : règle commune à tous les écrans — un texte limité à une ligne réduit d'abord sa taille (jusqu'à 80 %) pour tenir en entier avant d'être coupé par « … », sans décaler la mise en page. La TV n'est pas concernée.

## [1.3.13] — 2026-11-13 (Android) et bureau 1.2.58

### Corrigé
- Sport : les chaînes réservées sans évènement (« NO EVENT STREAMING NOW », « No events »…) ne sont plus listées (Android et bureau) ; sur le bureau, la colonne des chaînes défile dans son cadre au lieu d'allonger la page sans fin.

## [Bureau 1.2.57] — 2026-11-13

### Corrigé
- Bureau : dans les réglages, les lignes d'une page longue (À propos : mises à jour automatiques, télémétrie) étaient écrasées et leurs textes se chevauchaient ; elles gardent maintenant leur hauteur et la page défile.
- Bureau : dans les réglages, un sélecteur large (Serveur DNS et ses six choix) écrasait le libellé en une colonne étroite qui débordait sur les lignes voisines ; il passe désormais sous le libellé quand la place manque.

## [1.3.12] — 2026-11-13 (Android)

### Corrigé
- HDR en direct : une chaîne dont le nom annonce le HDR (« HDR », « HDR10 », « HDR10+ ») affiche la pastille HDR même si le flux ne le signale pas, et démarre directement en sortie HDR (SurfaceView) sur un écran HDR avec le réglage automatique ; « HDR10+ » est reconnu dans les noms. Si le flux ne signale aucun HDR, sa signalisation couleur (sans adresse) est journalisée pour diagnostic.

## [Bureau 1.2.56] — 2026-11-13

### Modifié
- Bureau : la barre latérale affiche la phase de synchro en cours (Chaînes en direct, Films, Séries, Guide TV) à côté du pourcentage.

## [1.3.11] — 2026-11-13 (Android) et bureau 1.2.55

### Ajouté
- Écran d'ouverture : nouveau choix « Dernier écran utilisé » (Réglages › Affichage › Ouvrir sur) — l'application rouvre la dernière rubrique (Direct, Guide, Films, Séries, Sport, Favoris…) ; fiches, lecteur et réglages ne sont jamais rouverts.
- Bureau : réglage « Ouvrir sur » (Réglages › Affichage) — Accueil, Direct, Films, Séries, Guide ou Dernier écran.

## [1.3.10] — 2026-11-13 (Android) et bureau 1.2.54

### Corrigé
- Téléphone, direct : les boutons Volume + / Volume − (et la coupure du son) n'avaient aucun effet ; le lecteur les absorbait pour afficher les commandes. Ils sont désormais toujours laissés à Android.
- Bureau : la synchro semblait bloquée à 80 % pendant le téléchargement du guide TV quand le serveur n'en annonce pas la taille ; la progression avance désormais avec les données reçues, y compris pendant le repli chaîne par chaîne.

### Modifié
- Téléphone, direct en portrait : les actions (Pistes, Sous-titres, Favoris, Enregistrer…) tiennent sur une seule ligne qui défile au lieu de s'empiler sur sept lignes ; la liste des chaînes sous la vidéo gagne la place (titre répété masqué).

## [1.3.9] — 2026-11-13 (Android)

### Corrigé
- Téléphone : textes coupés dans les réglages — « Gérer les catégories » repensé pour petit écran (titre et onglets sur leurs propres lignes, filtre pleine largeur, « Tout activer / désactiver » en deux boutons égaux, noms de catégories en entier sur plusieurs lignes avec l'interrupteur à droite, ordre via ▲ ▼ ✓ au toucher, sans aides de télécommande) ; les lignes de réglages s'agrandissent avec leur texte (libellé sur 2 lignes, aide sur 3) au lieu d'être tronquées.

## [1.3.8] — 2026-11-13 (Android)

### Corrigé
- Ajout d'une source (téléphone) : le bouton « Ajouter et synchroniser » était coupé (« Ajouter et ») sur les petits écrans ; il prend toute la largeur restante et passe sur deux lignes si besoin.

## [1.3.7] — 2026-11-13 (Android)

### Ajouté
- Téléphone : **barre du bas personnalisable** (Réglages › Affichage › Barre du bas) — les trois rubriques entre Accueil et Plus se choisissent parmi Direct, Guide, Films, Séries, Sport, Favoris, Enregistrements et Téléchargements ; les autres restent dans « Plus ».
- Enregistrer le direct : choix de la fin — fin du programme, 30 min, 1 h, 2 h ou 3 h, jusqu'à une heure précise (trois prochaines heures pleines), ou jusqu'à l'arrêt manuel (8 h au plus).

### Corrigé
- Enregistrer le direct depuis le lecteur : l'enregistrement s'arrête à la fin du programme en cours (+ 10 min de marge ; 4 h sans guide) et le message indique l'heure de fin, au lieu d'une durée fixe de « 120 min max ».
- Enregistrement : un direct en flux continu (.ts) s'enregistrait sans fin (la durée n'était appliquée qu'au HLS) ; une coupure réseau effaçait ce qui avait été enregistré au lieu de le compléter ; la taille restait à 0 pendant l'enregistrement ; un enregistrement arrêté à la main était « annulé » au lieu d'être gardé. Avertissement quand l'abonnement n'autorise qu'une connexion (le fournisseur peut refuser l'enregistrement pendant la lecture).

### Modifié
- Films et Séries (téléphone) : tri, note, période et catégories sur une seule ligne, comme le Direct ; la rangée de tri n'est plus affichée deux fois (aussi sur TV en mode rangées).

## [1.3.6] — 2026-11-13 (Android) et bureau 1.2.53

### Modifié
- Fiche série (TV) : l'étoile (Trakt) est à droite du cœur, sur la même rangée que Lecture et Bande-annonce, au lieu d'être seule sur la ligne du dessous.

### Corrigé
- Accueil, Films et Séries (TV) : l'affiche ciblée recouvrait le titre de sa rangée (« Ma watchlist Trakt », Recommandé, Top 10, rangées par catégorie) ; les rangées réservent maintenant la place du zoom.
- Direct (TV) : pastille HDR10 / HLG / Dolby Vision affichée dès que le flux est reconnu, y compris au changement de chaîne (elle n'était relue que trois fois au début de la lecture). La détection lit aussi le format vidéo reçu et celui sorti par le décodeur : des chaînes HDR annoncées tardivement (flux TS / HLS) passaient pour du SDR, sans pastille et sans passage en sortie HDR.

### Ajouté
- Langue **Português (Brasil)** (Android et bureau), à choisir dans Réglages › Langue ; prise automatiquement sur un appareil en portugais. Premier jet à relire sur Weblate, comme le polonais.

## [1.3.5] — 2026-11-13 (Android) et bureau 1.2.52

### Corrigé
- Direct qui se fige au bout de quelques minutes sans message (image gelée, lecteur toujours « en lecture ») : le lecteur surveille maintenant la position et les images décodées, et se reconnecte tout seul après 10 s de gel. Auparavant, seul un chargement bloqué était rattrapé.
- Recherche (Android et bureau) : « Aucun résultat » s'affichait pendant la recherche (titres trouvés vides alors que les programmes du guide étaient encore cherchés, ou saisie pas encore prise en compte). Un indicateur de chargement reste affiché jusqu'à la fin de la recherche.

### Ajouté
- Menu latéral (TV), comme sur la maquette : nombre de favoris et « N en cours » pendant un enregistrement à côté des entrées du menu ouvert ; pastille d'accent sur l'icône Enregistrements quand le menu est replié.
- Barre latérale du bureau : nombre de favoris et « N en cours » pendant un enregistrement dans la barre large, pastille d'accent sur l'icône Enregistrements dans la barre repliée.

### Modifié
- Bureau 1.2.52 : la nouvelle barre latérale décrite en 1.3.4 (groupes Regarder et Ma liste, barre large ou repliée) arrive sur le bureau, qui n'avait pas été republié depuis.

## [1.3.4] — 2026-11-13 (Android)

### Ajouté
- **Thèmes de couleur** (Réglages › Affichage › Thème) : Bleu nuit, Forêt, Prune, Sable (clair) et Contraste élevé, en plus de Sombre, Clair, Automatique et Noir (OLED). Chaque thème a ses fonds, surfaces, focus et couleur d'accent (contrastes au niveau AAA) ; une couleur d'accent personnalisée reste prioritaire. Le lecteur reste sombre.
- Menu latéral : appui long sur le profil pour **renommer le profil actuel**.

### Corrigé
- Recherche bloquée sur « Recherche… » quand aucune source n'était marquée active (source active supprimée sans relais) : la première source est alors utilisée, partout dans l'appli.
- Recherche : depuis les résultats, Haut mène aux onglets (Tout, Films, Séries…) et aux tris, qui n'étaient plus atteignables à la télécommande ; la vérification de l'index n'est plus attendue avant chaque recherche.
- Menu latéral : pastille du profil rognée.
- Première synchronisation : un message long (« Le guide ne contient aucun programme… ») est raccourci proprement au lieu d'être coupé.
- Déchiffrement des identifiants de la source (Keystore) fait hors du thread principal : il pouvait figer l'interface un instant.

### Modifié
- Menu latéral refait (Android TV et bureau), d'après la maquette « Menu latéral » : deux groupes, **Regarder** (Accueil, Direct, Guide, Sport, Films, Séries) et **Ma liste** (Favoris, Enregistrements, Téléchargements), avec Abonnement et Réglages en bas, près du profil. Page ouverte signalée par un fond teinté et une barre d'accent au lieu d'un aplat plein ; le focus garde la pastille claire. Synchro : anneau de progression (menu replié), barre et pourcentage (menu ouvert).
- TV : entrées de 56 px au plus, têtes de groupe de même hauteur replié / ouvert (les entrées ne bougent plus verticalement à l'ouverture).
- Bureau : barre latérale large par défaut (libellés, groupes, champ Recherche avec le raccourci « / », profil « Changer de profil »), repliable avec le bouton en haut ; toujours repliée sous 1 100 px de large.

## [1.3.3] — 2026-11-13 (Android) et bureau 1.2.51

### Corrigé
- Recherche (Android) : un titre avec un trait d'union ou une apostrophe n'était pas trouvé, même tapé exactement (« Spider-Man », « L'Odyssée » : la saisie devenait « spiderman », « lodyssée », absents de l'index). La saisie est maintenant découpée comme l'index.
- Recherche (Android) : avec un mot très courant, les résultats s'arrêtaient au plafond dans l'ordre de la table et le titre cherché pouvait manquer ; les titres qui commencent par la saisie sont désormais ajoutés en tête.
- Recherche (Android) : index de recherche réparé automatiquement s'il a été laissé incomplet par une première synchro interrompue (appli tuée, box en veille) ; les titres ajoutés ensuite n'étaient plus jamais trouvés.
- Recherche (Android TV) : tous les résultats sont désormais accessibles. Auparavant, l'écran annonçait par exemple « 30 » films et séries mais n'en affichait que 12 (deux rangées), sans moyen d'atteindre la suite ; les chaînes étaient limitées à 6. Le plafond de 40 résultats par type passe à 500 (Android) et de 30 à 400 (bureau).

### Modifié
- Recherche refaite (Android TV, téléphone, bureau) : **onglets par type** (Tout, Films, Séries, Chaînes, Au programme) avec leur nombre réel de résultats, **tri** Pertinence / A–Z / Année / Note, **meilleur résultat** mis en avant (titre identique ou qui commence par la saisie). Sur TV, l'onglet « Tout » montre une rangée par type qui défile jusqu'au dernier résultat avec un compteur « 1–6 sur 18 » et « Tout voir » ; l'onglet d'un type replie le clavier et affiche la grille complète (8 colonnes), avec en tri A–Z un rail de lettres pour sauter directement. Avant la saisie : recherches récentes (et « Effacer l'historique ») et ajouts récents. Aucun titre exact : « Vouliez-vous dire … ? » et titres proches. Téléphone : pastilles d'onglets et de tri, listes complètes par type.
- Pertinence : titre identique > commence par la saisie > contient le mot entier > le reste, puis le plus récent.

### Ajouté
- Catalogue Films et Séries (Android et bureau) : tri **A–Z**, qui ignore les articles en tête (« The Office » à O, « Les Nuits courtes » à N) et les accents. Android : les clés de tri des titres déjà en base sont recalculées une fois, au premier choix de ce tri. Bureau : dans « Tout », proposé jusqu'à 20 000 titres (tri en mémoire) ; toujours disponible dans une catégorie.

## [1.3.2] — 2026-11-12 (Android)

### Corrigé
- Worker : les liens `/download/windows`, `/mac` et `/linux*` renvoyaient à la page des versions au lieu du fichier quand plus de 20 versions Android ou pré-versions avaient été publiées après la dernière version bureau ; les 100 dernières versions sont maintenant lues.
- Appui long sur OK (menu d'actions d'une chaîne, d'un film, d'un épisode) : le menu reste ouvert au relâchement de la touche. Auparavant, le relâchement validait la première ligne (« Ajouter aux favoris ») et refermait le menu.

### Modifié
- Lecteur (TV) : la liste des chaînes s'ouvre de nouveau à gauche, sur fond translucide (la chaîne regardée reste visible). La colonne des catégories est repliée pendant le parcours des chaînes ; Gauche la déplie.

## [1.3.1] — 2026-11-12 (Android) et bureau 1.2.50

### Ajouté
- Linux : paquets **.deb** (Debian, Ubuntu) et **.rpm** (Fedora, openSUSE) en plus de l'AppImage, avec le ffmpeg minimal inclus ; liens stables `/download/linux-deb` et `/download/linux-rpm` (`/download/linux` reste l'AppImage). Installée par paquet, l'appli ne tente pas de se mettre à jour seule : elle affiche « Nouvelle version disponible » avec un lien vers le nouveau paquet ; l'AppImage garde la mise à jour automatique.
- Lecteur film / épisode (Android et bureau) : **avance et retour rapides** avec Gauche / Droite (flèches du clavier sur le bureau, touches Avance / Retour rapide de la télécommande). Un appui déplace une position visée de ±10 s ; en maintenant la touche, le pas grandit (30 s, 60 s puis 120 s, plafonné à 2 % de la durée). Un curseur cible montre l'heure visée et l'écart (« +2:30 », « −0:40 ») ; le saut a lieu au relâchement ou sur OK / Entrée, Retour / Échap annule. Sur TV, commandes masquées, Gauche / Droite les affiche avec le focus sur la barre de progression (Haut / Bas pour aller aux boutons) ; avant, elles déplaçaient le focus entre les boutons au lieu de la lecture. Sens inversé en arabe ; le Direct n'est pas modifié.
- Images Fanart.tv et TVmaze plus légères (Android et bureau) : fonds, vignettes et logos sont servis en WebP à la bonne taille par [wsrv.nl](https://wsrv.nl), service open source de redimensionnement (fonds 1280 px, 960 px en économie de mémoire ; vignettes 640 px ; logos 500 px). Les images TMDB et celles des autres hôtes ne sont pas concernées ; si wsrv.nl ne répond pas en 4 s, l'image d'origine est chargée. Réglage **Optimiser les images**, activé par défaut (Android : Réglages › Mémoire et stockage ; bureau : Réglages › Affichage).
- Réglages › À propos (Android et bureau) : section **Sources des données** — TMDB avec sa mention d'attribution (ajoutée sur le bureau, où elle manquait), Fanart.tv, TVmaze (données sous licence CC BY-SA 4.0), TheSportsDB, OMDb, TheIntroDB, chacun avec son adresse. Sur TV, les adresses sont affichées en clair ; sur le bureau, les liens s'ouvrent dans le navigateur.
- Bureau : **déplacer une chaîne** dans les Favoris et dans une catégorie du Direct — « Déplacer » (clic droit, touche M ou bouton) puis flèches Haut / Bas, Entrée pour valider, Échap pour annuler ; ou glisser-déposer avec un trait d'insertion. « Rétablir l'ordre » revient à l'ordre de la source. Le zapping et la liste des chaînes du lecteur suivent l'ordre choisi. L'ordre est mémorisé par profil sur l'appareil, comme sur Android (il n'est pas envoyé au cloud).
- **Format de l'heure** (Android et bureau) : réglage Automatique / 12 heures / 24 heures dans Réglages › Affichage, appliqué partout où une heure s'affiche (horloges, Direct, guide, Sport, rappels, enregistrements, heure de fin du lecteur, synchronisation planifiée). Automatique suit le système ou la langue ; en 12 h, AM / PM suivent la langue de l'appli. Réglage propre à chaque appareil.
- Thèmes (Android et bureau) : nouveau thème **Noir (OLED)** (fond #000000, surfaces très sombres) et **six couleurs d'accent** de plus (bleu océan, vert émeraude, ambre, turquoise, indigo, fuchsia), soit douze ; texte sur l'accent toujours lisible (contraste ≥ 4,5:1). Les thèmes existants ne changent pas, le lecteur reste sombre.
- Android TV : réglage **Zapper avec Haut / Bas** (Réglages › Lecture). Par défaut, en Direct plein écran, Gauche / Droite changent de chaîne et Haut / Bas affichent les infos ; activé, c'est l'inverse (comportement des versions précédentes). Les touches Chaîne + / − zappent toujours.

### Corrigé
- Android : les tampons de la pause du direct (timeshift) laissés sur le disque par un plantage ou une appli tuée sont supprimés au lancement de l'appli (avant : seulement à l'ouverture suivante du lecteur).
- Android (accueil TV) : en revenant sur « À la une » ou sur les raccourcis, la page remonte tout en haut ; la salutation et l'heure ne restaient plus affichées (le défilement automatique vers le bouton s'arrêtait avant l'en-tête).
- Android (accueil TV) : plus de va-et-vient de la page quand on passe d'un bouton à l'autre dans « À la une » et les raccourcis (le défilement automatique ne déplace plus la page tant que le focus est dans le bloc du haut).

### Modifié
- Performances sur les box Android TV de classe 2 Go (mesurées sur une box 4 cœurs / 1,9 Go, jusque-là classée « moyenne ») : elles reçoivent maintenant l'interface allégée — plus d'animation d'ouverture, de fondu ni de zoom de focus, plus de fond flou, et aperçu vidéo du Direct désactivé en « Auto » (Réglages › Lecture › Aperçu vidéo : « Activé » le rétablit ; Réglages › Affichage › Animations rétablit les animations). La lecture vidéo n'est pas bridée.
- Accueil (Android) : « À la une » ne défile que lorsque les animations sont au niveau complet (sinon un seul titre est préparé, au lieu de six) ; notes, logos et calendrier des épisodes ne se chargent que lorsque la télécommande est au repos, deux séries à la fois. Profil de précompilation complété avec les fiches, le lecteur et la rubrique Sport (non régénéré). Scripts de mesure dans `android-native/tools/perf/`.

## [1.3.0] — 2026-11-12 (Android) et bureau 1.2.49

### Corrigé
- Titres des épisodes (Android et bureau) : quand TMDB n'a pas de titres dans la langue de l'appli (il renvoie lui-même « Épisode 3 »), les titres anglais sont repris, sinon ceux de la langue d'origine de la série ; résumés et vignettes restent dans la langue de l'appli quand ils existent.

## [1.2.99] — 2026-11-12 (Android) et bureau 1.2.48

### Ajouté
- Android (TV) : **logo officiel du titre** (Fanart.tv) à la place du titre texte sur les fiches film et série et dans « À la une » de l'accueil, **fond HD** sur une fiche film qui n'en a pas ; le texte reste affiché tant que l'image manque.
- Android (TV) : fiche série, ligne **« Prochain épisode : S2 É5 · titre · date »** (sinon « Série terminée » ou « Dernier épisode diffusé ») d'après TVmaze ; accueil, rangée **« Nouveaux épisodes »** (séries en cours ou favorites dont un épisode est sorti ces 7 derniers jours ou sort dans les 7 jours), réglable dans Réglages › Affichage.
- Android (TV) : rubrique Sport, **écussons des équipes** (football, basket, rugby) à côté des noms sur les cartes « En direct » et dans « À venir » (TheSportsDB, mémorisés 30 jours).
- Bureau : rubrique **Sport** (facultative, Réglages › Affichage) comme sur Android TV : onglets par discipline, « En direct maintenant » avec écussons, « À venir · 48 h », « Chaînes sport », rangée « Sport en direct » sur l'accueil.
- Bureau : bouton **Épisodes** dans le lecteur des séries (touche E) : saisons, épisode en cours, progression, lecture d'un autre épisode.
- Bureau : **rappels** depuis le guide et Sport (notification système une minute avant, clic = la chaîne ; rattrapés jusqu'à 10 min après le début si l'appli était fermée) et **enregistrements** (immédiats ou programmés, −2 min / +5 min, fichier .ts dans Vidéos/Ultra TV ou le dossier choisi ; avertissement quand l'abonnement n'a plus de connexion libre ; l'appli doit rester ouverte). Écran « Enregistrés » : en cours, programmés, terminés et rappels.
- Android : **titres des épisodes** tirés de TMDB (langue de l'appli) quand la source n'a que « Episode 1, 2… », « E02 » ou un titre vide, sur les fiches série TV et tactile (et dans « Continuer à regarder ») ; résumé, vignette et durée ajoutés s'ils manquent.
- Bureau : **titres des épisodes** tirés de TMDB (langue de l'appli) quand la source n'a que « Episode 1, 2… », « E02 » ou un titre vide, sur la fiche série et dans le panneau Épisodes du lecteur ; résumé et vignette ajoutés s'ils manquent.
- Bureau : logo du titre et fond HD (Fanart.tv) sur les fiches et « À la une », prochain épisode des séries et rangée « Nouveaux épisodes » (TVmaze).
- Worker : relais pour les appareils appairés (clés côté serveur, réponses réduites, cache, débit limité) vers **Fanart.tv** (logo officiel du titre, fond HD ; secret `FANART_API_KEY`), **TVmaze** (épisodes précédent et prochain d'une série, sans clé) et **TheSportsDB** (écusson et compétition d'une équipe ; clé publique gratuite, ou secret `SPORTSDB_API_KEY`). Le proxy TMDB accepte `external_ids` (identifiants IMDb et TheTVDB).

### Corrigé
- Android : plantage « Compose Runtime internal error » quand le contenu d'un écran disparaît d'un coup (sources retirées, liste rafraîchie) : le menu latéral renvoyait le focus vers la page en pleine recomposition (Fire TV et autres box).
- Android (Sport) : équipes reconnues dans les titres « Compétition | Équipe A / Équipe B » (écussons affichés), un autre sport (« Ski alpin : Coupe du monde ») n'est plus classé en football, plus de minute de jeu fausse (le début du programme n'est pas le coup d'envoi), un même programme diffusé sur plusieurs chaînes n'apparaît qu'une fois.
- Android (accueil) : plus de numéro de la source sur les cartes de chaînes (souvent propre à une catégorie : « 2 » partout), date des épisodes avec le mois (« mar. 17 nov. »).
- Android : un appareil révoqué depuis le tableau de bord retire les sources reçues du cloud (adresses et identifiants de l'abonnement), oublie l'appairage et l'indique ; les sources ajoutées à la main restent. La révocation est vue au retour sur l'appli et au plus toutes les 10 minutes (avant : au lancement suivant ou toutes les 6 h, et les sources restaient) ; elle s'applique aussi à un appareil déjà révoqué avant cette version.

### Modifié
- README et site : captures de la nouvelle interface réalisées avec un catalogue entièrement fictif (FR, EN, AR, bureau), bannière refaite, textes mis à jour (Sport, Fanart.tv, TVmaze, révocation).

## [1.2.98] — 2026-11-12 (Android) et bureau 1.2.47

### Corrigé
- Android : plantage du lecteur (« Key was already used ») quand une même chaîne apparaissait deux fois dans la liste des chaînes ; la chaîne n'y figure plus qu'une fois, et le zapping ne boucle plus sur elle (liste du lecteur, file de zapping, rangées de chaînes de l'accueil).
- Android : plantage quand une liste paginée (chaînes, films, séries) rétrécissait pendant son affichage, par exemple pendant la synchronisation qui suit l'appairage.
- Android : fiche série, le bouton « Bande-annonce » apparaît aussi quand la série n'a pas de bande-annonce dans la langue de l'appli (repli sur l'anglais).
- Android : le bandeau d'une alerte se ferme avec Retour (ou d'un toucher sur mobile), indique « Retour : fermer » et montre le temps restant avant de disparaître.

### Modifié
- Worker : l'ancienne adresse workers.dev ne sert plus le site : toute page (accueil, connexion, tableau de bord, administration, téléchargements, QR des applis installées, retour Trakt) redirige vers la même page de tv.weedy.dpdns.org ; l'API des applis installées y reste servie. Trakt revient toujours par l'adresse déclarée chez Trakt puis poursuit sur la nouvelle : aucune modification de l'application Trakt nécessaire.
- Worker : le proxy TMDB accepte `include_video_language` (bandes-annonces dans une autre langue).

### Modifié
- Bureau : nouvelle interface (design v2). Thèmes sombre et clair redessinés (Réglages › Affichage › Thème : Automatique, Sombre ou Clair), survol à la souris et focus clavier au même rendu, animation d'ouverture de 700 ms qui ne retarde jamais le chargement.
  - Surcouche du Direct : identité de la chaîne en haut (grand numéro, logo, nom, pastilles En direct, qualité, HDR si annoncé, Favori) et horloge ; en bas, cinq chaînes récentes, le programme en cours avec le temps restant, une carte « Ensuite », le ruban de la soirée (précédent, en cours, suivants) et une rangée de boutons ronds dont seul celui qui a le focus ou le survol affiche son libellé. Mêmes touches et mêmes étages qu'avant.
  - Liste des chaînes du lecteur : feuille à droite avec onglets Chaînes / Favoris, catégories et lignes (numéro, logo, nom, programme en cours, progression, « En cours »).
  - Guide : aperçu et programme choisi en haut avec « Regarder », puces des jours et puces de catégories (Favoris, Tout et chaque catégorie avec son nombre) qui filtrent la grille, ligne « maintenant » avec l'heure.
  - Accueil (salutation, raccourcis, « En direct maintenant », « Reprendre »), Films et Séries (« À la une » et « Reprendre »), fiches film et série, lecteurs film et série (bulle de temps, reste et heure de fin, carte « Épisode suivant ») et Réglages (rubriques avec résumé, lignes regroupées en une carte).
  - Outils : `web/scripts/screens.mjs` produit des captures 1920×1080 en sombre et en clair à partir d'un catalogue fictif (build avec `VITE_DEMO=1`, jamais livré).
- Android : nouvelle interface, première partie (thèmes, lecteur du Direct, animation d'ouverture). Les autres écrans suivront.
  - Thèmes sombre et clair redessinés (nouvelles couleurs, focus en fond clair sur thème sombre et inversement). Réglages › Affichage › Thème : Automatique (suit le système ; sur une TV, Sombre), Sombre ou Clair. Le lecteur reste toujours sombre, posé sur la vidéo.
  - Surcouche du Direct : identité de la chaîne en haut à gauche (numéro, logo, nom, pastilles En direct, qualité, HDR10 / HLG / Dolby Vision, Favori) et horloge à droite ; en bas, la rangée « Récentes » (Gauche / Droite pour parcourir, Haut depuis la barre, Bas ou Retour pour revenir), le programme en cours, une carte « Ensuite » avec « Me rappeler » et « Enregistrer », le ruban de la soirée (précédent, en cours avec sa progression, suivants) et une barre de boutons ronds dont seul celui qui a le focus affiche son libellé. Le ruban est masqué sans guide. Mêmes touches et mêmes comportements qu'avant.
  - Liste des chaînes du lecteur : feuille flottante à droite avec onglets Chaînes / Favoris, colonne des catégories et lignes de chaînes (numéro, logo, nom, programme en cours, progression, « En cours »). Le bloc « Sélection » disparaît : la ligne de la chaîne affiche déjà son programme.
  - Animation d'ouverture de 700 ms (le logo apparaît, le « play » s'illumine, puis s'efface vers l'accueil). Elle ne retarde jamais le chargement ; simple fondu de 200 ms sur les box à faible mémoire ; aucune animation si l'appareil les désactive.
  - Réglages redessinés : à gauche le grand titre et la liste des rubriques, chacune avec un résumé d'état d'une ligne (nombre de sources et types, dernière synchronisation, thème et Sport, langue, version…), la rubrique ouverte en couleurs de focus ; à droite le titre de la rubrique, sa description et les réglages regroupés dans des cartes arrondies (libellé et aide à gauche, interrupteur à l'accent ou valeur et chevron à droite, ligne focalisée en couleurs de focus). Sur téléphone : même style, liste puis détail. Thèmes sombre et clair. Mêmes rubriques, mêmes options et mêmes comportements qu'avant.
  - Films et Séries (télécommande) : onglets de catégories, grande vignette « À la une » (titre, année, note, Regarder) puis rangées d'affiches ; l'affiche focalisée est cerclée et montre son titre dessous. Même rendu en thème clair. La liste de catégories + grille, les filtres et la navigation restent inchangés.
  - Fiche film : bouton retour rond, pastilles (année, genres, qualité, langues), grand titre, notes (IMDb, critiques, durée), synopsis, barre de reprise, actions (Reprendre, Depuis le début, Bande-annonce, Favori) et Distribution juste dessous. Fiche série : colonne de gauche (titre, infos, synopsis, actions, Distribution), saisons en onglets et liste d'épisodes à droite (vignette, titre, « Vu » / temps restant, résumé, progression).
  - Lecteur des films et séries : titre et pastilles (qualité, HDR10 / HLG / Dolby Vision, codec, audio) en haut avec l'horloge ; barre de lecture avec partie déjà chargée, repères d'intro et de générique, bulle de temps après un saut ; « reste X · fin à HH:MM » ; boutons ronds à gauche (seul celui qui a le focus montre son libellé) et pastilles à droite (Pistes, Sous-titres, Vitesse, Format, Veille). « Passer l'intro » redessiné, et carte « Épisode suivant dans N s » pendant les 15 dernières secondes d'un épisode (le passage à la suite reste celui de la fin de lecture). Le lecteur reste toujours sombre.
- Android : nouvelle interface, deuxième partie (Accueil, Guide TV, Sport), thèmes sombre et clair.
  - Accueil TV : salutation selon l'heure avec le nombre de sources, de chaînes, de films et de séries, et l'heure ; « À la une » en carte arrondie (Regarder / Plus d'infos) avec, à droite, six raccourcis en grille (Direct, Guide TV, Films, Séries, Favoris, et Sport quand la rubrique est activée, avec son nombre de directs) ; rangée « En direct maintenant » (numéro, nom, horaire, programme en cours et sa progression) ; rangée « Reprendre » en cartes avec le titre sur l'image. Les chaînes de l'accueil se lancent toujours avec le contexte Direct (zapping, fiche Info, pause en différé).
  - Guide TV : aperçu de la chaîne à gauche, programme sélectionné à droite avec « Regarder », « Me rappeler » et « Enregistrer » (les deux derniers seulement quand le programme le permet) ; jours, puis **catégories de chaînes** (Favoris, Toutes et les catégories réelles de votre source avec leur nombre de chaînes) qui filtrent la grille ; colonne des chaînes en cartes (numéro, logo, nom), programme en cours teinté, ligne et pastille « maintenant ». Le délai de l'aperçu, le dialogue d'actions (appui sur un programme) et le défilement du temps sont inchangés. La barre d'aide des touches est retirée de l'écran.
  - Sport : onglets de discipline (Tout, puis Football, Basket, Tennis, Combat, Moteur, Rugby selon ce que le guide contient), cartes « En direct maintenant » (compétition, équipes, minute de jeu, chaîne, progression), liste « À venir · 48 h » avec « Me rappeler » (qui devient « Rappel activé ») et « Enregistrer », grille « Chaînes sport » avec le programme en cours.
  - Rendu fidèle sur le thème clair ; aucun flou, animations minimales, listes paresseuses (box à faible mémoire inchangées). Disposition tactile adaptée au même style.

## [1.2.97] — 2026-11-12 (Android)

### Corrigé
- Android : les vidéos HDR (HDR10, HLG, Dolby Vision) ne paraissent plus ternes sur NVIDIA Shield, téléphones et tablettes, ni après un repli sur VLC. La TextureView, utilisée par défaut sur ces appareils, ne sait pas sortir de HDR : sur un écran HDR, avec le réglage Surface vidéo sur « Auto », la lecture HDR est relancée automatiquement en SurfaceView (position conservée en VOD). Si la SurfaceView n'affiche aucune image, l'appli revient à la TextureView et s'en souvient pour l'appareil. Pour un contenu HDR, le repli privilégie le décodage matériel avant le décodage logiciel.

### Ajouté
- Android (TV et tactile) : rubrique **Sport** facultative, désactivée par défaut (Réglages › Affichage › Rubrique Sport). Une fois activée, une entrée « Sport » apparaît dans le menu (rail TV, rail et feuille « Plus » tactiles) et l'accueil TV affiche une rangée « Sport en direct ». L'écran regroupe « En direct maintenant » (programmes de sport en cours, chaînes de sport d'abord ; OK lance la chaîne avec le zapping habituel), « À venir (48 h) » par jour avec « Me rappeler » et « Enregistrer », et « Chaînes sport ». Tout vient du guide et des catégories de votre propre source (aucun service externe) ; la détection est insensible à la casse et aux accents (français, anglais, espagnol, arabe, polonais). Sans guide, l'écran l'explique et renvoie vers les réglages de synchronisation.
- Android : les anomalies de lecture (bascule de moteur ou de décodeur, échec final) sont remontées dans les journaux du serveur, avec le type d'erreur, le moteur, la résolution et le codec (jamais d'adresse), pour repérer les problèmes que personne ne signale. Appareils appairés avec la télémétrie active seulement.

## [1.2.96] — 2026-11-12 (Android) · Bureau 1.2.46 · Worker

### Modifié
- Nouvelle adresse principale du Worker : **https://tv.weedy.dpdns.org** (tableau de bord, `/apk`, `/envoyer`, `/download/*`), car `workers.dev` est bloqué sur certains réseaux et box. Android et bureau basculent automatiquement sur l'autre adresse en cas de panne réseau (DNS, connexion, TLS, délai) et retiennent celle qui répond ; l'ancienne adresse `workers.dev` reste active et l'ancien défaut enregistré dans les Réglages est traité comme « défaut ». Nouveau code Downloader **5189921** : il ouvre `tv.weedy.dpdns.org/apk` (remplace 5447141). README, site et messages de l'appli mis à jour.

## [1.2.95] — 2026-11-12 (Android)

### Corrigé
- Android (TV, box, Fire TV) : plus de bascule à tort en « décodage logiciel » au démarrage d'une chaîne, ni de boucle entre moteurs sur les flux 4K. La vérification « image noire » copiait la surface vidéo, que les box Amlogic et Fire TV affichent sur un plan séparé : la copie revenait noire alors que l'image s'affichait. Elle ne s'applique plus qu'aux téléphones (TextureView).

## [1.2.94] — 2026-11-12 (Android) · Worker

### Corrigé
- Android (TV), Direct : après « Déplacer » (Valider ou Annuler), le focus reste sur la chaîne déplacée au lieu de revenir sur la catégorie « Favoris ».

### Modifié
- Site : l'appairage passe en premier (tableau de bord : Appareils et formulaire d'appairage avant les sources ; navigation ; « Pour bien démarrer » ; raccourci de l'appli installée). Captures du site (lecteur TV à trois étages, espace cloud) mises à jour.
- Nouveau code Downloader **5447141** : il ouvre la page `/apk` (choix 64 bits, 32 bits ou universel). README, site et messages de mise à jour de l'appli renvoient vers `/apk` au lieu de l'APK universel de 217 Mo.

## [1.2.93] — 2026-11-12 (Android)

### Corrigé
- Android (TV), guide : l'aperçu vidéo attend 1,5 s sans bouger avant de lire la chaîne survolée ; faire défiler le guide ne « zappe » plus à chaque ligne.
- Android : l'appli ne restait plus bloquée au lancement après l'installation d'une version plus ancienne par-dessus une plus récente (« A migration from 22 to 21 was required ») ; la base locale est reconstruite et le catalogue se resynchronise.
- Android : un rapport de plantage envoyé au démarrage suivant porte la version qui a planté, et non plus la version installée au moment de l'envoi.

## [1.2.92] — 2026-11-12 (Android) · Bureau 1.2.45 · Worker

### Ajouté
- Site : application web installable (PWA) sur téléphone et ordinateur — manifeste, icônes Android et iPhone, raccourcis « Envoyer une source » et « Associer un appareil », page hors ligne. Le service worker ne garde jamais une page du compte en cache.

### Ajouté
- Administration du Worker refondue : onglets *Vue d'ensemble*, *Comptes*, *Sans compte*, *Appareils*, *Journaux*, *Plantages* et *Alertes* (une URL chacun), chiffres clés, répartitions par application, version et pays, tableaux paginés (50 par page) avec tri, recherche et filtres (application, version, pays, période), dates relatives avec date exacte en info-bulle, pays en drapeau + code. Les anciennes adresses `/logs` et `/crashes` restent valables.
- Installations sans compte : l'application utilisée (Android TV, Android mobile, Windows, macOS, Linux) et le modèle de l'appareil sont relevés et visibles dans l'administration, avec version, pays, premier et dernier relevé (migration D1 `0002_anon_app.sql`).
- Bureau (Windows, macOS, Linux) : comptage anonyme d'installation (identifiant aléatoire local, version, système ; au plus une fois par 20 h, appareil non appairé), désactivable dans Réglages › À propos › *Télémétrie anonyme* (activée par défaut ; en, fr, es, ar, pl).
- Android : le relevé anonyme indique l'application (TV ou mobile) et le modèle de l'appareil.
- Bureau : le lecteur du Direct reprend l'OSD à trois étages d'Android TV : programme en cours (description, horaires, « Ensuite »), « Chaînes récentes » (10 au plus) et barre de commandes (avec Favori). Au clavier : Entrée ouvre la liste des chaînes, ← / → chaîne précédente / suivante, ↑ / ↓ OSD complet (flèches pour se déplacer entre étages et boutons), 0-9 saisie d'un numéro de chaîne, Échap referme les étages dans l'ordre puis quitte. Simple bandeau 5 s après un zap, OSD complet 8 s au clavier (3 s à la souris, inchangé). Le lecteur des films et séries ne change pas.
- Android : ordre personnel des chaînes, propre à chaque profil. Dans le Direct, appui long sur une chaîne › « Déplacer » (Haut / Bas pour la déplacer, OK pour valider, Retour pour annuler ; boutons au toucher) dans une catégorie ou dans les favoris, et « Réinitialiser l’ordre » pour revenir à l’ordre naturel. Le zapping (Direct, tiroir du lecteur, accueil) suit l’ordre affiché. Nouvelle table locale `channel_order` (base en version 22) ; l’ordre n’est pas synchronisé avec le cloud.

### Corrigé
- Bureau : limite de connexions simultanées du fournisseur (comptes à 1 connexion). Toute ouverture de flux du lecteur passe par un « emplacement de connexion » unique : l'ancien flux est entièrement libéré (hls.js / mpegts.js détruits, source du `<video>` détachée) avant d'ouvrir le suivant, avec un délai de grâce configurable (0 par défaut). Une erreur de limite (HTTP 403/429/458/509 ou message « max connections » / « too many connections ») stoppe la chaîne de repli de format, retente une seule fois après 1,5 s, puis affiche « Limite de connexions atteinte (x/y) : fermez l'autre lecteur ou appareil, puis réessayez » (compteurs lus via `player_api.php`) avec le bouton Réessayer, dans les 5 langues du bureau. L'ancien message générique reste pour les autres échecs. Android : déjà une seule session partagée (aperçu + plein écran), inchangé.
- Android TV, OSD du Direct : la rangée « Chaînes récentes » n'affiche plus deux fois la même chaîne (ex. « TF1 1 » en double) ni la chaîne en cours sous une autre variante ; dédoublonnage par identifiant et par nom affiché, plus récente d'abord, 10 au plus.

### Modifié
- Site du Worker (Cloudflare) refondu avec un seul système de design : gabarit commun (en-tête, navigation selon le contexte public, espace utilisateur ou administration, menu du compte, pied de page avec GitHub et confidentialité), thèmes sombre et clair à jetons CSS, navigation mobile en bas, tableaux défilant dans leur cadre. Tableau de bord réorganisé en *Vue d'ensemble*, *Sources*, *Appareils*, *Intégrations* (Trakt, OpenSubtitles) et *Compte et sécurité*, avec étapes de démarrage et états vides ; pages de connexion, inscription, appairage, `/envoyer` (en, fr, es, ar, pl, avec étapes) et `/apk` harmonisées ; administration alignée sur le même système (onglets, filtres, pagination, graphiques et export CSV conservés). Aucune route, champ de formulaire ni route `/api/*` modifiés.
- Bande-annonce (Android et bureau) : plus de sous-titres automatiques de YouTube par-dessus la vidéo.

## [Bureau 1.2.44] — 2026-11-12

Windows, macOS, Linux. Détail dans la section [1.2.91] (lignes « Bureau : »).

### Corrigé
- Catégories qui disparaissaient après une mise à jour (reconstruction automatique du catalogue au démarrage).
- Fenêtre bornée à l'écran (petits écrans, mise à l'échelle Windows) et écrans qui défilent.
- Contrôles du lecteur qui réapparaissaient sans mouvement de souris (Windows).
- Catalogue visible pendant la synchro, avec la progression.
- Lecteur : plus de chargement sans fin quand un flux ne démarre pas.
- Guide complémentaire rapproché aussi par nom de chaîne.

### Ajouté
- Guide ouvert directement, chargé progressivement, chaînes triées par numéro (favoris compris).
- Bande-annonce lue dans l'appli (lecteur intégré, nos commandes).

## [1.2.91] - 2026-11-12

### Ajouté
- Alertes de l'administrateur dans la langue de l'application : l'appli envoie sa langue, le Worker renvoie la traduction si elle existe (champ `i18n`), sinon le texte par défaut.
- Page `/apk` du Worker : choix de l'APK Android (64 bits recommandé, 32 bits, universel en dernier recours) pour l'appli Downloader, au lieu du seul APK universel d'environ 220 Mo. Les liens `/download/*` répondent aussi aux requêtes HEAD.

- Langues : polonais (premier jet, relecture bienvenue sur Weblate)
- Lien « Aider à traduire » dans Réglages › Langue (TV avec QR code, mobile, bureau)
- Android : la bande-annonce des films et des séries se lit DANS l'appli, dans une fenêtre plein écran et un lecteur à nous, au lieu d'ouvrir l'appli ou le site YouTube. Le lecteur officiel YouTube (IFrame Player API, hôte youtube-nocookie) joue la vidéo dans une WebView sans ses commandes ; les commandes sont les nôtres : lecture / pause, −10 s / +10 s, barre de progression avec temps, titre, Fermer, masquées après 3 s. Pilotage complet à la télécommande (focus initial sur Lecture / Pause, Gauche / Droite = −10 / +10 s, touches média, Retour revient à la fiche) et au toucher. Erreurs claires dans les 5 langues (vidéo privée ou supprimée, intégration interdite par le propriétaire, WebView absente sur certaines box) avec Fermer ; le lien en QR code n'est proposé que si l'utilisateur le choisit. La clé YouTube se lit dans `watch?v=`, `youtu.be/`, `embed/`, `shorts/` ou en clé brute (fonction commune `YoutubeKey`). La WebView est libérée à la fermeture et mise en pause en arrière-plan.
- Bureau : bouton « Bande-annonce » sur les fiches des films et des séries (quand la source donne un lien, sinon quand TMDB, via le Worker, connaît la bande-annonce du titre). Elle se lit dans l'appli, en plein écran : lecteur YouTube intégré (youtube-nocookie) piloté par nos commandes (lecture / pause, −10 s / +10 s, progression, Fermer), clavier Espace, ← / →, Échap, commandes masquées après 3 s sans mouvement réel de la souris. La CSP d'Electron n'autorise que `frame-src` vers youtube-nocookie.com et youtube.com.

### Modifié
- Android (TV), direct sans OSD : Gauche / Droite passent à la chaîne précédente / suivante, Haut et Bas affichent l'OSD, OK ouvre la liste des chaînes (en différé masqué, Gauche / Droite reculent ou avancent de 30 s).
- Android (TV) : l'OSD complet du direct reste affiché 8 s sans touche (5 s pour le simple bandeau), le temps de lire le programme et de choisir.

### Corrigé
- Android : une chaîne lancée depuis la rangée « Direct » de l'accueil ou depuis la recherche s'ouvre désormais comme un direct (OSD du direct, OK ouvre la liste des chaînes, haut / bas / gauche / droite zappent dans sa catégorie ou ses favoris). Avant, le lecteur gardait le contexte précédent : commandes d'un film, OK mettait en pause.
- Worker : la page `/envoyer` (celle du QR « Depuis le téléphone ») n'existait qu'en français : un utilisateur non francophone croyait lire une autre langue. Elle est maintenant disponible en anglais, français, espagnol, arabe (sens d'écriture droite à gauche) et polonais, messages de validation et d'erreur compris. Langue choisie dans l'ordre : paramètre `l` de l'adresse (`/envoyer?c=CODE&l=en`), cookie du sélecteur, en-tête `Accept-Language` (qualités `q=` respectées), sinon anglais. Un petit sélecteur de langue (qui garde le code et mémorise le choix 1 an, `SameSite=Lax`, `Secure`) est ajouté sous le formulaire. Le fonctionnement de l'envoi (code, chiffrement, types, validation) est inchangé ; les autres pages restent en français.
- Android : le QR et le lien « Depuis le téléphone » ajoutent `&l=<langue de l'appli>` (en, fr, es, ar, pl ; « Système » résolu) : la page d'envoi s'ouvre dans la langue de l'appli.
- Android (TV) : pendant une chaîne, OK ouvre la liste des chaînes (comme avant) ; Bas, Droite ou Menu ouvrent l'OSD complet ; Haut zappe, Gauche revient à la chaîne précédente. Bandeau d'aide mis à jour.

- Android (mode simple) : « Direct » relance la dernière chaîne avec une file de zapping, même si elle n'est pas dans les favoris (sa catégorie, dans l'ordre du Direct). Avant, haut / bas ne changeaient plus de chaîne.

- Android (TV) : dans la liste des chaînes du lecteur, la catégorie qui reçoit le focus charge et affiche ses chaînes tout de suite (anti-rebond d'environ 250 ms), sans appuyer sur OK ; le compteur montre le vrai nombre de chaînes au lieu de 0 pendant le chargement. Droite (ou OK) entre dans la liste, Gauche revient à la catégorie. « Toutes les chaînes » (avec le total, dans l'ordre du Direct) est la première entrée, puis Favoris, puis les catégories.
- Android (TV) : pendant le direct, avec l'OSD fermé et sans pause du direct, Gauche revient à la chaîne précédente (comme la touche « dernière chaîne », code parental respecté) au lieu d'ouvrir l'OSD, comme Droite ; sans chaîne précédente, un message l'indique. En pause du direct, Gauche/Droite gardent les sauts de −30/+30 s.
- Android : certaines chaînes (playlists M3U, ex. TVP1, ESKA) chargeaient sans fin alors que d'autres marchaient : sans première image et sans erreur, le lecteur n'avait ni délai, ni repli, ni message. Un délai de démarrage (15 s, 25 s avec le tampon « Stable ») est maintenant armé à chaque lancement de moteur : sans image ni progrès de chargement, le lecteur passe à VLC, puis affiche « Le flux ne démarre pas » (5 langues) au lieu de charger indéfiniment. Un démarrage lent mais qui progresse n'est pas coupé ; flux protégés, Stalker (VLC exclu) et moteur imposé gardent leurs règles
- Bureau : un flux qui ne démarre jamais (MPEG-TS ou lecture native sans réponse du serveur) laissait le lecteur en chargement sans fin ; après 20 s sans lecture ni progrès, il passe au format suivant puis affiche l'erreur
- Android (TV) : sur un panneau d'erreur de lecture du direct (« ce format ne peut pas être lu »…), les boutons Réessayer, Chaîne suivante et Fermer sont de nouveau sélectionnables à la télécommande (le direct interceptait les touches : Bas zappait).
- Android (TV) : après un zap, Droite affiche les commandes ET y place le focus du premier coup (le focus était demandé avant que la barre n'existe : aucune option n'était sélectionnable jusqu'au masquage).

- Bureau : les contrôles du lecteur réapparaissaient sans arrêt pendant la lecture (Windows émet des `mousemove` sans déplacement). Ils ne s'affichent plus qu'au vrai mouvement de la souris (seuil de 3 px), à une touche ou à un clic, et se masquent après 3 s ; ils restent affichés tant que la barre est survolée ou focalisée ou qu'un panneau est ouvert
- Bureau : les catégories restaient invisibles pendant toute la synchro quand le catalogue local était vide (première synchro, ou reconstruction au démarrage après une perte) : leurs effectifs n'étaient écrits qu'à la toute fin, parfois ~15 minutes plus tard, et la reconstruction ne branchait pas le direct avant la fin. Le direct et ses catégories apparaissent désormais dès la fin de sa phase, les catégories Films et Séries à la fin de la leur, et une source déjà synchronisée garde son ancien catalogue visible jusqu'à une seule bascule finale. Une pastille « Mise à jour du catalogue… x % » avec une barre fine indique l'avancement sur tous les écrans, sans rien masquer
- Android : une playlist M3U sans `url-tvg` (ou un portail Stalker sans guide de cette source) n'affichait « aucune information de programme » même avec un guide complémentaire dans Réglages › Synchronisation (adresse personnalisée comprise) : la synchro du guide était sautée faute de guide propre, donc le guide complémentaire n'était jamais lu. Il est désormais téléchargé et appliqué à toutes les chaînes de ces sources (premier ajout, synchro planifiée, retour sur l'application, playlist locale). Une playlist M3U relit aussi son guide à la synchro quand il est périmé. Le rapprochement par nom ignore les préfixes et suffixes de pays (« PL: », « PL | », « … PL »), la qualité (HD, FHD, UHD, 4K) et la casse, rapproche « TVP 1 » et « TVP1 » et utilise le radical de l'identifiant de la playlist (« TVP1.pl ») ; « TVN » ne correspond pas à « TVN 7 »
- Bureau : le guide complémentaire ne rapprochait les chaînes que par identifiant EPG ; une playlist M3U sans `tvg-id` (ou à identifiant différent de celui du guide) restait sans programme. Repli par nom, avec la même normalisation qu'Android ; les chaînes sans identifiant prennent celui de la chaîne du guide. Lecture du guide toujours en flux, seuls les programmes des chaînes rapprochées sont écrits
- Bureau : le guide TV s'ouvre directement, sans la page « Charger le guide » : la grille s'affiche tout de suite avec les chaînes du groupe, le guide se charge en arrière-plan s'il est absent ou périmé (plus de 6 h), avec un bandeau discret (Mo reçus) et les programmes qui apparaissent au fil des écritures, sans redessiner toute la grille. En cas d'échec, un message et « Réessayer » s'affichent et la grille reste visible
- Bureau : chaînes du guide triées par numéro croissant dans tous les groupes (Tout, catégories, Favoris, qui suivaient l'ordre d'ajout) ; les chaînes sans numéro vont à la fin, par nom
- Bureau : chargement du guide plus robuste sur les gros fichiers lents : premiers lots d'écriture petits puis jusqu'à 4 000 programmes avec contre-pression, progression aussi pour les guides .gz, fenêtre utile de −3 h à +3 jours (le guide d'après-demain était vide), durée totale bornée à 30 min, jusqu'à 2 nouvelles tentatives sur erreur réseau ou serveur (5xx, 408, 429) et repli sur le guide court Xtream si xmltv.php échoue
- Bureau : une synchro dont le serveur ne répond pas (liste des films, des séries ou du direct en erreur, playlist M3U vide ou page d'erreur) « réussissait » avec une partie vide et remplaçait le bon catalogue : toutes les catégories disparaissaient. Elle échoue désormais franchement et l'ancien catalogue reste en place
- Bureau : catégories (Séries) qui disparaissaient après la mise à jour d'un portail Stalker (le préfixe « s: » des catégories du module séries faisait perdre les choix d'activation, puis le filtre de langues les masquait toutes) ; les choix sont retrouvés par nom, et un catalogue local vide pour une source déjà synchronisée est reconstruit automatiquement au démarrage (message « Catalogue reconstruit après la mise à jour »)

- Bureau : fenêtre coupée en bas sur les petits écrans (portable 1366×768 avec zoom Windows 125 % : zone utile d'environ 614 px, fenêtre fixée à 1280×800 avec hauteur minimale de 640). La taille initiale est désormais bornée à la zone de travail de l'écran où s'ouvre la fenêtre (1280×800 au plus, centrée, avec une marge), la hauteur minimale passe à 540 px (largeur minimale 900 px) et ne dépasse jamais la zone de travail, même à 150 % de zoom. Le plein écran reste un choix de l'utilisateur.
- Bureau : les écrans défilent de nouveau quand leur contenu dépasse la hauteur de la fenêtre. La grille de la coquille (et celles de Réglages et des listes en deux colonnes) n'avait pas de hauteur de ligne bornée : le contenu agrandissait la page au lieu de défiler, si bien que le bas des Réglages, du Détail et des autres écrans restait hors de la fenêtre. Les boîtes de dialogue sont limitées à la hauteur de la fenêtre avec défilement interne, et leurs boutons d'action restent toujours visibles en bas.

### Documentation
- Documentation : guide de traduction (TRANSLATING.md) et modèle d'issue pour les traductions

## [Bureau 1.2.43] — 2026-11-11

### Corrigé
- Bureau : portail Stalker, séries des portails Ministra récents servies par le module `type=series` (catégories préfixées `s:`, listes paginées, saisons puis épisodes, épisodes sans saison listés directement). Lien d'épisode de type `series` : `create_link` essaie `vod`, puis `series` si la VOD échoue ou ne donne rien (les deux en échec : la première erreur). Sans catégorie du module, les séries restent tirées de la VOD comme avant.
- Bureau : portail Stalker, gros catalogues entièrement lus. Plafond de 3 000 pages porté à 20 000 (14 titres par page : 50 000 titres = 3 572 pages), jusqu'à 3 tentatives par page (délai dépassé, coupure, 429, 5xx, délai croissant), lecture page par page jusqu'à une page vide sans `total_items`, taille de la page lue si `max_page_items` est absent ou 0.
- Bureau : portail Stalker, jeton expiré en pleine synchro (« Authorization failed. », 401/403, réponse qui n'est pas du JSON du portail) : une seule nouvelle poignée de main, partagée par les requêtes en parallèle, puis nouvel essai sans perte de pages.
- Bureau : portail Stalker, synchro des films et séries tolérante. Une catégorie en échec est journalisée et sautée, son contenu précédent est recopié dans le nouveau catalogue (rien n'est supprimé) ; une liste de catégories illisible ne saute que la partie concernée (le direct reste). Fin de synchro : « Synchronisation terminée · X catégories ignorées » (Réglages › Synchronisation et notification), au lieu d'un échec global.
- Bureau : portail Stalker, journaux de synchro nettoyés (étape, type `vod`/`series`, code HTTP, classe d'erreur ; jamais d'adresse, de MAC ni de nom de catégorie), au plus 20 lignes détaillées par synchro, plus un bilan par partie.

## [1.2.90] — 2026-11-11 (Android) · Bureau 1.2.42 · Worker

### Nouveau
- EPG personnalisé (Android) : Réglages › Synchronisation › Guide complémentaire › « Adresse personnalisée… ». Adresse `http://` ou `https://` finissant par `.xml` ou `.xml.gz` (query string tolérée), saisie à la télécommande ou envoyée depuis le téléphone (page `/envoyer`, nouveau type « Guide XMLTV »).
- L'adresse est vérifiée AVANT l'enregistrement : requête réseau lisant les premiers Ko (gzip détecté par ses octets magiques) qui doivent contenir une balise `<tv` ; messages clairs (adresse invalide, injoignable, code HTTP, pas un guide XMLTV) en français, anglais, espagnol et arabe. Le guide complémentaire accepte désormais `http://` (avant : `https://` seulement).
- Guide par source (Android) : Réglages › Sources › menu de la source › « Guide de cette source », avec le mode « remplacer » (seule cette adresse est lue) ou « compléter » (guide du fournisseur, puis cette adresse pour les chaînes sans programme). Pour une playlist M3U sans `url-tvg` et pour un portail Stalker, qui a maintenant un guide dès qu'une adresse est définie (chaînes rattachées par `epgChannelId`, sinon par nom). Stocké par identifiant de source, sans migration Room.
- Bureau : « Guide complémentaire (adresse) » dans Réglages › Synchronisation, et, dans les options avancées d'une source, le rôle de l'adresse du guide (remplacer ou compléter) avec un bouton « Vérifier l'adresse » ; même vérification avant l'enregistrement.
- Worker : la page `/envoyer` accepte le type « Guide XMLTV » (adresse validée, remise à la TV une seule fois comme une source).

### Corrigé
- Portail Stalker (Android) : séries des portails Ministra récents, servies par le module `type=series` (catégories, listes paginées, saisons puis épisodes ; lien demandé en `vod/create_link`, puis `series/create_link` si le portail refuse). Avant : seule la VOD (`type=vod`) était lue, et les portails qui n'y mettent rien n'avaient aucune série.
- Portail Stalker (Android) : synchro des films et séries tolérante. Une catégorie en échec (erreur 5xx, délai dépassé, réponse vide) est journalisée et sautée, son contenu précédent reste en place, les autres continuent ; une liste de catégories illisible ne saute que la partie concernée (le direct reste). Fin de synchro : « Synchronisation terminée · X catégories ignorées » au lieu d'un échec global.
- Portail Stalker (Android) : gros catalogues entièrement lus. Le plafond de 3 000 pages coupait les catégories de plus de 42 000 titres (14 par page), il passe à 20 000 pages. Chaque page a jusqu'à 3 tentatives (délai, coupure, 429, 5xx) et un portail sans `total_items` est lu page par page jusqu'à une page vide. Le jeton expiré en pleine synchro est renouvelé (nouvelle poignée de main) sans rien perdre.
- Portail Stalker (Android) : journaux de synchro nettoyés (étape, type `vod`/`series`, code HTTP, classe d'erreur ; jamais d'adresse, de MAC ni de nom de catégorie), au plus 20 lignes détaillées par synchro, plus un bilan par partie.

## [1.2.89] — 2026-11-11 (Android) · Bureau 1.2.41 · Worker

### Nouveau
- Lecteur : le code parental est demandé avant de passer à une chaîne verrouillée (ou d'une catégorie verrouillée), par le zapping, la chaîne précédente, la saisie du numéro, la liste des chaînes, la télécommande du téléphone et le glissement tactile ; refus ou annulation = on reste sur la chaîne actuelle, code accepté = valable pour la session de lecture.
- Lecteur (télécommande) : touches média Lecture/Pause, Avance/Retour rapide (±10 s, ±30 s en différé) et Suivant/Précédent (épisode ou chaîne).
- Lecteur : touche Info = fiche du programme en surimpression (en cours + « Ensuite » en Direct ; année, durée, résumé en VOD).
- Direct : « Ensuite HH:MM · Titre » sous le programme en cours (bandeau TV, surcouche tactile paysage et portrait).
- Films et séries (TV) : bouton « Audio » (ouvre directement les pistes) et libellés sous les boutons Sous-titres, Veille et Réglages.
- Guide TV : sélecteur de groupe de chaînes dans l'en-tête (Favoris, Tout et catégories du Direct), mémorisé par profil ; la grille ne charge que les chaînes du groupe.
- APK plus léger par défaut : `/download/android`, le README et le site proposent l'APK arm64 (≈ 67 Mo), l'APK 32 bits (armv7) et l'universel en dernier recours ; la release publie `UltraTV-arm64-v8a.apk`, `UltraTV-armeabi-v7a.apk` et `UltraTV-x86_64.apk` (liens stables) avec leur `.sha256`.

### Corrigé
- Invite du code parental : elle pouvait déverrouiller avant d'avoir lu le code enregistré (valeur initiale « aucun code »).
- Android : lecture des flux protégés Widevine et ClearKey (DASH et HLS) d'une playlist M3U : `#KODIPROP` (`license_type`, `license_key`, `manifest_type`) et `#EXTVLCOPT` (`http-user-agent`, `http-referrer`).
- Android : propriétés de lecture stockées avec la chaîne (colonne `channel.props`, migration Room 20 → 21), jamais journalisées ni envoyées au cloud.
- Android : lecteur Media3 avec configuration DRM (licence Widevine et en-têtes, clés ClearKey locales converties en réponse de licence JSON).
- Android : message clair (français, anglais, espagnol, arabe) quand l'appareil ne prend pas en charge le système ou le niveau de sécurité, ou quand la licence est refusée.
- Android : un flux protégé ne bascule jamais vers VLC (repli automatique, choix manuel et lecteur externe exclus) ; l'erreur est affichée.
- Bureau : un flux protégé n'est pas lu ; message « Flux protégé non pris en charge sur ordinateur ».
- Android : l'assistant de premier lancement propose enfin « Portail Stalker (MAC) » (TV et smartphone, même saisie et même vérification du portail que Réglages › Sources) et « Depuis le téléphone » (TV / box).
- Guide TV (Android) : un guide lent ou qui « cale » (connexion ouverte sans données) ne charge plus indéfiniment : délai maximal sans donnée (30 s), débit minimal, durée totale bornée, et jusqu'à 3 tentatives avec attente croissante (réseau, 5xx, 408, 429 ; jamais sur 401/403/404 ni XML invalide).
- Guide TV (Android) : le guide est écrit par lots commités au fil de l'eau (avant : une seule transaction à la fin, guide vide pendant tout le téléchargement) ; l'ancien guide d'une chaîne n'est remplacé qu'au moment où ses nouveaux programmes arrivent.
- Guide TV (Android) : le gzip est détecté et décompressé en flux aussi pour le guide de la source Xtream et son pré-téléchargement (avant : seul le guide complémentaire).
- Guide TV (Android) : progression visible (octets lus / taille, programmes écrits) dans l'écran de première synchro et dans le guide ; un échec affiche une raison courte au lieu d'un chargement sans fin.
- Guide TV (Android) : nouvel état « Guide indisponible » (TV et tactile, FR/EN/ES/AR) avec la raison et un bouton « Réessayer » qui ne relance que le guide.
- Guide TV (Android) : les chaînes des catégories désactivées ne reçoivent plus de programmes (requête de rattachement filtrée).
- Playlists M3U (Android) : `url-tvg` / `x-tvg-url` de l'en-tête `#EXTM3U` sont pris en compte (plusieurs adresses séparées par des virgules ; un guide en échec n'empêche pas les suivants), y compris pour une playlist locale.
- Journaux (Android) : l'échec du guide n'écrit que le type d'erreur, le code HTTP et le nombre de tentatives (jamais d'adresse ni d'identifiants) ; RemoteLog nettoie en plus via LogSanitizer.
- Direct : les sous-titres codés (CEA-608) des flux MPEG-TS sont déclarés au lecteur ExoPlayer, et une piste CC n'est proposée dans le panneau Sous-titres que si la chaîne en diffuse réellement (plus de « CC1 » vide sur TF1) ; en Direct, le panneau n'affiche plus la recherche en ligne (réservée aux films) mais une indication quand la chaîne n'en diffuse pas.
- Guide TV et Direct : réglage « Logos des chaînes » (Afficher / Masquer, par profil ; numéro et nom à la place du logo, y compris dans l'aperçu) et colonne des noms du guide plus large par défaut et réglable (Étroite / Normale / Large), noms sur deux lignes ; sur TV, tactile et bureau.
- Guide TV : le titre « Guide » n'est plus coupé quand la pastille du groupe est longue (la pastille s'abrège avec une ellipse).
- Source Stalker : les chaînes en direct se lisent comme les films. Le lecteur (ExoPlayer, VLC, aperçu du Direct, aperçu du guide) envoie maintenant le User-Agent MAG, le cookie `mac` et le jeton du portail ; le lien de lecture (à usage unique) est redemandé à chaque ouverture (nouvelle tentative, reconnexion, changement de moteur, aperçu vers plein écran) ; une réponse `create_link` avec `stream=` vide est complétée avec l'identifiant de la chaîne ; un refus du portail (403 / 458) affiche « Le portail refuse la lecture : la MAC est peut-être utilisée sur un autre appareil » (FR/EN/ES/AR) et le code HTTP et le type d'erreur sont journalisés sans MAC ni hôte. Pendant la lecture d'une chaîne Stalker, un signal de présence de boîtier MAG (`watchdog/get_events`, toutes les 2 min) évite que le portail coupe le flux (« Reconnecting… » puis « Network problem ») ; chaque reconnexion journalise code HTTP et durée de lecture ; ExoPlayer est utilisé d'office pour Stalker (LibVLC n'envoie pas le cookie) ; `itv/set_played` est envoyé à l'ouverture d'une chaîne ; le relais de différé, les téléchargements et les enregistrements d'une source Stalker envoient aussi les en-têtes MAG et demandent un lien neuf à chaque ouverture. Si le portail ne donne pas de lien de lecture (réponse vide, sans `cmd`…), le lecteur affiche « Le portail n'a pas fourni le lien de la chaîne » (FR/EN/ES/AR) au lieu de « problème réseau » : une adresse `stalker://` n'est plus jamais passée au moteur.

## [1.2.88] — 2026-11-11 (Android)

### Corrigé
- Lecture : le décodeur FFmpeg LGPL de la 1.2.87 contenait aussi un décodeur vidéo, chargé automatiquement par le lecteur ;
  sans codec vidéo, il pouvait bloquer la lecture (ni image ni son). FFmpeg ne sert plus qu'à l'audio (AC-3, E-AC-3,
  DTS…), la vidéo reste aux décodeurs de l'appareil.

## [1.2.87] — 2026-11-11 (Android) · Bureau 1.2.40 · Worker

### Nouveau
- Android : décodeur audio FFmpeg sous licence LGPL (AC-3, E-AC-3, DTS, TrueHD…) à la place du décodeur GPL-3.0

### Corrigé (confidentialité)
- Android : les statistiques d'alertes ne sont plus envoyées (donc plus d'identifiant d'installation) quand la télémétrie est coupée ; la lecture des alertes continue.
- Android : l'ajout d'un portail Stalker n'envoie plus le nom d'hôte du portail dans l'événement de diagnostic.
- Worker : les journaux et rapports de plantage ne stockent plus l'identifiant du compte (qui peut être une adresse e-mail) mais une empreinte HMAC courte et non réversible ; les pages `/logs` et `/crashes` affichent cette empreinte. Les relevés déjà stockés gardent l'ancien champ jusqu'à leur expiration (7 jours pour les journaux, 30 jours pour les plantages).
- Android : le réglage « Rapports de plantage anonymes » devient **« Télémétrie et rapports de plantage »** (FR/EN/ES/AR), avec un sous-texte qui indique ce qu'il coupe : journaux de diagnostic, rapports de plantage, comptage anonyme et statistiques d'alertes.
- Bureau : nouveau réglage « Vérifier les mises à jour automatiquement » (Réglages › À propos, activé par défaut, mémorisé) qui coupe les vérifications automatiques ; « Rechercher une mise à jour » reste utilisable.
- Android : le message de clé de signature n'indique plus le lien court tinyurl mais l'adresse directe `github.com/vantaflow/ultra-tv/releases/latest/download/UltraTV.apk`.
- README et site : documentation de confidentialité mise à jour en conséquence.

## [1.2.86] — 2026-11-11 (Android)

### Nouveau
- Release : l'APK universel est aussi publié sous le nom **`UltraTV.apk`** (avec son `.sha256`) ; tous les liens publics
  y mènent. `UltraTV-debug.apk` reste publié pour la mise à jour intégrée.
- README et site : nouvelle présentation, section **Confidentialité** (ce que l'appli envoie, quand, où, ce qui est
  conservé, comment couper la télémétrie).

### Technique
- Script du décodeur FFmpeg LGPL : décodeurs Opus et Vorbis ajoutés (le décodeur LGPL n'est pas encore embarqué).

## [1.2.85] — 2026-11-11 (Android)

### Corrigé
- Fiche série : « Aller à l'épisode » et « Télécharger la saison » sont atteignables à la télécommande (Haut depuis le
  premier épisode y mène ; avant, le focus les sautait).
- Fiche série : Haut et Bas vont à l'élément juste au-dessus ou au-dessous, sans sauter vers « Lecture » ni vers
  l'épisode à reprendre.
- Fiche série : aide « Appui long sur un épisode : le télécharger ».

## [1.2.84] — 2026-11-11 (Android) · Worker

### Nouveau
- **Nouvel accueil** : « À la une » en plein écran (image de fond, notes IMDb et Rotten Tomatoes, synopsis, Regarder /
  Plus d'infos), cinq raccourcis avec compteurs (Direct, Films, Séries, Favoris, Guide TV), rangée Direct avec le
  programme en cours, « Top 10 aujourd'hui ».
- **Nouvelle fiche film / série** : image de fond plein écran, ligne d'infos, Reprendre S1É3, distribution cliquable ;
  séries avec saisons à gauche et grandes cartes d'épisodes, « Aller à l'épisode » ; films avec distribution et titres
  similaires.
- **Films et Séries par catégories** : liste des catégories du fournisseur avec leur nombre de titres et grille
  d'affiches ; au choix, **genres automatiques** (Action, Comédie, Science-fiction, Anime…) détectés en arrière-plan ;
  tri, note, période, colonnes.
- **Direct et Guide TV** : programme en cours avec barre de progression et programme suivant sur chaque chaîne,
  panneau « En direct » et cartes « Ensuite » ; guide avec le programme sélectionné et l'aperçu vidéo en haut,
  bouton « Maintenant », ligne de l'heure courante.
- **Lecteur** : badges qualité / codec / audio, temps restant, « Se termine à », épisode précédent / suivant.
- **Page acteur / réalisateur** : photo, naissance, biographie, titres présents dans la playlist.
- **Télécommande et recherche depuis le téléphone** (Réglages › Sources) : QR code vers une page servie par la box sur
  le réseau local ; recherche dans Films, Séries et Direct, lecture, pause, ±10 s / ±30 s, flèches, OK, Retour.
  Désactivée par défaut, protégée par une clé.
- **Mode simple** (Réglages › Affichage ou par profil) : six grandes tuiles (Télé en direct, Reprendre, Films, Séries,
  Favoris, Rechercher) pour les personnes peu à l'aise.
- **Mémoire et stockage** (Réglages) : espace utilisé détaillé, mémoire vive, vider le cache d'images, compacter la base,
  effacer l'historique ou les reprises ; taille du cache, nettoyage automatique, mode économie de mémoire.

### Amélioré
- **Catégories masquées jamais chargées** : une catégorie désactivée (par sa langue ou à la main) n'est plus écrite en
  base ni indexée ; Direct, Films et Séries sont traités chacun avec leurs propres catégories. Synchro plus rapide et
  moins de mémoire.
- **« Parce que vous avez regardé »** : recommandations TMDB du film regardé, gardées si elles sont dans la playlist
  (après Captain Marvel : The Marvels, Avengers, Les Gardiens de la Galaxie…), complétées par un classement local
  (genres, réalisateur, acteurs, époque) ; plus de films hors sujet.
- « À la une » ne montre que des titres avec une image de fond (de la source ou de TMDB), plus d'affiche seule.
- Films et Séries : Gauche depuis la grille revient sur la catégorie choisie (elle sautait sur la voisine).
- Affiches demandées à la taille du cadre et décodées en arrière-plan sur les box faibles.

### Worker
- Proxy TMDB : fiche personne (`person/{id}`) pour la page acteur, recommandations et titres similaires
  (`movie|tv/{id}/recommendations|similar`).

## [1.2.83] — 2026-11-11 (Android) · Bureau 1.2.39 · Worker

### Nouveau
- **« Depuis le téléphone »** (Réglages › Sources › Ajouter une source, et accueil sans source) : la TV affiche un QR
  code et un code ; la playlist (Xtream, M3U ou Stalker) se saisit sur le téléphone ou l'ordinateur, sur la page
  `/envoyer`, **sans compte**, puis la TV l'ajoute et la synchronise. L'envoi est chiffré, gardé 15 min au plus et remis
  une seule fois.
- **Synchro plus rapide** : à la première synchronisation, films et séries sont écrits en masse (index et recherche
  reconstruits une fois à la fin), l'analyse et l'écriture se font en parallèle, films, séries et guide se téléchargent
  pendant l'écriture du direct, et la synchro tourne en priorité basse pour ne pas faire saccader l'écran.
- Accueil : les rangées « Parce que vous avez regardé… », « Films les mieux notés » et « Séries les mieux notées »
  s'affichent juste sous « Reprendre ».
- Mises à jour : l'invite affiche un **résumé des nouveautés** de la version proposée.
- Tableau de bord › Administration : **installations sans compte** (total, actives 7 jours, nouvelles) et sources
  envoyées depuis le web, comptées par un relevé anonyme quotidien (identifiant aléatoire et version ; rien si la
  télémétrie est coupée).
- Lecteur : bouton **« Passer l'intro »** pendant le générique de début d'un film ou d'un épisode, **« Passer le résumé »** pendant le « précédemment dans… », et **« Épisode suivant »** pendant le générique de fin d'un épisode (« Passer le générique » quand une scène suit le générique d'un film). Télécommande : OK, commandes masquées ; tactile : un appui. Rien n'est sauté sans action de l'utilisateur.
- Bureau (Windows, macOS) : même bouton en plein écran, au clic ou avec la touche S (ou Entrée).
- Les passages viennent de TheIntroDB (base communautaire, sans clé) : seuls l'identifiant TMDB, la saison, l'épisode et la durée sont envoyés, jamais d'identifiant ni d'adresse IPTV. Titre inconnu, TMDB non relié ou réseau absent : aucun bouton.
- Fiches film et série : notes **IMDb** et **Rotten Tomatoes** (« IMDb 8.8 · RT 87% ») via OMDb ; sans clé OMDb sur le Worker, la note habituelle reste affichée.
- Accueil : rangées **« Parce que vous avez regardé… »** (films proches du dernier film regardé), **« Films les mieux notés »** et **« Séries les mieux notées »**, calculées en local (sans Trakt), réglables dans Rangées de l'accueil.
- **« À la une » défile** : 6 titres (séries et films les mieux notés), un toutes les 9 s, avec fondu et points ; le bureau alterne la chaîne mise en avant et les séries les mieux notées (pause au survol).
- Recherche **tolérante aux fautes de frappe** (« brekin bad » → Breaking Bad) quand la recherche exacte ne trouve aucun film ni série.
- Films et séries : **tri** (fournisseur, ajouts récents, mieux notés ; chaque tri suit un index de la base, sans retri de tout le catalogue), **note minimale** (6+, 7+, 8+) et **période** (décennies) ; un filtre actif sur « Tous » affiche une grille filtrée.
- **Pages acteurs et réalisateurs** : un nom de la distribution ouvre ses films et séries présents dans la playlist (filmographie TMDB rapprochée par titre et année, plus les fiches qui le citent).
- Réglages › Affichage › **Animations** : Automatique (selon l'appareil ; sur le bureau, selon le système), Désactivées, Réduites, Complètes.
- Bureau : **son AC-3 / E-AC-3 / DTS** — quand un film ou une chaîne joue sans son, l'audio est converti en AAC par ffmpeg (version minimale LGPL d'environ 3 Mo, embarquée sous Windows et Linux ; macOS : ffmpeg installé, sinon un message explique comment l'installer).

### Worker
- `/envoyer`, `POST /api/envoi/start|send|poll` (envoi sans compte, Durable Object, limites de débit) et
  `POST /api/anon/ping` (relevé anonyme).
- `GET /api/ratings` (notes OMDb, appareil appairé, cache 7 jours) : secret facultatif `OMDB_API_KEY`.
- Proxy TMDB : `search/person` et `person/{id}/combined_credits` autorisés (pages acteurs).

### Signature
- Nouvelle clé de signature des releases, avec chaîne de rotation depuis l'ancienne : les appareils existants
  acceptent la mise à jour sans désinstaller.

### Licences
- Le décodeur FFmpeg Android `org.jellyfin.media3:media3-ffmpeg-decoder` est publié sous GPL-3.0 : `android-native/tools/ffmpeg-lgpl/build.sh` (workflow « FFmpeg LGPL ») construit une version LGPL, utilisée automatiquement une fois déposée dans `android-native/app/libs/`. Voir `THIRD_PARTY_NOTICES.md`.

## [1.2.82] — 2026-11-11 (Android)

### Corrigé
- Bouton « Mettre à jour » d'une alerte : la fenêtre de mise à jour se rouvre à chaque appui (elle ne s'ouvrait qu'une
  fois), et une seule fenêtre s'affiche même si À propos en demande une en même temps.
- Alerte urgente avec bouton reçue pendant la lecture : le bandeau s'efface sans la clore, la fenêtre et son bouton
  s'affichent à la fin de la lecture (le bouton n'était proposé qu'au lancement suivant).
- Mise à jour avec profil de démarrage : une installation refusée en cours de route est abandonnée, ses fichiers
  temporaires ne restent plus sur l'appareil.

## [1.2.81] — 2026-11-05 (Android)

### Maintenance
- Dépôt : `gradlew` et les scripts `.sh` gardent des fins de ligne Unix même extraits sous Windows (`.gitattributes`) ; un build lancé sous Linux depuis une archive faite sous Windows échouait (« ./gradlew: No such file or directory »).

## [1.2.80] — 2026-11-05 (Android)

### Performances
- Mise à jour intégrée : le profil de démarrage (.dm) publié avec chaque APK est désormais téléchargé, vérifié (SHA256SUMS.txt) et installé avec l'APK, par une session PackageInstaller. Android compile l'application d'avance dès l'installation : démarrage d'environ 1,1 s à 0,6 s sur box, au lieu de perdre ce gain à chaque mise à jour depuis l'application. Si la box refuse ce mode d'installation, l'installeur classique prend le relais (APK seul) et l'appareil ne retente plus la session.

## [1.2.79] — 2026-11-05 (Android) · Worker

### Nouveau
- Alertes, ciblage par version : une alerte peut ne viser que les versions de l'application antérieures à une version donnée (« Versions antérieures à 1.2.79 »).
- Alertes, bouton d'action : « Mettre à jour » ouvre la mise à jour intégrée de l'application (ou indique qu'elle est déjà à jour).
- Alertes, statistiques : pour chaque alerte, le tableau de bord indique sur combien d'appareils elle a été affichée, fermée et sur combien le bouton a servi (compté une fois par appareil, identifiant d'installation aléatoire stocké haché).
- Alertes, affichage selon le niveau : « Information » sans bouton s'affiche en bandeau discret qui disparaît seul, sans prendre le focus ; « Avertissement », « Urgent » et les alertes avec bouton restent des fenêtres à valider. Pendant la lecture plein écran, une alerte « Urgent » s'affiche en bandeau au lieu d'attendre la fin.
- Réglages › Messages : les alertes déjà reçues sur l'appareil (20 au plus), pour les relire.

### Changements
- Alertes : cible « Ordinateurs » retirée (aucune application ne la lisait).

## [1.2.78] — 2026-10-31 (Android) · Worker

### Nouveau
- Alertes : l'administrateur programme depuis le tableau de bord (Administration › Alertes) un message avec titre, niveau (Information, Avertissement, Urgent), cible (tous, TV, téléphones, ordinateurs), début et fin. Les applications Android le vérifient au lancement puis toutes les 15 minutes et l'affichent par-dessus l'écran, jamais pendant la lecture plein écran. « Information » et « Avertissement » : une fois par appareil ; « Urgent » : à chaque lancement jusqu'à la fin. Arrêt et suppression depuis le même panneau.

## [1.2.77] — 2026-10-30 (Android)

### Corrections
- Fiches film et série : synopsis dans la langue de l'application (TMDB) quand il existe, au lieu du résumé anglais fourni par la source ; celui de la source reste le repli.
- Crash « Key … was already used » (Chromecast HD, journaux en ligne) : les listes paginées (Direct, Guide, Films, Séries) ne plantent plus quand la synchro présente un instant le même élément deux fois ; listes des Favoris dédoublonnées.
- Langue : « Système (auto) » traduit (au lieu de « System (auto) »).

## [1.2.76] — 2026-10-30 (Android)

### Corrections
- Réglages : → depuis une rubrique entre sur la première ligne du volet (et le volet revient en haut), et non sur la ligne située en face de la rubrique (« Numéros de chaînes » depuis « Affichage », titre du volet hors de l'écran).

## [1.2.75] — 2026-10-30 (Android)

### Corrections (passe de bout en bout sur une box Android TV)
- Fiches film : photos de la distribution et du réalisateur (TMDB) au lieu des seules initiales.
- Direct : en revenant du plein écran, le focus est sur la chaîne regardée (il restait sur la première : OK relançait une autre chaîne).
- Fenêtres de choix : le focus part de l'option cochée (« ↓ puis OK » depuis Cloudflare choisissait Google) ; à la fermeture de n'importe quelle fenêtre ouverte depuis un bouton ou une ligne (menu d'une chaîne, Noter…), le focus revient sur ce bouton.
- Guide : ↓ depuis les jours entre dans la grille au programme en cours (et non sur la case la plus à droite) ; au bord droit, → fait défiler le temps au lieu de sauter sur l'onglet « Samedi » ; jour à venir sans programme : message explicite au lieu de « se charge encore ».
- Trakt : le texte de « Marquer vu automatiquement à la fin » décrit l'état réel (il disait « Désactivé » une fois activé).
- Enregistrements et Téléchargements : « 0 Mo sur 5,2 Go » au lieu de « — sur 5,2 Go ».
- Abonnement : polices de l'application.

## [1.2.74] — 2026-10-29 (Android)

### Corrections
- Réglages : en fermant une fenêtre de choix (ex. « Aperçu vidéo dans le Direct »), le focus revient sur la ligne qui l'a ouverte. Avant, le volet défilait et le focus tombait sur une autre ligne (« Épisode suivant automatique »).

## [1.2.73] — 2026-10-29 (Android)

### Corrections
- Réglages : la flèche gauche depuis le volet ramène le focus sur la rubrique ouverte. Avant, elle allait sur la rubrique en face de la ligne focalisée (« À propos » depuis le bas d'« Affichage ») et le volet changeait de rubrique.
- Recherche : les « Récents » ne gardent plus les étapes intermédiaires de la frappe (« spide », « spt »…), seulement la saisie finale.

### Direct
- Aperçu vidéo de la chaîne sélectionnée : avec le son par défaut (Réglages › Lecture › Son de l'aperçu pour le couper ; un choix déjà fait est conservé) et lancé plus tôt, 0,4 s au lieu de 0,7 s. Nouveau réglage « Délai avant l'aperçu » (0,3 à 3 s).

### Documentation
- README : captures TV françaises prises sur une vraie box Android TV (Accueil, Direct, Guide, fiches film et série, Recherche, rangées Ultra TV dans le lanceur Kairo) ; installation adb avec le profil `.dm`.

## [1.2.72] — 2026-10-29 (Android)

### Corrections
- Recherche : jusqu'à ~500 fois plus rapide. Les requêtes plein texte parcouraient toutes les lignes de la source et évaluaient la recherche pour chacune (55 s pour « spider » sur une box 2 Go) ; l'index est maintenant lu une seule fois.
- « Reprendre la lecture » et « À suivre » (Google TV, Kairo…) : un film présent dans plusieurs catégories de la source (4K, Bluray…) n'apparaît plus qu'une fois.
- Journal du lecteur : la durée « première image » n'est plus faussée quand le lecteur passe de l'aperçu au plein écran.

### Fluidité
- Releases : un profil de démarrage précompilé (`.dm`, Android 12+) accompagne chaque APK par processeur. Installé avec l'APK (`adb install-multiple UltraTV-X-abi.apk UltraTV-X-abi.dm`), il est appliqué dès l'installation. Mesuré sur une box 2 Go : démarrage 1,1 s → 0,6 s, images en retard au défilement 84 % → 61 %, pire cas 550 → 150 ms.
- Affiches : plus d'initiales composées pendant le chargement (seulement sans affiche ou en cas d'échec), un texte de moins par carte au défilement.

### Finitions
- Textes français harmonisés au vouvoiement.
- Chaîne d'accueil « Nouveautés » (au lieu de « Ultra TV · Nouveautés ») : Google TV et les lanceurs affichent déjà le nom de l'appli.

## [1.2.71] — 2026-10-29 (Android)

### Corrections
- Séries : titres d'épisodes propres quand la source abrège le nom de la série (« Daily Dose -  - The Darkest Hour… » devient « The Darkest Hour… »). Le titre affiché dans le lecteur et dans « Reprendre la lecture » est aussi nettoyé.
- Google TV, Android TV et lanceurs tiers (Kairo…) : titres propres dans « À suivre » (« Captain Marvel » au lieu de « TOP - Captain Marvel (2019) ») et plus de doublons dans la chaîne « Nouveautés » quand un film figure dans plusieurs catégories.
- Fiche film : un réalisateur listé plusieurs fois par la source n'apparaît plus en une seule bulle « Ridley Scott, R… ».
- Fiche série : le bouton Trakt devient un bouton rond (étoile), il n'est plus tronqué en « Tra… » à côté de « Reprendre ».
- Guide TV : l'horaire n'est plus coupé sous un titre trop long.
- Menu latéral : « Téléchargements » n'est plus coupé.
- Recherche : « Recherche… » s'affiche pendant la recherche (au lieu d'un panneau vide) ; les touches d'un clavier physique ou d'une télécommande à clavier sont prises en compte.

## [1.2.70] — 2026-10-29 (Android) · Bureau 1.2.37

### Corrections
- Lecteur (film, épisode) : la touche Retour quitte enfin le lecteur sur Android 11 et antérieurs (issue #30, Xiaomi MiTV). Commandes masquées, Retour servait à les réafficher et n'était jamais transmis : la touche suivante les masquait, et ainsi de suite, sans pouvoir sortir. Retour referme maintenant ce qui est ouvert, puis quitte le lecteur.
- Tableau de bord : le menu de gauche suit de nouveau la section affichée (un ancien mécanisme resté en place contredisait le nouveau).

### Maintenance
- Mises à jour de dépendances (Android, bureau, Worker).

## [1.2.69] — 2026-10-21 (Android)

### Corrigé
- Sélection qui saute encore (télémétrie 1.2.68 : aucun appui en double, mais des **répétitions automatiques** pour des
  appuis brefs et des touches traitées jusqu'à 0,5 s en retard) : une flèche ne se répète plus qu'après 0,7 s d'appui
  réel, et une répétition restée en attente pendant un ralentissement est ignorée. L'appui long fait toujours défiler.
- Clavier qui masque le champ en cours de saisie sur les box qui n'annoncent pas la hauteur de leur clavier : OK sur un
  champ passe la fenêtre en mode compact, en haut de l'écran, et fait défiler jusqu'au champ.

## [1.2.68] — 2026-10-21 (Android)

### Corrigé
- Fenêtres d'ajout de source trop petites sans clavier (il fallait défiler pour voir les autres champs) : la fenêtre
  ne se réduit plus que lorsque le clavier est réellement affiché.
- Sélection qui saute de deux éléments ou plus pour un seul appui : les appuis envoyés en double par certaines
  télécommandes Bluetooth (deux « bas » sans relâchement entre les deux) sont ignorés ; l'appui long continue de défiler.

### Technique
- Télémétrie « keys » : appuis en double ignorés et retard de traitement des touches (box surchargée).

## [Bureau 1.2.36] — 2026-10-21

### Ajouté
- **DNS personnalisé sur le bureau** (Réglages › Lecture › Réseau) : mêmes choix qu'Android (Système, Google,
  Cloudflare, Quad9, DNS sur HTTPS ou adresses IP au choix). Appliqué au catalogue, au guide, aux images et aux flux ;
  si le serveur ne répond pas en 2 s, le DNS du système prend le relais.

### Technique
- React 19, Vite 8, TypeScript 7 ; mises à jour Dependabot regroupées et fusionnées automatiquement quand les tests passent.

## [1.2.67] — 2026-10-21 (Android)

### Corrigé
- Fenêtres d'ajout de source (Xtream, M3U, Stalker…) écrasées par le clavier à l'écran sur TV (champs et boutons qui se
  chevauchaient) : tant que le clavier est affiché, la fenêtre ne garde que le titre et les champs ; « OK » du clavier
  ou ▼ sur le dernier champ ferment le clavier et mènent au bouton « Ajouter ».

### Technique
- Mise à jour complète des technologies (plus d'un an de retard rattrapé) : Kotlin 2.4, Gradle 9.8, AGP 9.4,
  Compose 2026.09 (UI 1.12) et tv-material 1.1, **Media3 1.11** (lecteur ExoPlayer : flux TS / HLS, décodeurs, HDR,
  reprise réseau), **libVLC 3.7.7**, **Coil 3** (images), OkHttp 5, Room 2.8, Paging 3.5, Hilt 2.60, WorkManager 2.12,
  Navigation 2.10. Comportement inchangé (targetSdk 35 conservé). Mises à jour suivies chaque semaine par Dependabot.

## [1.2.66] — 2026-10-21 (Android)

### Corrigé
- **Sélection qui saute** à la télécommande (Réglages, À propos, autres écrans) et fenêtre **« Portail Stalker » qui se
  refermait** dès son ouverture (clavier qui sortait puis se cachait). Quand l'élément sélectionné disparaissait
  (fenêtre fermée, liste remplacée par un formulaire, clavier), Android rendait la sélection au menu latéral, qui la
  renvoyait au hasard vers la droite — jusqu'à changer de rubrique dans les Réglages. La sélection revient désormais à
  l'élément qui l'avait (ou à celui qui a ouvert la fenêtre), et une fenêtre ouverte garde son champ actif.
- Journal de diagnostic pour l'ajout et la synchronisation d'un portail Stalker (sans adresse MAC ni identifiants).

## [1.2.65] — 2026-10-21 (Android) · [Bureau 1.2.35]

### Ajouté
- **Portails Stalker / Ministra (adresse MAC)** : ajout depuis l'appli (Réglages › Sources), le bureau (application
  Electron) ou le tableau de bord ; direct, films, séries, guide court et date d'expiration (écran Abonnement). Lien de
  lecture demandé au portail au moment de la lecture. Replay non disponible pour ces portails.
- **Téléchargements** (Android) : films, épisodes, saison entière ; file d'attente (2 à la fois) avec pause, reprise,
  annulation et nouvel essai ; reprise après coupure ; écran « Téléchargements » utilisable hors ligne ; Wi-Fi
  uniquement et emplacement dans les réglages. Un film téléchargé se lit depuis le fichier local.
- **Aperçu vidéo dans le Direct** (Android TV) : la chaîne sélectionnée joue dans le panneau d'aperçu (muet par
  défaut) ; OK la passe en plein écran **sans recharger le flux**, Retour revient à la liste avec l'aperçu en cours.
  Réglable dans Réglages › Lecture.
- **Trakt complet** (Android et bureau) : ajouter / retirer de la watchlist, marquer vu / non vu (film, épisode,
  saison), noter de 1 à 10, rangées des listes personnelles, rangée « À suivre », positions de reprise importées.
- **DNS personnalisé** (Android) : Google, Cloudflare, Quad9, DNS-over-HTTPS ou serveur au choix, avec test ;
  appliqué au catalogue, au guide, aux images et aux flux ExoPlayer (pas à VLC). Repli automatique sur le DNS du
  système si le serveur ne répond pas.
- **Personnalisation** (Réglages › Affichage) : couleur d'accent (6 choix), taille du texte, rangées de l'accueil
  (afficher / masquer / ordre), écran d'ouverture (Accueil, Direct, Films, Séries, Guide, dernière chaîne).

### Amélioré (lisibilité)
- Barre du lecteur plus contrastée, libellés blancs plus grands, bouton actif (Veille, Replay) mis en évidence.
- Badges des chaînes (langue, qualité) lisibles (contraste AA), qualité légèrement colorée.
- En-tête du Direct simplifié : « Catégorie · N chaînes ».
- Listes de choix : l'option appliquée porte une coche ✓, distincte de la sélection à la télécommande.

## [1.2.64] — 2026-10-20 (Android TV)

### Corrigé
- Lecteur, direct : après un zap, la barre de commandes (Chaînes, Pistes, Sous-titres, Enregistrer, Veille, Lecteur)
  s'affichait alors que la télécommande zappait ou ouvrait la liste — boutons sans effet en apparence. Le bandeau ne
  montre plus que la chaîne et le programme, avec l'indication « ◀ ▶ Commandes · OK Chaînes · ▲ ▼ Zapper » ;
  Gauche / Droite affichent les commandes, cette fois actives.
- Panneau Affichage : la minuterie n'y figure plus (elle a son bouton « Veille » dans la barre du lecteur).

## [1.2.63] — 2026-10-20 (Android)

### Corrigé
- Direct : l'en-tête de section collé en haut de la liste masquait la première chaîne (agrandie quand elle est
  sélectionnée). Il a maintenant sa propre place au-dessus de la liste ; un libellé de section vide n'est plus affiché.

## [1.2.62] — 2026-10-20 (Android)

### Amélioré (fluidité, mesurée en production : Direct 20 % d'images saccadées, Accueil 15 %, démarrage ~3,2 s)
- **Direct** : la liste ne trie plus les ~55 000 chaînes à chaque page. Rang de catégorie précalculé et indexé,
  pagination par clé (une recherche dans l'index par page), liste rafraîchie une seule fois à la fin d'une
  synchronisation, zapping sans chargement de toute la liste. Ordre identique à avant ; calcul des rangs en
  arrière-plan après la mise à jour (aucun blocage au premier lancement).
- **Direct** : libellé de catégorie, badges de variante et chaînes visibles calculés une fois par page au lieu de
  boucles à chaque image de défilement.
- **Accueil** : seules les rangées visibles sont construites ; textes préparés hors du fil principal ; images
  décodées à la taille des cartes ; chaque rangée retient sa dernière carte. En revenant à l'accueil, la sélection
  revient sur la carte quittée (et non plus sur « Regarder »).
- **Démarrage** : 250 ms d'attente supprimées, déchiffrement des sources, détection des décodeurs, réseau et services
  préparés hors du fil principal.
- **Lecteur** : zapping sans blocage lors de la libération d'ExoPlayer (jusqu'à ~2,5 s auparavant).

### Corrigé
- Google TV sur NVIDIA Shield : « Unknown URL content://android.media.tv » à chaque lancement — fournisseur TV et
  invite « ajouter à l'accueil » déclarés pour Android 11+ ; si le fournisseur est absent, un seul message par jour.

### Diagnostic
- Relevé de fluidité : nouveau compteur `slow` (images au-delà de 1,5 × la durée d'image).

## [1.2.61] — 2026-10-12 (Android)

### Corrections
- Son sans image (smartphone Samsung Galaxy A30s, NVIDIA Shield…) :
  - rendu vidéo de compatibilité (TextureView) activé d'office sur smartphone et tablette, en plus de NVIDIA ;
  - l'image est réellement vérifiée après le démarrage : si elle reste entièrement noire, le lecteur passe tout seul au décodage suivant (logiciel, puis VLC), comme pour une absence d'image ;
  - le conteneur vidéo, masqué en quittant le lecteur, est toujours réaffiché au lancement suivant.

## [1.2.60] — 2026-10-12 (Android)

### Corrections
- Smartphone, premier lancement : après l'appairage « Depuis le cloud », l'assistant passe aux langues puis à la préparation du catalogue au lieu de revenir au choix de la source (la synchro partait en arrière-plan, écran resté sur Xtream / M3U / Cloud).

## [1.2.59] — 2026-10-12 (Android TV)

### Corrections
- NVIDIA Shield : son sans image avec les lecteurs intégrés (ExoPlayer et VLC) — la vidéo est désormais rendue dans une TextureView sur les appareils NVIDIA (issue #7). Nouveau réglage « Rendu vidéo de compatibilité » (Réglages › Lecture) pour l'activer sur d'autres box ou le désactiver.

## [1.2.58] — 2026-10-09 (Android TV)

### Corrigé
- Mise à jour : « La mise à jour n'a pas pu être installée » / « package non valide ». La mise à jour automatique
  (30 s après le lancement) et le bouton « Mettre à jour » téléchargeaient en même temps dans le même fichier ; le
  second vidait le dossier pendant que le premier écrivait (APK tronqué, empreinte différente). Un seul téléchargement
  à la fois désormais, écrit dans un fichier temporaire, contrôlé en longueur, recommencé une fois s'il est corrompu ;
  un APK déjà vérifié est réutilisé.

## [1.2.57] — 2026-10-09 (Android TV) · [Bureau 1.2.34]

### Corrigé
- **Pistes audio** : un film à plusieurs langues démarrait toujours en anglais. La langue choisie est désormais, dans
  l'ordre : la dernière choisie pour ce titre, le réglage Langues, sinon la langue de l'interface (fr / fra / fre
  reconnus, ainsi que les pistes nommées « French », « VFF », « TRUEFRENCH »…). ExoPlayer et VLC (choix relancé quand
  les pistes apparaissent). Un choix manuel n'est jamais écrasé.
- **Listes de pistes** : relues en continu tant que le panneau est ouvert (elles restaient vides si le panneau était
  ouvert avant l'arrivée des pistes), libellés lisibles (« Français (AC3 5.1) », « Anglais »). Choisir une piste
  audio ne réactive plus les sous-titres.
- Bureau : même choix automatique de la langue audio (flux HLS) et libellés lisibles.

### Amélioré (fluidité, Android)
- Pendant une synchronisation, l'accueil, le direct et les grilles ne relancent plus leurs requêtes sur tout le
  catalogue à chaque lot inséré : une lecture pendant la synchro, puis une à la fin. Idem pour la chaîne Google TV
  Nouveautés.
- Plus de fondu à l'apparition des vignettes sur TV ; profil de démarrage enrichi.
- Relevé de fluidité par écran (images saccadées, pire blocage, temps de démarrage) dans le journal de diagnostic.

## [1.2.56] — 2026-10-09 (Android TV)

### Corrigé
- Google TV : les chaînes « Favoris » et « Nouveautés » n'étaient jamais créées (relevé par le journal de diagnostic
  de la 1.2.55). La vérification « la chaîne existe-t-elle ? » interrogeait le système avec l'identifiant -1 (erreur
  « Unknown URI » sur Xiaomi) ou lisait une fiche de chaîne incomplète (plantage sur Google TV). Vérification
  remplacée par une requête directe protégée ; un refus de création n'est plus enregistré comme une chaîne.

## [1.2.55] — 2026-10-08 (Android TV)

### Corrigé
- Lenteurs sur les box modestes : pendant une synchronisation, les rangées Trakt reparcouraient tout le catalogue
  toutes les 3 s, sur tous les cœurs. Elles ne sont plus recalculées qu'à la fin d'une synchronisation, sur un seul
  fil de basse priorité.
- Google TV : la chaîne « Ultra TV · Nouveautés » restait invisible — publiée comme chaîne ordinaire alors que seule la
  première chaîne d'une application (« par défaut ») s'affiche d'office. La première chaîne publiée est désormais la
  chaîne par défaut ; sinon l'application propose une fois de l'ajouter à l'écran d'accueil. Une chaîne supprimée
  par le système est recréée (Nouveautés et Favoris).
- Google TV : journal de diagnostic (création des chaînes, programmes publiés, « Continuer à regarder », erreurs).

## [1.2.54] — 2026-10-08 (Android TV)

### Ajouté
- Google TV / Android TV : chaîne d'accueil **« Ultra TV · Nouveautés »** — derniers films et séries ajoutés par la
  source active (même ordre que l'accueil de l'application, affiche obligatoire), mise à jour après chaque
  synchronisation ; un programme ouvre la fiche du film ou de la série. À ajouter depuis « Personnaliser les chaînes »
  de l'écran d'accueil.

## [1.2.53] — 2026-10-08 (Android TV) · [Bureau 1.2.33]

### Ajouté
- Trakt : rangées **« Tendances (Trakt) »** et **« Populaires (Trakt) »** à l'accueil, avec la même règle que la
  watchlist et les recommandations : uniquement les titres disponibles dans la playlist active.

### Amélioré
- Trakt s'affiche bien plus vite : dernière bibliothèque et dernières rangées gardées sur l'appareil (affichées dès le
  lancement, puis mises à jour), recherche dans le catalogue lancée au démarrage et écrémée (seuls les titres qui
  peuvent correspondre sont analysés). Côté site, la bibliothèque est servie tout de suite et rafraîchie en
  arrière-plan.

### Corrigé
- Android : « Derniers films / séries ajoutés » triés par numéro du fournisseur au lieu de la date d'ajout (le Mac
  triait par date). Un appui sur Synchroniser remet l'ordre.
- Google TV : « Continuer à regarder » ne recevait souvent rien (publication retardée de 45 s après la dernière
  écriture) ; première publication immédiate. La dernière position d'un film pouvait aussi être perdue en quittant
  le lecteur.
- Android : blocage possible en quittant un film (écran « chargement », appli impossible à relancer sans arrêt
  forcé) — libération de VLC hors du fil principal, état d'appairage lu hors du fil principal pendant la lecture.
- Bureau : film sans son (MKV en AC3 / E-AC3 / DTS, que le lecteur ne décode pas) — détection après ~3 s et
  bascule automatique vers un autre format du fournisseur (HLS), sinon bandeau explicatif.

## [1.2.52] — 2026-10-08 (Android TV)

### Corrigé
- Menu : choisir **Accueil** depuis une fiche ou une autre page ne faisait rien (il fallait appuyer sur Retour). La
  navigation vers l'accueil restaurait la pile qu'elle venait de sauvegarder ; elle revient désormais réellement à
  l'accueil, et chaque onglet garde sa propre pile. TV et mobile.

## [1.2.51] — 2026-10-08 (Android TV) · [Bureau 1.2.32]

### Ajouté
- **Trakt dans les applications** (compte relié depuis l'espace client) :
  - Accueil : rangées « Ma watchlist Trakt » et « Recommandé pour toi (Trakt) ». Seuls les films et séries
    **disponibles dans la playlist chargée** y figurent ; un titre absent n'est jamais affiché, une rangée vide est
    masquée.
  - Marque « Vu » sur les films vus (fiche et affiches) et sur les épisodes vus d'une série.
  - Rapprochement par titre et année (±1 an), titres anglais Trakt complétés des titres localisés et originaux TMDB
    par le site ; règle identique sur le site, Android et le bureau (vecteurs de test partagés).

## [1.2.50] — 2026-10-07 (Android TV) · [Bureau 1.2.31]

### Ajouté
- **Trakt** : films et épisodes regardés sont envoyés à Trakt (en cours, pause, puis vu à la fin). La connexion se
  fait une fois depuis le tableau de bord du compte (Compte › Trakt › *Connecter Trakt*) ; rien à régler sur la TV ni
  sur l'ordinateur. Les appareils signalent seulement ce qu'ils lisent au site, qui relaie à Trakt : aucun jeton
  Trakt sur les appareils. Le direct et le replay ne sont jamais envoyés.
- Tableau de bord du compte :
  - **Abonnement de chaque fournisseur** (statut, expiration, jours restants, connexions), y compris les listes M3U
    de type Xtream ; cause précise quand il est illisible ; relais hors Cloudflare pour les fournisseurs qui
    bloquent Cloudflare.
  - **Compte OpenSubtitles personnel** (facultatif) : les sous-titres téléchargés par les appareils sont décomptés
    sur le quota du client plutôt que sur le quota commun.
  - Recherche et pagination des fournisseurs et appareils ; jusqu'à 100 fournisseurs et 50 appareils par compte.

## [1.2.49] — 2026-10-06 (Android TV) · [Bureau 1.2.30]

### Ajouté
- Tableau de bord du compte (ultratv-config) : distinction utilisateurs standard / Pro.
  - Chaque appareil affiche son édition (STANDARD / PRO) ; un compte avec au moins un appareil Pro est marqué
    « Ultra TV Pro ».
  - Licence Pro : statut, échéance, appareils, revendeur et contacts WhatsApp / Telegram. Le statut est signé par le
    panneau revendeur et sa signature est vérifiée par le site.
  - Sources posées par le revendeur : marquées comme telles, sans lien IPTV ni suppression (leurs identifiants
    appartiennent au revendeur).
- Applications Android et bureau : elles déclarent leur édition au site (en-tête X-Ultra-Edition) ; points d'entrée
  postLicense et `managed: "reseller"` prêts pour l'édition Pro.

## [1.2.48] — 2026-10-06 (Android TV)

### Corrigé
- Lecteur VLC : la lecture saccadait.
  - L'affichage direct du décodeur matériel était désactivé en mode Auto : chaque image était recopiée par le
    processeur. Il n'est désormais désactivé qu'en mode Logiciel.
  - VLC peut de nouveau sauter une image en retard au lieu d'accumuler le retard.
  - Le tampon réseau du direct passe à 2 s (1 s depuis la 1.2.37 : trop peu de marge).

## [1.2.47] — 2026-10-06 (Android TV)

### Corrigé
- Lecteur : en appuyant sur Retour, l'image restait affichée un moment avant le menu. La vidéo (couche à part) est
  maintenant mise en pause et masquée immédiatement, puis le lecteur se ferme. Même chose pour la fermeture par la
  minuterie de sommeil et par l'écran d'erreur.
- Abonnement : il se recharge tout seul quand on change de source par défaut (ou ses identifiants), sans avoir à
  appuyer sur « Actualiser ».

## [1.2.46] — 2026-10-06 (Android TV)

### Corrigé
- Paramètres › Sources : « Définir par défaut » ou « Synchroniser » ouvraient le menu latéral. À la fermeture de la
  fenêtre de choix, le focus perdu partait vers le menu, qui croyait à une navigation (une touche venait d'être
  pressée). Le menu ne s'ouvre plus que sur une touche de déplacement (flèches, Menu) ; sinon, le focus revient à la
  ligne de la page.

## [1.2.45] — 2026-10-06 (Android TV)

### Corrigé
- Menu : la pastille de synchro sous « Paramètres » affichait « Synchronisation · 25 % » coupé. Le pourcentage étant
  déjà dans la pastille, le libellé n'affiche plus que « Synchronisation » (points de suspension si nécessaire).

## [Bureau 1.2.29] — 2026-10-06

### Corrigé
- Guide : un identifiant de guide numérique (certains panels) faisait échouer tout le guide.
- Guide : une coupure pendant son téléchargement ne vide plus le guide existant (remplacé seulement après réception).
- Première synchro qui échoue après le direct : la source n'est plus laissée sur un catalogue vide.
- Synchro interrompue (fermeture, plantage) : les catalogues orphelins (jusqu'à 180 000 films) sont supprimés.
- Lecteur : hls.js ne boucle plus indéfiniment sur un flux au codec cassé ; une reprise de position ne s'applique plus
  à la vidéo suivante.
- Reconnexion du direct : un rechargement resté muet ne bloque plus sur « Reconnexion… » ; un flux rétabli seul n'est
  plus rechargé.
- Mise à jour Mac : erreur d'écriture gérée, pas de double téléchargement, fichiers temporaires supprimés en cas
  d'échec.
- Proxy : les API lentes (player_api, xmltv, get.php) ont 150 s pour répondre ; une VOD en pause n'est plus coupée.
- Suppression d'une source : sa playlist M3U et ses fiches en cache sont supprimées aussi.

### Amélioré
- Comptes à connexion unique : au zap, l'ancien flux est fermé côté serveur avant l'ouverture du nouveau ; les zaps
  rapprochés sont regroupés.
- Liste des chaînes du lecteur : virtualisée (elle rendait jusqu'à 5 000 boutons d'un coup).
- Recherche : par index de mots au lieu de parcourir tout le catalogue à chaque frappe. La recherche porte désormais
  sur le début des mots.
- Lecteur : il n'est plus redessiné en permanence ; l'aperçu n'est plus remesuré toutes les 400 ms.
- Films / Séries, vue « Tout » : seules les rangées proches de l'écran sont montées ; tri par note servi par un index.
- Zapping par index ; délais d'inactivité sur les téléchargements ; divers allègements.

## [1.2.44] — 2026-10-06 (Android TV)

### Corrigé (relecture des versions 1.2.28 à 1.2.43)
- Replay « Depuis le début » et différé : à leur fin, l'application se « reconnectait » huit fois puis affichait une
  erreur. La reconnexion automatique ne s'applique plus qu'au vrai direct.
- Reconnexion :
  - une reconnexion en attente est annulée par un changement de moteur ou de tampon ;
  - « Réessayer » repart de zéro ;
  - une nouvelle tentative après erreur est annulée par un zap (plus de double connexion) ;
  - une erreur VLC survenue après un rechargement compte comme une coupure ;
  - aucun rechargement quand l'application est en arrière-plan (pas de son qui repart).
- Zap avec moteur réutilisé :
  - un sous-titre ou une piste audio choisis à la main ne suivent plus sur la chaîne suivante ;
  - le moteur est recréé si les réglages de sous-titres ont changé.
- Guide au retour sur l'appli : jamais pendant une synchro, sous le même verrou, et retéléchargé au plus une fois par
  heure quand le fournisseur publie un guide court.
- Images : elles ne faussent plus la mesure de débit du lecteur et ne passent plus derrière les téléchargements de la
  synchro.
- « Reprendre au lancement » n'attend plus les 3 s du démarrage différé.
- Planification de la synchro : décidée une seule fois par mode, mémorisée hors des sauvegardes Android.
- Liste des chaînes du lecteur : les programmes sont rafraîchis chaque minute ; plus de 900 favoris sont gérés.

## [1.2.43] — 2026-10-06 (Android TV)

### Corrigé
- Enregistrements : appuyer sur un enregistrement en cours l'arrête, et sur un enregistrement programmé l'annule. Avant,
  la ligne était supprimée pendant que l'enregistrement continuait.
- Playlists M3U : les chaînes partageant un même tvg-id (variantes HD / SD, plusieurs groupes) ne s'écrasent plus.
- Fiche série : plus de clignotement ni de perte du focus à l'ouverture. Les épisodes sont remplacés en une transaction,
  et seulement s'ils ont changé ; la fiche est retéléchargée au plus toutes les 30 min.
- Direct : la liste ne se recharge plus en boucle pendant une synchro (filtre de dédoublonnage inopérant sur un tableau).
- Contrôle parental : « Hero », « Heroes », « Zero »… ne sont plus pris pour des catégories adultes.

### Amélioré
- Recherche :
  - chaînes, films et séries s'affichent tout de suite, les programmes du guide (plus lents) ensuite et à partir de
    3 caractères ;
  - les suggestions Google TV ne bloquent plus le lanceur (0,8 s au plus, sans le guide).
- Accueil :
  - rangées relues au plus une fois par seconde pendant la synchro ;
  - chaînes de repli observées seulement sans favori ;
  - seul le pourcentage de synchro est suivi.
- Affiches TMDB : une erreur réseau n'est pas réessayée pendant 2 min pour un même titre.
- Divers : fuseau horaire et requêtes d'images mis en cache ; expressions régulières des titres créées une seule fois.

## [1.2.42] — 2026-10-06 (Android TV)

### Amélioré
- Mémoire :
  - le cache des affiches TMDB est borné (1 500 titres) et vidé sous pression mémoire, alors qu'il grossissait à
    chaque titre vu ;
  - les images utilisent le client réseau partagé, avec au plus 2 décodages simultanés sur l'entrée de gamme.
- Veille et batterie :
  - la surveillance des blocages se réveille toutes les 5 s (et plus du tout sans télémétrie) au lieu de toutes les
    2 s en permanence ;
  - les changements des autres appareils ne sont récupérés toutes les 10 min que lorsque l'appli est affichée ;
  - Google TV « Continuer à regarder » est mis à jour à l'arrêt de la lecture, et non toutes les 30 s pendant.
- Démarrage :
  - les tâches périodiques ne sont plus réécrites à chaque lancement (configuration mémorisée), ce qui ne décale plus
    l'heure de la synchro quotidienne ;
  - le rapport d'un éventuel plantage précédent est envoyé 20 s après le démarrage.

## [1.2.41] — 2026-10-06 (Android TV)

### Amélioré
- Compteurs (catégories, langues, totaux) : au plus une mise à jour par seconde pendant une synchro, au lieu d'une à
  chaque écriture en base. CategoryManager ne lance plus sa requête deux fois.
- Films / Séries : rangées de la vue « Tous » mises en cache ; une rangée qui revient à l'écran s'affiche tout de suite,
  sans squelette ni clignotement.
- Direct : un déplacement du D-pad ne recompose plus tout l'écran (seul l'aperçu suit, après 300 ms).
- Guide : le panneau du programme focalisé est isolé, les cases de chaque ligne sont calculées une fois, et les lignes
  visibles sont suivies sans copier toute la liste.
- Lecteur :
  - le programme en cours est relu à la fin du programme et non toutes les 20 s ;
  - le guide court du fournisseur est demandé 2 s après le zap, pas pendant l'ouverture du flux ;
  - la fréquence d'écran ne bascule plus quand celle de l'écran convient déjà (ex. 50 Hz pour du 25 i/s), ce qui
    évite 1 à 3 s d'écran noir au zap ;
  - l'enregistrement de progression en double est retiré.
- Menu et bannière de synchro : la progression ne recompose plus tout le menu.

## [1.2.40] — 2026-10-06 (Android TV)

### Amélioré
- Synchro du catalogue incrémentale (films, séries) :
  - les nouveaux éléments sont insérés, et seules les lignes réellement modifiées sont réécrites ;
  - les disparus sont supprimés en fin de passe ;
  - avant, les 180 000 films étaient supprimés puis réinsérés à chaque synchro, avec leurs index et leur index de
    recherche ;
  - les identifiants sont conservés, et les informations enrichies (fond, genre, distribution, durée) ne sont plus
    effacées ;
  - compatible avec le SQLite d'Android 9.
- Base de données (version 17) :
  - « Derniers ajouts » et les rangées de l'accueil sont servis par un index (colonne addedKey) au lieu d'un calcul sur
    toute la table ;
  - index sur la note (élément à la une) et sur la langue (compteurs) ;
  - index des chaînes alignés sur leur tri réel ;
  - un index d'épisodes redondant et trois anciennes recherches inutilisées sont retirés.
- Guide : la liste des chaînes ayant des programmes ne parcourt plus tout le guide.
- Synchro : identifiants de la source encodés une fois par passe (au lieu de deux fois par élément) ; langue calculée
  une seule fois par élément.

## [Bureau 1.2.28] — 2026-10-06

### Corrigé
- Direct : reconnexion automatique quand le serveur ferme la session (serveurs Xtream faibles), que le réseau coupe ou
  que le flux reste figé plus de 12 s (délais croissants, 8 tentatives, message « Reconnexion… »). Avant, l'image
  s'arrêtait avec un bouton « Réessayer » à cliquer soi-même.

## [1.2.39] — 2026-10-06 (Android TV)

### Amélioré
- Synchro du catalogue : les grosses listes (direct, films, séries) sont téléchargées dans un fichier temporaire avant
  l'écriture en base ; la transaction ne reste plus ouverte pendant tout le téléchargement (reprise, favoris et
  historique ne sont plus bloqués des minutes sur une box lente).
- Démarrage :
  - l'intégration Google TV, la migration des secrets et l'import des anciennes catégories ne sont plus construits avant
    le premier écran ;
  - la synchro cloud et du catalogue attend 3 s quand l'appli est déjà remplie ;
  - la version est lue sans appel système.
- Images : le mode mémoire réduite (RGB_565) s'applique enfin sur les box modestes ; il était neutralisé par les bitmaps
  matériels.
- Direct : l'aperçu et l'en-tête de section collant ne recopient plus toute la liste à chaque mise à jour (défilement
  fluide sur les longues listes) ; expressions régulières créées une fois, titre de « Reprendre » nettoyé une fois.

## [1.2.38] — 2026-10-06 (Android TV)

### Amélioré
- Base de données (version 16) :
  - les pages Films / Séries ne retrient plus toute la catégorie à chaque page chargée, grâce à des index alignés sur
    leur ordre ;
  - le mode WAL est imposé : la synchro ne bloque plus les lectures sur les box « peu de RAM ».
- Guide des programmes, beaucoup moins gourmand en stockage :
  - les programmes terminés depuis plus de 3 h sont supprimés après chaque synchro et au retour sur l'application ;
  - les doublons sont interdits (un programme par chaîne et par heure de début) et ceux existants sont supprimés à la
    mise à jour ;
  - les descriptions du guide court sont limitées comme celles du guide complet ;
  - la vérification « le guide couvre-t-il les heures à venir ? » ne parcourt plus toute la table.

## [1.2.37] — 2026-10-06 (Android TV)

### Corrigé
- Lecteur VLC : l'application plantait dès qu'on passait sur VLC dans les versions publiées. R8 renommait les classes
  que la couche native de libVLC retrouve par leur nom (règles de conservation ajoutées, test de garde).
- Direct : reconnexion automatique quand le serveur ferme la session, que le réseau coupe ou que le flux reste figé
  plus de 12 s (délais croissants, 8 tentatives) ; avant, le flux s'arrêtait net.
- Favoris : l'écran ne charge plus tout le catalogue (180 000 films) pour n'afficher que les favoris.

### Amélioré
- VLC : démarrage d'une chaîne avec le tampon de démarrage (1 à 1,5 s) au lieu du tampon minimum (5 s), et moteur
  réutilisé au zap comme Media3.
- Lecteur : plus de flou plein écran à chaque zap sur les box modestes ; l'écran n'est plus redessiné deux fois par
  seconde en direct ; la liste des chaînes se prépare après la première image ; délais réseau du direct raccourcis.

## [1.2.36] — 2026-10-06 (Android TV)

### Amélioré
- Zapping plus rapide : le lecteur (Media3) enchaîne la chaîne suivante sur le moteur en place au lieu d'être détruit
  et recréé à chaque appui (lecteur, vue vidéo, décodeurs) ; l'ancien flux est libéré avant d'ouvrir le suivant
  (connexion unique). Recréé seulement si le moteur, le décodage ou le tampon changent, ou après une erreur.
- La liste des chaînes du lecteur n'est plus recalculée (chaînes + guide) à chaque zap.

## [1.2.35] — 2026-10-06 (Android TV)

### Corrigé
- Direct › Tout : la liste n'est plus remplie d'en-têtes de sections vides (les séparateurs de la source, sans numéro,
  remontaient tous en tête) ; « Tout » n'affiche que les chaînes.

### Modifié
- Direct › Tout : chaînes rangées dans l'ordre des catégories (celui choisi dans Paramètres › Catégories), puis dans
  l'ordre de la playlist ; Haut/Bas suivent exactement cet ordre en lecture.

## [1.2.34] — 2026-10-06 (Android TV)

### Corrigé
- Paramètres : y revenir par le menu ouvre toujours l'accueil des paramètres, plus la sous-page quittée (ex. gestion
  des catégories).

## [1.2.33] — 2026-10-06 (Android TV)

### Modifié
- Lecteur (direct) : Retour ferme le panneau ouvert puis revient au menu ; il ne ramène plus à la chaîne précédente
  (touche « chaîne précédente » de la télécommande pour cela). Le bandeau d'information affiché après un zap ne retient
  plus Retour.

## [1.2.32] — 2026-10-06 (Android TV)

### Corrigé
- Lecteur : la liste des chaînes (OK pendant une chaîne en direct) s'ouvre tout de suite ; elle est tenue à jour
  pendant la lecture au lieu d'être recalculée (file, guide, compteurs de catégories) à chaque ouverture.

## [1.2.31] — 2026-10-06 (Android TV)

### Corrigé
- Réglages › Catégories : en déplaçant une catégorie au-delà du haut (ou du bas) de l'écran, la liste défile avec
  elle ; la sélection et la position ne disparaissent plus.

## [1.2.30] — 2026-10-06 (Android TV)

### Corrigé
- Direct : le programme en cours s'affiche dès l'ouverture de la page et au changement de catégorie (il n'arrivait
  qu'au premier défilement ou après une minute).
- Guide rechargé en arrière-plan au retour sur l'application (sortie de veille comprise) s'il a plus de 12 h ou ne
  couvre plus les 6 prochaines heures : sur une box, l'appli reste en mémoire des jours sans redémarrer.
- Chaînes en double (même nom, même qualité) : les flux de secours sont numérotés « #2 », « #3 »… en Direct et dans
  la liste des chaînes du lecteur.

## [1.2.29] — 2026-10-06 (Android TV)

### Corrigé
- Films / Séries et accueil : la première carte d'une rangée n'est plus rognée à gauche quand elle prend le focus
  (agrandissement et liseré coupés par le bord de la rangée).

## [1.2.28] — 2026-10-06 (Android TV)

### Corrigé
- Menu latéral : ouverture de nouveau fluide (les neuf entrées étaient recomposées à chaque image de l'animation
  depuis la 1.2.25) et libellés affichés sans temps mort.
- Titres coupés sur une ligne : carte « Reprendre la lecture », « Derniers films / séries ajoutés » et grilles
  Films / Séries affichent désormais le titre sur deux lignes.

## [1.2.27] — 2026-10-05 (Android TV)

### Corrections
- Fluidité en changeant d'écran : plus de superposition de l'ancien écran sous le nouveau (fond opaque), menu refermé
  dès le choix d'une page, Films et Séries sans message « aucun film » ni grille à plat transitoires (squelettes de
  rangées à taille fixe pendant le chargement).

## [Bureau 1.2.27] — 2026-10-05

### Corrections
- macOS : mise à jour automatique sans signature Apple. L'application télécharge elle-même la nouvelle version, puis « Installer » remplace l'application et la relance (l'ancienne est restaurée en cas d'échec). À installer une dernière fois à la main ; les suivantes sont automatiques.

## [1.2.26] — 2026-10-05 (Android TV)

### Corrections
- Menu latéral : neuf entrées + synchro + profil tiennent à l'écran (Paramètres n'est plus écrasé en une barre).
- Page série : → depuis « Lecture » va sur l'épisode à reprendre (sinon le premier), plus sur celui du bas.
- Sous-titres : plus activés d'office à la reprise d'un film ou d'une série ; ils suivent le dernier choix (piste choisie = activés, « Désactivés » = désactivés).
- Épisode suivant automatique : enfin effectif en fin d'épisode (Réglages › Lecture), saison suivante comprise ; l'épisode terminé est marqué vu.

## [Bureau 1.2.26] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Direct, programme en cours : la description n'est plus coupée au milieu d'une ligne ; « Voir plus » pour la lire en entier.

## [1.2.25] — 2026-10-05 (Android TV) · Bureau 1.2.25

### Nouveautés
- Favoris : onglet **Tout** (ouvert par défaut) qui regroupe chaînes, films et séries, classés par section avec leur nombre.

## [Bureau 1.2.24] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Menu latéral : libellés longs (« Abonnement », « Suscripción ») plus tronqués.

## [1.2.24] — 2026-10-05 (Android TV) · Bureau 1.2.23

### Nouveautés
- Menu **Abonnement** (Android, Windows, macOS) : état de l'abonnement IPTV de la source active tel que l'indique le fournisseur — statut, date d'expiration et jours restants, connexions utilisées / autorisées, date de création, compte d'essai, serveur. Lu en direct, bouton Actualiser.

## [Bureau 1.2.22] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Favoris : la lecture par type (direct, films, séries) ne renvoyait jamais rien — cœur jamais rempli sur les fiches, onglets de la page Favoris à 0, favoris absents des rangées — alors que les favoris étaient bien enregistrés et synchronisés.

## [Bureau 1.2.21] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Favoris partagés : un favori ajouté sur un autre appareil (TV) pour un film ou une série absent du catalogue local était ignoré, puis renvoyé comme « retiré » au prochain échange (et pouvait disparaître de la TV). Il est maintenant appliqué avec la fiche demandée au fournisseur, ou réessayé plus tard, et n'est plus jamais transformé en retrait.
- Favoris et reprises : échange immédiat au retour sur la fenêtre (au plus une fois par minute), en plus du passage toutes les 5 minutes.

## [1.2.23] — 2026-10-05 (Android TV)

### Corrections
- Synchronisation : une réponse coupée en plein téléchargement (JSON tronqué) est réessayée ; si la liste complète d'une partie (direct, films, séries) est coupée et que le serveur filtre par catégorie, les catégories actives sont téléchargées une par une au lieu de faire échouer la synchro. L'ancien catalogue reste en place tant que le nouveau n'est pas complet.

## [Bureau 1.2.20] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Direct, films, séries : quand le serveur coupait la liste complète en cours de téléchargement, seules les premières catégories étaient gardées, sans erreur (catégories cochées mais absentes). La coupure est maintenant détectée et les catégories manquantes sont téléchargées une par une, sans doublon.
- Puces de catégories (Direct, Films, Séries) : défilement à la molette et flèches ‹ › au survol ; la catégorie choisie reste visible.
- Rangées horizontales (Accueil, rangées de catégories) : flèches ‹ › au survol pour défiler à la souris.

## [Bureau 1.2.19] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Accueil, « Reprendre la lecture » : une affiche de série (image haute) ne fait plus déborder la carte sur toute la largeur ; même correctif pour les vignettes d'épisodes et l'affiche de la fiche série.

## [Bureau 1.2.18] — 2026-10-05 (Mac, Windows, Linux)

### Nouveautés
- Mise à jour prête : bandeau « Redémarrer et installer » dès que la nouvelle version est téléchargée (sinon installation à la fermeture de l'application).
- Application laissée ouverte : nouvelle recherche de mise à jour toutes les 6 heures.

## [Bureau 1.2.17] — 2026-10-05 (Mac, Windows, Linux)

### Corrections
- Films et séries : les tris « Récents », « Ordre du fournisseur » et « Mieux notés » s'appliquent aussi à la vue par rangées de catégories ; « Mieux notés » fonctionne désormais dans une catégorie.
- Mise à jour : la recherche ne trouvait jamais la nouvelle version de bureau (elle lisait la release Android marquée « Latest ») ; elle vise maintenant la dernière release de bureau publiée.
- Mise à jour : une vérification échouée n'affiche plus « Vous avez la dernière version ».

## [1.2.22] — 2026-10-05 (Android TV) · Bureau 1.2.16

### Corrections
- Gestion des catégories : les catégories cochées sont toujours listées en premier (TV, Mac, Windows), ordre du fournisseur conservé dans chaque groupe.
- Bureau : une série regardée sur un autre appareil apparaît avec sa dernière position même si elle n'a jamais été ouverte sur ce poste.
- Bureau : affiches manquantes retrouvées pour les titres longs avec sous-titre (recherche sur le titre principal) ; les anciens « introuvable » sont réessayés.

## [1.2.21] — 2026-10-05 (Android TV)

### Corrections
- Accueil, « Reprendre la lecture » : bas de la carte plus coupé ; affiche de la série pour les épisodes déjà enregistrés sans image.

### Documentation
- README (FR/EN) et site : partage des favoris et reprises, catégories partagées, guide complémentaire, zapping et liste des chaînes, Google TV, lien IPTV du tableau de bord.

## [1.2.20] — 2026-10-05 (Android TV)

### Nouveautés
- Favoris, positions de reprise et derniers vus partagés entre la TV, le Mac et Windows (par source du compte, profils rapprochés par nom ; la modification la plus récente gagne, un favori retiré l'est partout).

### Corrections
- Textes tronqués : la taille de police système de la box n'agrandit plus les textes dans des cadres fixes.
- Épisodes : affiche de la série quand l'épisode n'a pas d'image (carte « Reprendre » vide, absence dans Google TV).
- Google TV : une seule tuile par chaîne (TF1 HD / 4K / UHD).

## [Bureau 1.2.15] — 2026-10-05

### Nouveautés
- Favoris, positions de reprise et derniers vus partagés avec la TV (synchro au lancement, puis toutes les 5 min).

## [1.2.19] — 2026-10-05 (Android TV)

### Corrections
- Lecture : la box ne se met plus en veille pendant un film, un épisode ou le direct.
- Catégories partagées : des réglages reçus pour un type pas encore chargé (séries après le direct) restent en attente au lieu d'être marqués appliqués ; un état local jamais publié (ex. séries activées sur la TV) est publié à la fin de la synchro, et suit sur le Mac.

## [1.2.18] — 2026-10-05 (Android TV)

### Corrections
- Menu : ne s'ouvre plus tout seul (focus récupéré pendant une mise à jour en arrière-plan) ; seulement à la télécommande.
- Page série : la sélection ne saute plus sur un épisode au milieu quand les épisodes se rechargent.
- Films et épisodes : position de reprise enregistrée toutes les 30 s (reprise fiable même après une coupure).

## [1.2.17] — 2026-10-05 (Android TV)

### Nouveautés
- Google TV : les dernières chaînes du direct regardées apparaissent dans « Continuer à regarder » de l'accueil, et la chaîne d'accueil Ultra TV se remplit avec elles quand il n'y a pas (assez) de favoris.

## [Bureau 1.2.14] — 2026-10-05

### Corrections
- « Catalogue vide » : le message indique qu'aucune catégorie n'est active (plus « pour les langues choisies »).

## [1.2.16] — 2026-10-05 (Android TV)

### Corrections
- Guide : les programmes ne disparaissent plus après une resynchronisation des chaînes (identifiants de chaînes conservés) ; une catégorie activée reçoit son guide dans la minute, pas la nuit suivante.
- Lecteur : titre de l'en-tête plus coupé en bas.

### Nouveautés
- Guide complémentaire (Réglages › Synchronisation) : XMLTV France par défaut, ou epgshare01 (beIN Sports, Arabie saoudite, Émirats). Complète uniquement les chaînes sans programme, par identifiant, par nom ou en « +N ».

## [1.2.15] — 2026-10-04 (Android TV)

### Corrections
- Guide : une chaîne sans identifiant EPG reprend le programme de la chaîne du même nom (même pays d'abord) qui en a un — ex. les catégories HEVC, Général, Cinéma dont seule la catégorie VIP RAW porte les identifiants.

## [1.2.14] — 2026-10-04 (Android TV)

### Nouveautés
- Chaînes décalées (« TF1 +1 », « M6 +2 ») : programme de la chaîne de base décalé d'autant d'heures, dans le guide comme dans le Direct.

## [1.2.13] — 2026-10-04 (Android TV)

### Corrections
- Guide : tous les flux d'une même chaîne (HD, 4K, UHD…) reçoivent son programme (avant : un seul).
- Programme court du fournisseur : horaires corrigés du fuseau du serveur (décalage de 2 h avec un serveur à Paris).

## [1.2.12] — 2026-10-04 (Android TV)

### Corrections
- Programme en cours : si le guide complet n'est pas (encore) téléchargé, il est demandé chaîne par chaîne au fournisseur (écran Direct, liste des chaînes du lecteur, bandeau).
- Chaînes en plusieurs exemplaires : pastille de qualité (SD, HD, FHD, 4K) et mentions RAW / HEVC / 50 FPS sur chaque ligne, dans le Direct et dans la liste du lecteur.

## [1.2.11] — 2026-10-04 (Android TV)

### Corrections
- Direct : Haut/Bas zappent toujours (le bandeau de la chaîne s'affiche sans voler le focus), OK ouvre la liste des chaînes, Gauche/Droite ou Menu donnent accès aux commandes. Touches chaîne +/- et TV prises en charge (télécommandes Google TV type Mecool G10).
- Liste des chaînes du lecteur : seulement les catégories actives.
- Le son ne continue plus après avoir quitté l'application (pause en arrière-plan, plus d'image dans l'image sur TV) ; reprise au retour.
- Horloge du lecteur : n'applique plus le décalage du guide (elle avançait d'une heure). Nouveau réglage Affichage › Fuseau horaire.
- Catégories : noms du fournisseur tels quels (plus de doublons « SPORT »), ordre de la playlist conservé (catégories, chaînes, films, séries) ; filtre court « FR » = mot entier.

## [Bureau 1.2.13] — 2026-10-04

### Corrections
- Catégories : noms du fournisseur tels quels (plus de doublons « SPORT ») ; filtre court « FR » = mot entier.

### Tableau de bord
- « Afficher le lien IPTV » sur chaque source (à la demande, avec bouton Copier).

## [1.2.10] — 2026-10-04 (Android TV)

### Corrections
- Catégories : une catégorie activée se charge tout de suite, sans attendre la fin de la synchro complète.
- Lecteur : nouvel écran de chargement (fond flouté, logo, barre de progression) ; options sur une seule ligne.
- Sous-titres en ligne : panneau plus tronqué, plus de faux « Appairez l'appareil » quand le Worker par défaut est utilisé.

## [1.2.9] — 2026-10-04 (Android TV)

### Nouveautés
- Films et Séries : vue « Tous » en rangées par catégorie (comme Netflix), « Voir tout » ouvre la grille de la catégorie.

## [1.2.8] — 2026-10-04 (Android TV)

### Nouveautés
- Accueil : derniers films et séries ajoutés, dernières chaînes regardées.
- Recherche : programmes du Guide TV (« Au programme »), une entrée par œuvre (doublons retirés).
- Affiches manquantes complétées par TMDB (via le Worker).

### Corrections
- Catégories : ordre conservé pendant une synchro, activer/désactiver/tout activer immédiats, « Chargement… » au lieu de « 0 chaîne » avant téléchargement, écran fluide pendant une synchro.
- Plus de filtre ni d'étiquette de langue (Direct, Films/Séries, Catégories).
- Menu : le focus va sur la page ouverte (et non sur Rechercher).
- « Qui regarde ? » : Retour garde le profil courant au lieu de quitter l'application.

## [Bureau 1.2.12] — 2026-10-04

### Nouveautés
- Films et Séries : vue « Tout » en rangées par catégorie (comme sur la TV), « Voir tout » ouvre la grille.

## [Bureau 1.2.11] — 2026-10-04

### Corrections
- Lecteur : panneau Chaînes et zapping ▲▼ limités à la catégorie de la chaîne en cours (même lancée depuis l'accueil ou la recherche) ; titre du panneau = catégorie.
- Direct / Films / Séries : plus de bouton « Langues : … ».

## [Bureau 1.2.10] — 2026-10-04

### Modifications
- Réglages › Catégories : plus de filtre ni d'étiquette de langue (détection peu fiable selon les fournisseurs) ; onglets Direct/Films/Séries, recherche dans le nom, « Tout activer / Tout désactiver » sur la vue filtrée.

## [Bureau 1.2.9] — 2026-10-04

### Nouveautés
- Recherche dans le Guide TV : les chaînes qui diffusent (ou vont diffuser) le programme cherché.
- Réglages › Catégories : langues regroupées par langue (et non par pays), noms lisibles, 12 principales puis « Plus de langues », case partielle visible.

## [Bureau 1.2.8] — 2026-10-04

### Corrections
- Affiches manquantes complétées par TMDB (via le Worker), doublons retirés de la recherche.
- Lecteur, panneau Chaînes : logos, liste centrée sur la chaîne regardée, onglets superposés corrigés.

## [1.2.7] — 2026-10-04

### Nouveautés
- **Catégories et langues partagées entre appareils** (cloud) : masquer/afficher des catégories ou changer les langues sur un appareil s'applique aux autres (le plus récent l'emporte). Interrupteur « Synchroniser catégories et langues » dans Réglages › Cloud, activé par défaut. Au premier lancement de cette version, la configuration déjà faite sur le bureau est publiée pour servir de référence aux autres appareils.
- **Bureau, Réglages › Catégories** : toutes les langues présentes, sans doublon (alias, drapeaux, préfixes reconnus), une case par langue pour tout activer/désactiver d'un coup, « Tout activer / Tout désactiver » sur la vue filtrée.

## [1.2.6] — 2026-10-04

### Corrections
- **Mise à jour intégrée** : installe toujours la version la plus récente (revérification au clic sur « Installer ») ; avant, la version vue au démarrage était téléchargée même si une plus récente était sortie entre-temps.

## [1.2.5] — 2026-10-04

### Nouveautés
- **TV, lecteur en direct** : OK ouvre la liste des chaînes (focus sur la chaîne regardée) ; ▲▼ zappent toujours ; Info/Menu affichent les commandes.
- **Tableau de bord** : « Importer une image du QR » (capture ou photo, ou Ctrl/Cmd+V) pour appairer depuis un ordinateur sans caméra ; décodage local, rien n'est envoyé.

## [1.2.4] — 2026-10-04

### Corrections
- **TV, source reçue du cloud en lien M3U `get.php`** (« Le fournisseur n'autorise pas ce type d'accès ») : le fournisseur cloud est normalisé en Xtream Codes avant la fusion. Avant, la fusion jugeait la version cloud (M3U) différente de la locale déjà convertie (Xtream) et réécrivait l'adresse get.php avec des identifiants vides à chaque synchro cloud. Une source déjà abîmée est réparée automatiquement à la synchro suivante.

## [1.2.3] — 2026-10-04

### Performances (TV)
- Retour au niveau de la 1.1.1 mesuré sur émulateur bas de gamme (CPU du fil principal à moins de 8 %, démarrage identique, mémoire 113 → 102 Mo) : mode tactile lu sans suivi par chaque élément, rail qui ne se recompose plus à chaque image de son animation, profil de démarrage étendu aux nouveaux écrans.

### Corrections
- Grille Films/Séries : la note sous l'affiche n'est plus rognée.

## [1.2.2] — 2026-10-04

### Corrections
- **TV, appairage cloud depuis l'assistant** : la source Xtream reçue passe par le choix des langues avant toute synchro (avant : tout le catalogue d'un coup, box écrasée) ; « Regarder la TV » affiche un écran de chargement au lieu d'un écran noir.
- **TV** : choisir une page referme le menu ; le Guide ne bloque plus GAUCHE vers le menu ; l'invite de mise à jour se ferme toujours et explique la désinstallation unique si la signature change.
- **Bureau** : l'assistant accepte une adresse `get.php` saisie en M3U (conversion en Xtream, plus de « champs obligatoires ») ; première synchro lancée automatiquement après conversion ; choix des langues respecté (catalogue Films/Séries) et reprise d'une synchro interrompue ; Guide TV : correspondance des chaînes sans casse (TF1, France 2… avaient un guide vide) ; textes arabes complets (test de complétude) ; loupe des champs de recherche alignée ; bande de titre réservée sous les boutons de fenêtre macOS.
- **Release** : APK aussi publiés sous un nom stable (`releases/latest/download/UltraTV-<abi>.apk`).

## [1.2.1] — 2026-10-04

### Corrections
- **Mise à jour Android impossible** (« conflit avec un package existant ») : depuis les APK par processeur, la re-signature ne trouvait plus de fichier et les releases partaient signées avec une clé de debug jetable. Tous les APK sont désormais signés avec la clé de release, et la publication échoue si un APK reste signé en debug. *Une désinstallation unique est nécessaire pour quitter la 1.1.0/1.2.0 ; ensuite la mise à jour intégrée fonctionne.*
- **Code d'appairage tronqué** sur box (6 caractères visibles sur 8) : les cases s'adaptent à la largeur disponible.
- **Écran d'appairage de l'assistant** : plein écran (plus de logo en double ni de boutons écrasés).
- **Bureau** : une adresse `get.php` saisie en lien M3U devient une source Xtream Codes (plus d'« HTTP 884 »), y compris pour une source déjà enregistrée ; zone de titre réservée sous les boutons de fenêtre macOS.

### Nouveautés
- **Appairage en un scan** : le QR de la TV ouvre la page d'appairage du tableau de bord avec le code pré-rempli.
- **Nouveau tableau de bord cloud** : identité Ultra TV, clair et sombre, pensé pour le téléphone ; code saisi avec ou sans tiret.

## [1.2.0] — 2026-10-04

### Nouveautés
- **Smartphone et tablette Android** : interface tactile (barre de navigation basse sur téléphone, menu latéral et volets côte à côte sur tablette), lecteur à gestes, formulaires calés au-dessus du clavier.
- **Application de bureau Windows et macOS** (`web/` React + Vite + Dexie, `electron/`) : même design que la TV, catalogue local, identifiants chiffrés par le trousseau système, lecture directe, mise à jour automatique ; publication par tag `desktop-vX.Y.Z`.
- **Synchronisation multi-appareils** : même fournisseur sur tous les appareils d'un compte, source propre à un appareil tant qu'elle n'est pas partagée, choix des appareils destinataires source par source (application et tableau de bord). Worker : `GET /api/config` (`self`, `devices`, `providers` avec `sharedWith`), `POST/PUT/DELETE /api/device/providers`, `PATCH /api/device`, mutations d'un compte sérialisées par un verrou Durable Object.
- **Bureau** : la Recherche sort du rail (bouton rond sous le logo) avec le raccourci `Ctrl/Cmd + K` ou `/` depuis tout écran ; cases à cocher aux couleurs de la charte (accent `#D91E2B`, coche blanche) en clair et sombre.
- Site et READMEs (FR/EN) : une section par appareil, captures téléphone, tablette, bureau et tableau de bord cloud.

### Corrections
- **Accueil Android, source en erreur** : message lisible, bouton « Ouvrir les Réglages des sources » (au lieu de « Corriger la source »), focus initial laissé au menu et non au bouton.
- **Tableau de bord** : les cases d'affectation des sources s'affichent en ligne avec leur libellé (elles prenaient toute la largeur) et reprennent la couleur d'accent.
- Inscription au tableau de bord depuis un navigateur sans en-tête `Referer` (politique `same-origin`, contrôle d'origine tolérant), conservé à la fusion.

## [1.1.1] — à publier

### Corrections
- **Formulaires de source** : le dialogue tient toujours dans l'écran (contenu défilant, boutons « Annuler » / « Ajouter et synchroniser » épinglés et toujours atteignables) ; ▼ depuis le dernier champ et l'action « OK » du clavier mènent à « Ajouter » ; plus de « Champ requis » à l'ouverture.
- **Adresse `get.php` collée comme lien M3U** : détectée et ajoutée comme source Xtream Codes (note « Adresse reconnue »). Une source M3U déjà enregistrée ainsi est convertie au prochain lancement ou à « Réessayer » ; l'erreur du fournisseur (884) propose « Passer en Xtream Codes ».
- **Menu latéral** : animation d'ouverture propre (libellés et logotype après 70 % de l'élargissement, icônes à position fixe, rail rogné, bascule instantanée sans animations ou en mode économe) ; routes explicites et test de correspondance item/route.
- **Arabe (RTL)** : mise en miroir effective avec la langue système arabe, dégradés des visuels, logotype « ULTRA TV », durées, plages horaires et noms de jours dans la langue choisie, tuiles de profils.
- **Traductions** : écrans « Profils » complétés en espagnol et en arabe, « Resynchroniser », badges d'épisodes en arabe ; un test échoue si une clé manque ou si une valeur reste identique à l'anglais.

### Nouveautés
- **Nouvelle icône** « écran » (adaptative avec couche monochrome, bannière TV, logo des écrans).
- **Recherche** accessible depuis n'importe quel écran : bouton sous le logo du menu latéral, touches Recherche et micro de la télécommande.
- **Depuis le cloud** : 4e option de l'étape Source et de l'accueil vide ; l'adresse du tableau de bord s'affiche en clair avec un QR code (écran d'appairage et Réglages › Sources) ; la box porte une étiquette hachée « UTV-XXXXXX ».
- **Mise à jour intégrée** : télécharge l'APK adapté au processeur (`UltraTV-<version>-<abi>.apk`, vérifié par `SHA256SUMS.txt`), repli sur l'universel.
- Documentation : README en français et en anglais, captures en français, anglais et arabe, site FR/EN.

### Retraits
- **Support Stalker** retiré (jamais validé). Une source Stalker déjà enregistrée s'affiche « Type de source non pris en charge » et peut être supprimée.

## [1.1.0]

Refonte complète de l'interface, deux moteurs de lecture, réglages automatiques selon l'appareil, profils, replay, pause du direct et fiches enrichies.

### Design
- Interface reprise à la maquette sur tous les écrans : accueil, Direct, guide, Films, Séries, fiches, recherche, favoris, enregistrements, réglages, appairage, formulaires d'ajout, états vides, hors ligne et erreur de source.
- Thèmes Sombre, Clair et Automatique ; jetons de couleur sensibles au thème. Le lecteur reste toujours sombre : l'état dérive désormais de la navigation (plus de compteur d'entrées/sorties).
- Polices Sora et Manrope embarquées (licence OFL) ; échelle d'écran normalisée sur la hauteur (720p, 1080p et 4K identiques).
- Retrait de MultiView et de l'ancien code éditorial (Instrument Serif, Geist, jetons `UltraTokens`).

### Performance et appareils
- Réglages automatiques : l'`AdaptiveProfile` classe l'appareil (Bas, Moyen, Haut) et dimensionne tampon, parallélisme de synchro, taille des lots, plafond de résolution et débit ; box à peu de mémoire : 720p / 6 Mb/s maximum.
- Synchronisation incrémentale (durée de vie par partie du catalogue), téléchargement par catégorie, pic mémoire de synchro divisé par plus de deux sur un catalogue de 54 000 chaînes.
- Index plein texte (FTS4) pour la recherche instantanée ; listes paginées ; images dimensionnées au besoin.

### Sécurité
- Appairage au cloud par code à 8 caractères : jeton d'appareil aléatoire de 256 bits, haché côté serveur, chiffré dans le Keystore sur l'appareil, révocable. La MAC n'est plus une clé.
- Identifiants des sources chiffrés au repos (Worker : AES-GCM). Aucune URL de flux ni identifiant affiché ou journalisé (`UserText` masque URL et identifiants dans les messages).
- Un nom de source laissé vide ne reprend plus l'adresse du serveur.

### Lecteurs
- Deux moteurs : ExoPlayer (Media3) et LibVLC, choix Auto / ExoPlayer / VLC et décodage Auto / Matériel / Logiciel, avec repli automatique et mémorisation par chaîne.
- Préréglages de tampon (Faible latence, Auto, Équilibré, Stable, Personnalisé) et adaptation en cas de rebuffering.
- Panneau de réglages à onglets (Pistes, Affichage, Lecteur, Statistiques) ; qualité préférée et « Autres qualités ».

### Langues, catégories, profils
- Choix des langues à la première source, avant la synchro ; filtre SQL par langue (chaînes, films, séries) ; langues par profil.
- Catégories actives (un seul interrupteur), séparateurs en en-têtes de section, badges de qualité, nettoyage des noms décoratifs.
- Profils : écran « Qui regarde ? », gestion dans les réglages, profil Enfants, favoris et historique par profil.

### Replay, pause du direct, rappels
- Replay (catch-up Xtream) depuis le guide ; pause du direct par tampon disque circulaire.
- Rappels et enregistrements programmés depuis le guide, notifications au démarrage du programme.
- Zapping : saisie du numéro, Retour = chaîne précédente, 20 chaînes récentes ; minuterie de veille 30 / 60 / 90 min ou fin de programme.

### Fiches, sous-titres, Google TV
- Fiches enrichies via TMDB (affiche, synopsis, distribution, bande-annonce) par le Worker ; détails film et série en cache.
- Sous-titres : recherche en ligne OpenSubtitles par le Worker, style avancé (taille, couleur, fond, contour, position, décalage).
- Google TV : Watch Next, chaîne Favoris, recherche vocale et globale, liens profonds `ultratv://`.

### Worker
- Proxy TMDB en liste blanche (jeton v4 Bearer, repli clé v3) et proxy OpenSubtitles ; secrets `TMDB_READ_TOKEN`, `TMDB_API_KEY`, `OPENSUBTITLES_API_KEY`.

### Corrections notables
- Installation neuve : écran noir permanent (aucun profil créé par Room hors migration).
- Lecteur : pilules devenues claires après un lien profond ouvert pendant la lecture.
- Migrations Room : chaîne unique `ALL_MIGRATIONS` ; base de la 1.0.30 migrée sans perte.

## [1.0.30]
Dernière version de la série 1.0 (voir les notes de version GitHub).

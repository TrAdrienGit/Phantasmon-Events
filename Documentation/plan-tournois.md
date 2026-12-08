# Plan : les tournois (Phantasmon Events)

> Rédigé le 2026-10-29 sur demande. Première brique du moteur d'événements, après les hubs miroirs (D-38).

## 1. Deux types de tournois

| | Weekly | Tournoi à arbre |
|---|---|---|
| Fréquence | Chaque semaine environ | Événements plus rares, plus sérieux |
| Forme | **Rondes suisses** | **Double élimination** : winner bracket et loser bracket (repêchage) |
| Inscrits | Sans limite | Sans limite (l'arbre s'adapte, exemptions au 1er tour) |
| Durée | ~3 h de jeu (4 h avec présentation et check-in) | Selon le nombre d'inscrits |
| Affichage | Rondes et classement par points | Arbre |

## 2. Choix retenus (2026-10-29)

| Sujet | Choix |
|---|---|
| Combats | Combats **Ghost** de Phantasmon ; le backend relève lui-même la victoire ou la défaite |
| Format d'un match | **Réglable par tournoi** : Bo1, Bo3 ou Bo5 |
| Lancement | **Invitation automatique** : à l'annonce d'une ronde, le backend invite les deux joueurs de chaque match ; le lobby Ghost habituel s'ouvre |
| Rondes d'un weekly | **Nombre calculé** (log₂ du nombre de joueurs, arrondi au-dessus), que l'admin peut changer : ajouter une ronde, arrêter plus tôt |
| Passage d'une ronde à l'autre | **Jamais automatique** : un admin l'annonce |
| Interfaces | **En jeu** (écrans Phantasmon) **et page web** publique en lecture seule (classement, rondes, arbre), pour Discord ou un stream. Depuis le 2026-12-08, la page vit dans un site communautaire privé, à part ; Events ne garde que son API `/public/tournaments` |
| Format de combat | **Un format Smogon obligatoire** par tournoi, parmi 22 formats du lobby Ghost (`TournamentForm.FORMATS` : National Dex en tête : NatDex, Ubers, UU, RU, Monotype, LC, 1v1, AG ; puis OU, Ubers, UU, RU, NU, PU, ZU, LC, Monotype, 1v1, AG ; puis Champions OU, UU et NatDex, depuis le 2026-11-27) ; imposé dans le lobby, équipes vérifiées |
| Grande finale | Le joueur venu du loser bracket doit battre **deux fois** celui du winner bracket (finale de remise à zéro) |
| Forfaits | Déclarés **par un admin** seulement |
| Annonces | Dans le chat des inscrits **et au milieu de l'écran** (titre et sous-titre façon `/title`) |
| Classement de saison | Non |
| Admins | Ceux de Phantasmon (`admins.txt` : MystAria_, TestPlayer2) |

## 3. Règles

### Ronde suisse (weekly)

- Victoire de match : 1 point, défaite : 0.
- Ronde 1 : appariement au hasard. Ensuite, les joueurs à égalité de points s'affrontent (« groupes de points ») ; si
  un groupe est impair, le dernier descend dans le groupe suivant.
- Deux joueurs ne se rencontrent jamais deux fois tant que c'est possible.
- Nombre impair de joueurs : un joueur est **exempté** (bye), il marque 1 point ; jamais deux fois le même, et en
  priorité le moins bien classé.
- Départage du classement, dans l'ordre : points, puis **Buchholz** (somme des points des adversaires rencontrés),
  puis pourcentage de victoires des adversaires, puis confrontation directe.
- Un joueur retiré (kick, abandon) n'est plus apparié ; ses matchs déjà joués comptent pour ses adversaires.

### Double élimination (tournoi à arbre)

- Placement au hasard (ou têtes de série plus tard). Arbre complété à la puissance de 2 supérieure par des
  exemptions au 1er tour.
- Le perdant d'un match du winner bracket descend dans le loser bracket ; deux défaites : éliminé.
- **Grande finale** : le vainqueur du winner bracket contre celui du loser bracket. Si ce dernier gagne, une
  **finale de remise à zéro** se joue (les deux ont alors une défaite).
- Les matchs s'enchaînent dès que les deux joueurs sont connus, mais un admin lance chaque tour (même règle que
  les rondes : rien d'automatique).

## 4. Déroulement

1. **Création** (admin) : nom, type (weekly / arbre), Bo1/Bo3/Bo5, format Smogon, date et heure
   de début, ouverture et fermeture des inscriptions.
2. **Inscriptions** : les joueurs s'inscrivent dans la fenêtre prévue, depuis l'écran en jeu ; liste des inscrits
   visible par tous.
3. **Check-in** (avant le début) : chaque inscrit confirme sa présence ; les absents sont retirés au lancement.
4. **Ronde / tour** : l'admin annonce ; le backend apparie, invite les deux joueurs de chaque match (lobby Ghost,
   format imposé) et relève les résultats. Les matchs en Bo3/Bo5 relancent un combat jusqu'à la victoire.
5. **Fin de ronde** : quand tous les matchs ont un résultat, l'admin voit le classement à jour et annonce la
   suivante.
6. **Fin du tournoi** : classement final (weekly) ou vainqueur (arbre), gardé dans l'historique.

### Pouvoirs des admins

Inscrire ou désinscrire un joueur, le retirer (kick) en plein tournoi, **modifier le résultat d'un match**, déclarer
un forfait (joueur absent à son match), relancer une invitation, annoncer la ronde suivante, ajouter ou supprimer
une ronde, mettre le tournoi en pause, le clore ou l'annuler.

### Annonces

Ronde annoncée, son adversaire, résultats et fin du tournoi : dans le chat des inscrits, et en titre au milieu de
l'écran pour ce qui concerne le joueur (« Ronde 3 » / « contre MystAria_ »).

### Cas particuliers

- **Joueur absent à son match** : l'admin déclare le forfait.
- **Déconnexion en plein combat** : le combat Ghost se termine par un match nul ; l'admin tranche ou fait rejouer.

## 5. Architecture

- **Backend** (`Phantasmon-Backend`, module `events/tournament`) : tables `tournaments`, `tournament_players`,
  `tournament_rounds`, `tournament_matches`, `tournament_games` ; appariements suisses et arbre calculés côté
  backend ; il écoute les fins de combats Ghost (`LiveBattleService`) pour remplir les matchs ; il pousse les
  changements aux clients par WebSocket (`EventsTournament*`).
- **Client** (`Phantasmon-Events`) : écrans en jeu (liste des tournois, inscription, inscrits, rondes, classement,
  arbre, panneau admin) ; plus de commandes : `/phantasmon event tournament` ouvre le menu (D-39).
- **Page web** : servie par le backend (accessible publiquement par l'adresse Tailscale Funnel déjà en place),
  lecture seule, mise à jour en direct.

## 6. Phases

| Phase | Contenu |
|---|---|
| T1 | Backend : modèle de données, création, inscriptions et check-in, commandes admin, tests unitaires des appariements suisses |
| T2 | Weekly jouable : annonce de ronde, invitations automatiques, relevé des résultats (Bo1/3/5), classement et départages, pouvoirs admin |
| T3 | Écrans en jeu : liste, inscription, rondes, classement, panneau admin |
| T4 | Tournoi à arbre : double élimination, écran de l'arbre |
| T5 | Page web publique (classement, rondes, arbre, en direct) |

Chaque phase se termine par une validation en jeu.

## 7. État (2026-10-30)

- T1 (création, inscriptions, check-in) et T3 partiel (menu des tournois, formulaire de création) : **validés**.
- T2 (weekly jouables) : **validé à deux comptes**. Ajustements demandés : équipe vérifiée au check-in ; une ronde
  **appaire** les joueurs sans ouvrir de lobby, ils lancent leur combat eux-mêmes (seulement entre eux) ; adversaire en
  surbrillance et flèche à l'écran ; dates JJ-MM-AAAA ; effacement d'un tournoi annulé ou terminé.
- Reste : test grandeur nature (plus de joueurs : exemptions, appariements par points), T4 (double élimination),
  T5 (page web) ; la page web est refaite le 2026-11-11 (§9).
- 2026-10-30 : T4 (arbre en double élimination, tours ouverts par un admin, finale décisive) et T5 (page web
  publique `/t`) **validés à deux comptes** ; check-in accepté si l'équipe Ghost **ou** la party Cobblemon respecte le
  format. À reprendre : le design de la page web (premier jet fonctionnel).

## 8. Formulaire de création (fait et validé le 2026-11-11)

- **Dates explicites** : ouverture et fermeture des inscriptions, **ouverture du check-in** et **fermeture du
  check-in** (le « début »). Toutes facultatives et contrôlées dans l'ordre (`ERROR_TOURNAMENT_INVALID_DATES`).
- **Étapes déclenchées par les dates** (choix retenu) : à l'ouverture du check-in, il s'ouvre tout seul ; à sa
  fermeture, le tournoi démarre avec les présents et sa première ronde (ou vague) s'ouvre. Un démarrage impossible
  (moins de deux présents) laisse le tournoi en check-in pour un admin. Chaque étape reste déclenchable à la main.
- **Saisie guidée** : l'admin tape seulement les chiffres ; `10112026` s'affiche `10-11-2026`, `1910` s'affiche
  `19:10`. Une croix efface une date ; en modification, une date effacée est retirée (`clear`).

## 9. Affichage refait (fait et validé le 2026-11-11)

**En jeu**, les tournois sont une page du menu Phantasmon (« Tournois », `TournamentsPage`, placée après Hubs, ouverte aussi par la
touche des tournois et `/phantasmon event tournament` ; visible une fois connecté au backend), dans la DA V2, en grand format (640 × 360) :

- **Liste** : cartes par tournoi (couleur de statut, format, Bo, type, têtes des premiers inscrits, prochaine date,
  badge « Inscrit » / « Présent »), filtres « À venir · en cours » / « Terminés », bouton de création (admins).
- **Fiche** : en-tête (retour, statut, action principale : s'inscrire, « Je suis là », se désinscrire), ligne
  d'infos, frise des quatre étapes avec leurs dates, onglets :
  - **Joueurs** : grille avec tête, pseudo, état (présent, en attente, éliminé) ;
  - **Matchs** : ronde par ronde (suisse) ou vague en cours (arbre), cartes de match à deux lignes (tête, pseudo,
    manches gagnées), bord coloré selon l'état (à jouer, en cours, fini), vainqueur en avant, ses propres matchs
    encadrés ;
  - **Classement** : tableau avec médailles (or, argent, bronze), têtes, points, V - D, Buchholz ;
  - **Arbre** (double élimination) : `BracketView`, winners en colonnes, losers dessous, grande finale, traits
    coudés, glissable ; **plein écran** (`BracketScreen`) avec zoom à la molette ;
  - **Admin** : boutons des étapes (modifier les dates, ouvrir le check-in, démarrer, ronde ou vague suivante,
    ± ronde, terminer, annuler, effacer), avec confirmation pour ce qui ne se rattrape pas, et ce que les dates
    feront toutes seules.
- **Actions d'admin au clic** : un joueur (victoire, forfait, relancer le combat, retirer ou éliminer) ou un match
  (victoire ou forfait de l'un ou l'autre, relancer) ; plus de pseudo à taper. « Ajouter un joueur » demande le pseudo.
- Les têtes viennent du skin du joueur (`PhantasmonApi.drawPlayerHead`).

**Sur le web** (`/t`, `/t/<nom>`), page refaite comme un site de tournoi : accueil en sections « En cours »,
« À venir », « Terminés » (cartes avec têtes) ; fiche avec en-tête, étiquettes, frise des étapes datées, onglets
Joueurs, Matchs, Classement (vainqueur mis en avant), Arbre (traits SVG, glissable) ; mode clair et sombre,
téléphone ; mise à jour en direct sans clignoter. Les têtes passent par le backend (`/public/heads/<pseudo>`) : les
visiteurs n'appellent aucun service tiers et aucun UUID ne sort.

## 10. Retours sur la page web (2026-11-11 ; corrigés le 2026-11-12, validés et commités le 2026-11-13)

- **Un vrai nom de tournoi** : l'admin tape un nom lisible (majuscules, espaces, accents : « Weekly OU #1 ») ; le
  slug minuscule qui sert d'identifiant (URL, commandes) en est tiré tout seul (accents ôtés, `_`, 32 caractères,
  `_2`, `_3`… s'il est déjà pris). Les pages, le menu et les annonces affichent le nom ; le formulaire montre
  l'identifiant obtenu. Les anciens tournois, sans nom, gardent leur identifiant.
- **La carte du tournoi collée à l'en-tête** de la page web : lui donner de l'air au-dessus.
- **« Bo1 »** : « Bo » et « 1 » ne sont pas de la même couleur dans l'étiquette ; une seule couleur.

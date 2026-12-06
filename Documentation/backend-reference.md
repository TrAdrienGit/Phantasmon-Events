# Référence du module backend de Phantasmon Events

> D-41 (2026-11-10) : la partie serveur de Phantasmon Events est un module (`backend/`) que le backend Phantasmon charge
> depuis son dossier `addons/`. Cette page reprend ce qui en était décrit dans la référence du backend Phantasmon
> (`Phantasmon-Backend/Documentation/reference/`), qui n'en garde que des renvois. Les décisions sont dans
> `Phantasmon-Backend/Documentation/architecture/decisions.md` (D-38, D-41) ; le plan de séparation dans
> [`plan-separation.md`](plan-separation.md).

## 1. Le module

- Jar `backend/build/libs/phantasmon-events-backend-<version>.jar` (`./gradlew jar` dans `backend/`, après
  `./gradlew publishToMavenLocal` dans `Phantasmon-Backend`). Déployé par `Phantasmon-Backend/scripts/deploy-ubuntu.sh`
  dans `/opt/phantasmon/addons/` (`--no-events` : sans).
- Même package que le cœur (`com.mystaria.phantasmon_backend.events`) : le scan des composants, entités et dépôts du
  cœur le trouve sans rien enregistrer.
- Branché sur les points d'extension du cœur (package `addon`) : `EventsWsHandler` (`WsMessageHandler`),
  `EventNpcService` (`NpcOpponentProvider`), `TournamentRunService` (`TournamentHook`), `MirrorHubKind` (`HubKind`,
  type `MIRROR`), `EventsPublicRoutes` (`PublicRoutesProvider`), `EventsAddon` (`BackendAddon`, annoncé par
  `GET /version` : `"addons": {"phantasmon_events": "<version>"}`).
- Sans le module, le cœur garde les hubs `MIRROR` en base mais les masque (`GET /hubs`, `/hub/anchors`) et refuse
  d'y entrer (`ERROR_HUB_KIND_UNAVAILABLE`) : ils reviennent tels quels quand le module est réinstallé.
- Configuration : `PHANTASMON_MIRROR_SERVER_TOKEN` (ou `phantasmon.mirror.server-token`), jeton du serveur dédié ;
  vide : copie du serveur dédié désactivée.

## 2. Routes REST

Toutes demandent un jeton de joueur, sauf la page publique des tournois et la copie du serveur dédié (son propre jeton).

| Méthode | Route | Accès | Rôle |
|---|---|---|---|
| `GET` | `/events/npcs` | Joueur | Dresseurs PNJ visibles ici (§2.1) |
| `GET` | `/admin/events` | Admin | Événements, ouverts ou non |
| `POST` | `/admin/events/npcs` | Admin | Poser un dresseur PNJ |
| `POST` | `/admin/events/npcs/{uuid}` | Admin | Le modifier (nom, skin, événement, IA, format, place) |
| `POST` | `/admin/events/npcs/{uuid}/team` | Admin | Son équipe : copie de celle de l'admin |
| `DELETE` | `/admin/events/npcs/{uuid}` | Admin | Le supprimer |
| `POST` | `/admin/events/{name}/open` | Admin | Ouvrir ou fermer un événement |
| `GET` | `/tournaments`, `/tournaments/{name}` | Joueur | Tournois et leur état ([`plan-tournois.md`](plan-tournois.md)) |
| `POST` / `DELETE` | `/tournaments/{name}/register` | Joueur | S'inscrire / se désinscrire |
| `POST` | `/tournaments/{name}/check-in` | Joueur | Check-in (équipe Ghost ou party Cobblemon conforme au format) |
| `POST` | `/admin/tournaments` | Admin | Créer un tournoi |
| `POST` | `/admin/tournaments/{name}/schedule`, `/check-in`, `/start`, `/rounds`, `/next-round`, `/finish`, `/cancel`, `/reinvite`, `/result`, `/players` | Admin | Piloter le tournoi |
| `DELETE` | `/admin/tournaments/{name}`, `/admin/tournaments/{name}/players/{username}` | Admin | Effacer un tournoi fini ou annulé ; retirer un joueur |
| `GET` | `/tournament`, `/tournament/{name}`, `/public/tournaments`, `/public/tournaments/{name}` | Public | Page web des tournois (sans UUID de joueur) |
| `GET` | `/`, `/home`, `/site/{name}.png` | Public | Accueil du site public « Village 14 » (en-tête commun `public/site-header.html`) et ses images |
| `GET` | `/t`, `/t/{name}`, `/d`, `/d/latest/{kind}` | Public | Anciennes adresses : redirection permanente (301) vers `/tournament` et `/download` |
| `GET` | `/download`, `/download/files`, `/download/latest/{kind}` | Public | Page des téléchargements, liste des derniers fichiers du partage, redirection vers le dernier jar d'un type (voir plus bas) |
| `GET` | `/league`, `/league/data`, `/league/icon`, `/league/fields`, `/wiki` | Public | Page de la ligue (contenu `site/ligue.json` du partage, sinon `public/league.json` du jar), son icône, et le wiki des terrains |
| `GET` | `/public/skins/{username}` | Public | Corps du joueur tiré du skin Mojang, comme `/public/heads` |
| `GET` | `/public/heads/{username}` | Public | Tête du joueur (PNG 64 × 64, visage et calque du chapeau), tirée du skin Mojang par le backend et gardée 6 h ; 404 pour un inconnu ou sans skin |
| `GET` | `/events/mirror/{hub}`, `/events/mirror/{hub}/tile/{tx}/{tz}`, `/events/mirror/{hub}/ghosts` | Joueur | Terrain d'un hub miroir (D-38) |
| `DELETE` | `/admin/events/mirror/{hub}/ghosts` | Admin | Effacer les blocs fantômes d'un hub miroir |
| `GET` | `/events/hubs/ambiances` | Joueur | Les hubs qui ont une ambiance : `[{ "hub", "ambiance" }]` (2026-11-19) |
| `POST` | `/admin/events/hubs/{name}/ambiance` `{ "ambiance" }` | Admin | L'ambiance Showtime du hub, vue par tous ceux qui y sont, combat ou non ; `""` ou `null` : aucune. `ERROR_HUB_NOT_FOUND`, `ERROR_HUB_AMBIANCE` (id invalide) |
| `POST` | `/admin/hubs/{name}/resize` `{ "delta" }` | Admin | Agrandir / réduire un hub miroir (`ERROR_HUB_NOT_MIRROR`, `ERROR_HUB_INVALID_RADIUS`) |
| `GET` / `POST` | `/server/mirror/...` | Jeton du serveur | Copie du serveur dédié (§2.2) |
| `GET` | `/events/trahison/layout/{hub}` | Joueur | Plan fixe du jeu de trahison, dernière version (`version: 0` si le hub n'en a pas) ; `?version=n` : cette version (celle que la partie a retenue au démarrage) |
| `PUT` / `POST` | `/events/trahison/layout/{hub}` | Admin | Enregistrer une nouvelle version du plan (`POST` : même effet, pour le client qui n'a pas de `PUT`). Validation `ERROR_TRAHISON_LAYOUT_*` ; corps et règles : [`trahison/protocole.md`](trahison/protocole.md) section 4.1 |
| `GET` | `/events/trahison/rooms`, `/events/trahison/rooms/{id}` | Admin | Liste (résumés) et définition d'une salle du jeu de trahison (réservé aux admins : une définition contient les aides et la chaîne) |
| `PUT` / `POST` / `DELETE` | `/events/trahison/rooms/{id}` | Admin | Créer ou remplacer (le serveur numérote la version et calcule difficulté et durée ; `POST` = `PUT`), supprimer. Validation `ERROR_TRAHISON_ROOM_*` ; corps et règles : [`trahison/protocole.md`](trahison/protocole.md) section 4.3 |
| `GET` | `/events/trahison/telemetry/step-times` | Admin | Les médianes des temps d'étape, par mécanisme et par salle (T3.6, §5.8) |
| `GET` | `/events/trahison/exports` | Admin | Les parties qui ont des fichiers de collage (D80) : `{ game, files, updatedAt }` |
| `POST` / `GET` | `/events/trahison/exports/{game}/files/{name}` | Admin | Téléverser (`{ data }` base64) ou télécharger (`{ game, name, size, data }`) un fichier de collage, 256 Mio au plus ; fichiers `<phantasmon.hub.schematics-dir>/trahison_exports/<game>/`, sans base de données. Erreurs `ERROR_TRAHISON_EXPORT_*` |
| `GET` | `/events/trahison/mechanisms` | Admin | Les mécanismes (id, rôles d'indices, paramètres, difficulté et durée par défaut) pour l'éditeur de salle |
| `GET` / `POST` | `/events/trahison/rooms/{id}/schematic.json` | Admin | Les mêmes blocs en JSON `{ id, version, data }` / `{ data }`, `data` en base64 (16 Mio décodés au plus) |
| `GET` / `POST` / `PUT` | `/events/trahison/rooms/{id}/schematic` | Admin | Les blocs de la salle, corps binaire (`application/octet-stream`, 16 Mio au plus), fichier `<phantasmon.hub.schematics-dir>/trahison_rooms/<id>/room.bin` |

Un hub miroir se crée par la route du cœur : `POST /admin/hubs` `{ "name", "mirror": true, "radius" }` ; ses Anchors
par `POST /hub/anchors` avec `"role": "SOURCE"` (une par hub, `ERROR_HUB_SOURCE_TAKEN`) ou `"COPY"` (une par admin,
`ERROR_HUB_ANCHOR_QUOTA`), admins seulement (`ERROR_HUB_MIRROR_ADMIN_ONLY`). Les vues du hub et de ses Anchors portent
`"kind": "MIRROR", "mirror": true, "radius"`.

### 2.1 Dresseurs PNJ des événements

Phantasmon Events (2026-11-02). Un dresseur PNJ appartient à un événement ; les joueurs ne le voient et ne le
défient que si l'événement est ouvert, les admins toujours (pour le régler). Chaque changement envoie
`EventsNpcsChanged` à tous les clients connectés, qui relisent la liste.

- `GET /events/npcs?server=<empreinte>&dimension=<id>` → `[{ "uuid", "event", "open", "name", "skin", "hub", "x", "y",
  "z", "yaw", "ai", "format_id", "team_size", "team_species" }]` (`team_species` : admins seulement) : ceux posés ici
  hors hub, et ceux de chaque hub qui a une ancre ici (`hub` non null : `x`, `y`, `z`, `yaw` en coordonnées du hub, le
  client les place dans chaque zone de ce hub).
- `GET /admin/events` → `[{ "name", "open", "npcs" }]`.
- `POST /admin/events/npcs` `{ "event", "name", "server_fingerprint", "dimension", "x", "y", "z", "yaw" }` → le PNJ ;
  l'événement est créé (fermé) s'il n'existe pas. `400 ERROR_EVENT_NAME` (minuscules, chiffres, `_`, 32 au plus),
  `ERROR_NPC_NAME`.
- `POST /admin/events/npcs/{uuid}` : chaque champ facultatif — `name`, `skin` (pseudo Minecraft, vide : aucun,
  `ERROR_NPC_SKIN`), `event`, `ai` (`random`, `easy`, `normal`, `hard`, `veryhard`, `expert`, ou `reborn-best-<hidden|open>-<first|auto>-<noterrain|terrain>` ; sinon `ERROR_NPC_AI`), `ai_debug` (bool : l'IA explique chaque décision dans le chat du joueur), `format_id`, `intro` et `ambiance` (intro et ambiance de Cobblemon Battle Showtime imposées à ses combats, le PNJ en vedette de l'intro ; `""` ou null : au choix du joueur ; l'ambiance est une « scène » Showtime : `<ambiance>`, ou `<ambiance>|<stade>` pour imposer aussi un stade (ambiance vide : celle du joueur ; stade `none` : le monde tel quel, `field` : celui que suggère le terrain Reborn en jeu, aucun s'il n'en suggère pas ; 2026-11-19) ; `ERROR_NPC_INTRO`, `ERROR_NPC_AMBIANCE`), `field` (terrain League Reborn imposé à ses combats, `""` ou null : aucun ; `ERROR_NPC_FIELD`), et
  la place (`server_fingerprint`, `dimension`, `x`, `y`, `z`, `yaw` ensemble, et `hub` : le nom du hub si la place est
  donnée dans ses coordonnées, absent ou null sinon). `404 ERROR_NPC_NOT_FOUND`, `ERROR_HUB_NOT_FOUND`. `POST
  /admin/events/npcs` accepte aussi `hub`.
- `POST /admin/events/npcs/{uuid}/team` `{ "team": "GHOST" }` ou `{ "team": "COBBLEMON", "party": [...] }` (comme une
  invitation) : l'équipe du PNJ devient une copie de celle de l'admin (6 au plus). `400 ERROR_BATTLE_EMPTY_TEAM`,
  `ERROR_BATTLE_INVALID_PARTY`.
- `DELETE /admin/events/npcs/{uuid}` → `{ "deleted": true }`.
- `POST /admin/events/{name}/open` `{ "open": bool }` → `{ "name", "open" }` ; `404 ERROR_EVENT_NOT_FOUND`.

Le combat contre un PNJ passe par le WebSocket (`BattleNpcStart`).

### 2.2 Copie miroir du serveur dédié

Notre propre serveur Minecraft (son mod `phantasmon-mirror-server`) construit les copies posées sur lui. Pas un joueur :
en-tête `X-Phantasmon-Server-Token` = `phantasmon.mirror.server-token` (`PHANTASMON_MIRROR_SERVER_TOKEN`) ; sans jeton
configuré, `404` ; jeton faux, `403 ERROR_SERVER_TOKEN`.

- `GET /server/mirror/copies?fingerprint=<empreinte>` → `[{ "hub", "dimension", "min_x", "min_z", "side" }]` : les
  ancres COPY posées sur ce serveur.
- `GET /server/mirror/{hub}`, `/server/mirror/{hub}/tile/{tx}/{tz}`, `/server/mirror/{hub}/ghosts` : comme
  `/events/mirror/...`.
- `GET /server/mirror/{hub}/feed?since=<n>` → `{ "reset", "next", "messages": [{ "type", "data" }] }` : les messages
  envoyés aux copies depuis le numéro `n` (`EventsMirrorBlocks`, `EventsMirrorTileChanged`, `EventsMirrorGhosts`,
  `EventsMirrorReset`), les 2 000 derniers par hub ; `reset: true` s'il en manque (la copie est refaite) ; `since=0` :
  seulement le numéro actuel.
- `POST /server/mirror/{hub}/ghosts` `{ "changes": [[x, y, z, state], ...] }` → `{ "changed" }` : blocs posés
  (`state`) ou cassés (`""`) à la main par un opérateur dans la copie de ce serveur, traités comme les blocs fantômes
  d'une copie solo (montrés dans la zone source et les autres copies).

### Pages de téléchargements et de la ligue

`/download` et `/league` lisent un partage public File Browser, dont l'adresse est `PHANTASMON_DOWNLOADS_SHARE_BASE`
dans le `.env` du backend (ou la propriété `phantasmon.downloads.share-base`). Sans elle, aucun fichier n'est listé,
les liens de téléchargement répondent `404` et la page de la ligue sert la copie embarquée dans le jar.
L'identifiant du partage dans cette adresse est la propriété `phantasmon.downloads.share-hash` (valeur par défaut
écrite dans `DownloadsPageController` et `LeaguePageController`) ; le changer si le partage est recréé.

Types de fichiers de `/download/latest/{kind}` (le plus récent de chaque type à la racine du partage) :

| Type | Fichier | Version affichée |
|---|---|---|
| `events` | bundle `phantasmon-<P>+events-<E>.jar` (Events avec Phantasmon imbriqué, fichier principal, depuis le 2026-12-05 ; le jar d'Events seul n'est plus envoyé) | `<P> + Events <E>` |
| `core` | Phantasmon seul, `phantasmon-client-<P>.jar` | `<P>` |
| `showtime`, `showtime-pack`, `phantasmon-pack` | `cobblemon-battle-showtime-<V>.jar` et les packs de ressources `.zip` | `<V>` |

Le type `events` garde son nom pour que les liens déjà partagés mènent au bundle.

## 3. Messages WebSocket

Reçus par le cœur et confiés au module (`EventsWsHandler`), ou envoyés par lui.

| Message | Sens | Rôle |
|---|---|---|
| `EventsMirrorTile`, `EventsMirrorBlocks` | C2S | Terrain lu sur le serveur source (tuile entière ; blocs changés) |
| `EventsMirrorSubscribe`, `EventsMirrorUnsubscribe` | C2S | Une copie suit / ne suit plus son hub |
| `EventsMirrorWatch`, `EventsMirrorUnwatch` | C2S | Un joueur de la zone source voit / ne voit plus les blocs fantômes |
| `EventsMirrorGhosts` | C2S, S2C | Blocs fantômes posés ou retirés dans une copie |
| `EventsMirrorTileChanged`, `EventsMirrorReset` | S2C | Une tuile a changé ; la copie est à refaire (redimensionnement) |
| `EventsTournamentChanged`, `EventsTournamentAnnounce` | S2C | Un tournoi a changé ; annonce dans le chat |
| `EventsNpcsChanged` | S2C | **Tous les clients connectés** : un dresseur PNJ ou un événement a changé ; le client relit `GET /events/npcs` |
| `EventsHubAmbiancesChanged` | S2C | **Tous les clients connectés** : l'ambiance d'un hub a changé ; le client relit `GET /events/hubs/ambiances` |
| `EventsTrahisonPing` | C2S | Jeu de trahison (`TrahisonWsHandler`, tous les types `EventsTrahison*`) : vérifie la liaison avec le module |
| `EventsTrahisonPong` | S2C | Réponse au Ping, au seul joueur qui l'a envoyé. Tous les messages du jeu : [`trahison/protocole.md`](trahison/protocole.md) |

`BattleNpcStart` (défier un PNJ) est un message du cœur : il demande le PNJ au module (`NpcOpponentProvider`).

## 4. Codes d'erreur propres au module

| Code | HTTP | Canal | Cas | Clé i18n |
|---|---|---|---|---|
| `ERROR_NPC_NAME`, `ERROR_NPC_SKIN`, `ERROR_NPC_AI` | 400 | REST | Nom (32 au plus), skin (pseudo Minecraft) ou IA invalides | `phantasmon_events.error.*` (Events) |
| `ERROR_EVENT_NAME` | 400 | REST | Nom d'événement invalide (minuscules, chiffres, `_`) | `phantasmon_events.error.error_event_name` |
| `ERROR_EVENT_NOT_FOUND` | 404 | REST | Événement inconnu | `phantasmon_events.error.error_event_not_found` |

Le plan du jeu de trahison a ses codes `ERROR_TRAHISON_LAYOUT_*` (`INVALID`, `CONFLICT`, `BAD_HUB` et, dans `details.errors` d'un
`INVALID`, un code par problème) : liste complète dans [`trahison/protocole.md`](trahison/protocole.md) section 5. Les salles ont
les leurs, `ERROR_TRAHISON_ROOM_*` (`INVALID`, `NOT_FOUND`, `BAD_ID`, `SCHEMATIC_MISSING`, `SCHEMATIC_INVALID` et, dans `details.errors`, un code
par problème), et les actions de salle `ERROR_TRAHISON_NO_ROOM`, `NOT_IN_ROOM`, `BAD_ACTION`, `BAD_INPUT`, `SLOT_INACTIVE`, `STEP_NOT_OPEN`,
`STEP_SOLVED`, `NOTHING_TO_PICK`, `ROOM_FINISHED` (même fichier).

Les tournois ont leurs codes `ERROR_TOURNAMENT_*` (nom, format, étape, inscription, check-in, dates dans le désordre
`ERROR_TOURNAMENT_INVALID_DATES`…), décrits par leur message dans le client Events.

Création (`POST /admin/tournaments`) prend `display_name` (2 à 48 caractères, le nom lu partout) : l'identifiant
`name` en est tiré (`TournamentService.slug`, `_2`, `_3`… s'il est pris) ; `name` seul reste accepté. La vue donne
`display_name` (l'identifiant pour un tournoi sans nom), les annonces `title`. Création et dates (`.../schedule`) prennent `registration_opens_at`,
`registration_closes_at`, `check_in_opens_at`, `check_in_closes_at` (ISO-8601) ; `schedule` prend aussi `clear`,
la liste des dates à retirer. Toutes les 15 s, `TournamentRunService.datedSteps` ouvre le check-in à sa date et, à
sa fermeture, démarre le tournoi et ouvre sa première ronde ; un démarrage impossible n'est pas retenté avant un
changement de date. La vue d'un tournoi donne aussi `check_in_opens_at`, `check_in_closes_at`, `created_at`. `ERROR_NPC_NOT_FOUND`, `ERROR_NPC_EMPTY_TEAM` et `ERROR_NPC_BUSY` restent des codes du cœur.

## 5. Base de données

### 5.1 Migrations du module

Le module backend de Phantasmon Events (`Phantasmon-Events/backend`, chargé depuis le dossier `addons/`) a ses
propres migrations : `db/events/`, historique dans `flyway_schema_history_events`, jouées juste après celles du cœur
et avant JPA. Sans le module, une base n'a aucune de ces tables. Sur une base qui les avait déjà (créées par le cœur
en V18-V19 et V22-V24), la ligne de base `0` puis les `IF NOT EXISTS` ne changent rien.

| Version | Fichier | Contenu |
|---|---|---|
| 1 | `V1__tournaments.sql` | Ancien V18 + V19 : `tournaments`, `tournament_players`, `tournament_matches` (§5.2) |
| 2 | `V2__event_npcs.sql` | Ancien V22 à V24 : `event_groups`, `event_npcs` (§5.3) |
| 3 | `V3__mirror_anchor_roles.sql` | Règles des Anchors miroirs : `uq_events_mirror_source` (une `SOURCE` par hub), `uq_events_mirror_copy` (une `COPY` par admin et par hub) |
| 4 | `V4__tournament_check_in_dates.sql` | `tournaments.check_in_opens_at`, `check_in_closes_at` (2026-11-11) : le check-in s'ouvre et le tournoi démarre à ces dates |
| 5 | `V5__tournament_display_name.sql` | `tournaments.display_name` (2026-11-12) : le nom lisible, l'identifiant en est tiré |
| 6 | `V6__trahison_games.sql` | `trahison_games` (2026-11-16) : une ligne par partie du jeu de trahison (§5.5) |
| 7 | `V7__trahison_layouts.sql` | `trahison_layouts` (2026-11-16) : les versions du plan fixe du jeu de trahison, par hub (§5.6) |
| 8 | `V8__trahison_rooms.sql` | `trahison_rooms` (2026-11-16) : la banque de salles du jeu de trahison, une ligne par salle (§5.7) |
| 9 | `V9__trahison_step_times.sql` | `trahison_step_times` (2026-11-16) : le temps mesuré de chaque étape réellement résolue (T3.6, §5.8) |
| 10 | `V10__trahison_map_notes.sql` | `trahison_map_notes` (2026-11-17) : traits et bloc-notes de la carte, une ligne par partie et par compte (T11.4, §5.9) |
| 11 | `V11__event_npc_intro_ambiance.sql` | `event_npcs.intro`, `event_npcs.ambiance` (2026-11-18) : intro et ambiance Showtime imposées aux combats du PNJ |
| 12 | `V12__event_npc_field.sql` | `event_npcs.field` (2026-11-18) : terrain League Reborn imposé aux combats du PNJ |
| 13 | `V13__event_npc_scene.sql` | `event_npcs.ambiance` passe en VARCHAR(270) (2026-11-19) : une scène `<ambiance>|<stade>` tient deux ids |
| 14 | `V14__event_hub_ambiances.sql` | `event_hub_ambiances` (2026-11-19) : l'ambiance Showtime de chaque hub (§5.10) |
| 15 | `V15__event_npc_reborn_ai.sql` | `event_npcs.ai` passe en VARCHAR(48) (2026-11-20) ; `reborn` et `reborn_tweak` deviennent les niveaux Reborn à réglages équivalents |

### 5.2 Tournois (ancien V18-V19 du cœur, V1 du module)

- `tournaments` : `uuid` PK, `name` (unique casse ignorée parmi les tournois ni terminés ni annulés,
  `uq_tournament_open_name`), `kind` (`SWISS` | `BRACKET`), `best_of` (1, 3 ou 5), `format_id`, `status`
  (`REGISTRATION`, `CHECK_IN`, `RUNNING`, `FINISHED`, `CANCELLED`), `starts_at`, `registration_opens_at`,
  `registration_closes_at`, `check_in_opens_at`, `check_in_closes_at` (V4), `display_name` (V5), `planned_rounds`, `current_round`,
  `created_by` (FK `players` `ON DELETE SET NULL`), `created_at`.
- `tournament_players` : PK (`tournament_uuid`, `player_uuid`), FK `ON DELETE CASCADE` des deux côtés, `username`,
  `checked_in`, `dropped`, `registered_at`.
- `tournament_matches` : `uuid` PK, `tournament_uuid` (FK `ON DELETE CASCADE`), `round`, `bracket` (`SWISS`,
  `WINNERS`, `LOSERS`, `FINAL`, `RESET`), `position`, `player1_uuid`, `player2_uuid` (null : exempt), `wins1`,
  `wins2`, `winner_uuid`, `status` (`PENDING`, `PLAYING`, `DONE`), `forfeit`, `wave` (V19 : vague où un admin ouvre le match d'un arbre, 0 en ronde
  suisse). Effacer un tournoi annulé ou terminé efface ses joueurs et ses matchs.

### 5.3 `event_groups` et `event_npcs` (ancien V22-V24 du cœur, V2 du module)

`event_groups` : un événement qu'un admin ouvre et ferme.

| Colonne | Type | Contraintes | Notes |
|---|---|---|---|
| `name` | VARCHAR(32) | PK | Minuscules, chiffres, `_` |
| `open` | BOOLEAN | NOT NULL, défaut `false` | Ses PNJ ne sont vus et défiés par les joueurs que s'il est ouvert (les admins les voient toujours) |
| `created_at` | TIMESTAMPTZ | NOT NULL, défaut `now()` | |

`event_npcs` : un dresseur PNJ d'un événement.

| Colonne | Type | Contraintes | Notes |
|---|---|---|---|
| `uuid` | UUID | PK | Aussi l'UUID de son entité côté client (intro, caméra) |
| `event_name` | VARCHAR(32) | NOT NULL, FK `event_groups` `ON DELETE CASCADE` | |
| `name` | VARCHAR(32) | NOT NULL | |
| `skin` | VARCHAR(16) | | Pseudo Minecraft dont il porte le skin ; null : son nom |
| `hub_uuid` | UUID | FK `hubs` `ON DELETE CASCADE`, index `event_npcs_hub` (V23) | Le hub auquel il appartient : `x`, `y`, `z`, `yaw` sont alors ses coordonnées dans le hub, et chaque client le place dans chaque zone de ce hub ; null : une place dans le monde |
| `server_fingerprint`, `dimension` | VARCHAR(128) | NOT NULL | Où il se tient (index `event_npcs_place`) |
| `x`, `y`, `z`, `yaw` | DOUBLE, REAL | NOT NULL | |
| `team` | JSONB | NOT NULL, défaut `[]` | Copie de Pokémon (même forme que les équipes d'un combat), 6 au plus |
| `ai` | VARCHAR(48) (V15 du module) | NOT NULL, défaut `normal` | `random`, `easy`, `normal`, `hard`, `veryhard`, `expert`, ou un niveau Reborn `reborn-best-…` (contrôle applicatif, `EventNpcService.validAi`) |
| `ai_debug` | BOOLEAN | NOT NULL, défaut `false` (V24) | Son IA explique chaque décision dans le chat du joueur qui l'affronte |
| `intro` | VARCHAR(130) | null (V11 du module) | Intro Showtime imposée à ses combats, le PNJ en vedette ; null : au choix du joueur |
| `ambiance` | VARCHAR(270) | null (V11, V13 du module) | Scène Showtime imposée à ses combats (`<ambiance>` ou `<ambiance>|<stade>`) ; null : au choix du joueur |
| `field` | VARCHAR(32) | null (V12 du module) | Terrain League Reborn imposé à ses combats ; null : aucun |
| `format_id` | VARCHAR(64) | NOT NULL, défaut `free` | Format de combat (inconnu : Libre) |
| `created_by` | UUID | NOT NULL | L'admin (pas de FK) |
| `updated_at` | TIMESTAMPTZ | NOT NULL | |

### 5.4 Hubs miroirs

Pas de table propre : un hub miroir est une ligne de `hubs` avec `kind = 'MIRROR'` (V25 du cœur), un carré de côté
`size_x = 2 * rayon + 1` sur toute la hauteur (`size_y = 384`) ; ses Anchors ont le rôle `SOURCE` ou `COPY`
(`uq_events_mirror_source`, `uq_events_mirror_copy`, V3 du module). Le terrain est hors base
(`hub_schematics/hub_<nom>/mirror.bin`), les blocs fantômes en mémoire. Un terrain enregistré que personne n'a
utilisé depuis 10 minutes (ni copie abonnée, ni joueur qui le regarde) quitte la mémoire et sera relu dans
`mirror.bin` à la demande (`MirrorService.unloadIfIdle`, 2026-11-26) ; un enregistrement raté le garde en mémoire.

### 5.5 `trahison_games` (V6 du module)

Une ligne par partie du jeu de trahison ([`trahison/architecture.md`](trahison/architecture.md) section 4) ; l'état
complet est en JSON, réécrit à chaque changement d'étape pour qu'un redémarrage reprenne la partie. Pas encore
utilisée par du code (étape T0 : la table seule).

| Colonne | Type | Contraintes | Notes |
|---|---|---|---|
| `id` | UUID | PK | |
| `hub` | TEXT | NOT NULL | Nom du hub miroir où se joue la partie (index partiel `trahison_games_hub` sur les parties non terminées) |
| `state` | JSONB | NOT NULL | L'objet `Game` |
| `created_at`, `updated_at` | TIMESTAMPTZ | NOT NULL, défaut `now()` | |
| `ended_at` | TIMESTAMPTZ | | Null tant que la partie n'est pas terminée |

### 5.6 `trahison_layouts` (V7 du module)

Le plan fixe du complexe ([`trahison/architecture.md`](trahison/architecture.md) section 6), une ligne par version et par
hub. L'historique est gardé (rien n'est écrasé) ; le plan d'un hub est sa plus haute version. Lu et écrit par
`LayoutService` (`JdbcTemplate`), paquet `events.trahison.layout`.

| Colonne | Type | Contraintes | Notes |
|---|---|---|---|
| `hub` | TEXT | PK (avec `version`) | Nom du hub |
| `version` | INTEGER | PK (avec `hub`) | 1, 2, 3... : +1 à chaque enregistrement ; deux écritures simultanées de la même version : la seconde échoue (`409`) |
| `draft` | BOOLEAN | NOT NULL, défaut `false` | Plan incomplet enregistré comme travail en cours |
| `data` | JSONB | NOT NULL | `zones`, `doors`, `room_slots`, `cabins`, `hiding_spots` en `snake_case`, positions en coordonnées de hub |
| `updated_by` | UUID | | L'admin qui a enregistré |
| `updated_at` | TIMESTAMPTZ | NOT NULL, défaut `now()` | |


### 5.7 `trahison_rooms` (V8 du module)

La banque de salles du jeu de trahison ([`trahison/architecture.md`](trahison/architecture.md) section 7), une ligne par salle,
gérée par `RoomCatalog` (`JdbcTemplate`), paquet `events.trahison.room`. Les blocs ne sont pas en base : fichier
`<phantasmon.hub.schematics-dir>/trahison_rooms/<id>/room.bin`.

| Colonne | Type | Contraintes | Notes |
|---|---|---|---|
| `id` | TEXT | PK | `[A-Za-z0-9_-]{1,40}` |
| `version` | INTEGER | NOT NULL | Nombre d'enregistrements de la salle |
| `data` | JSONB | NOT NULL | La définition : `name`, `author`, `difficulty`, `expected_seconds`, `slots`, `steps`, `secret` (`snake_case`) |
| `updated_by` | UUID | | L'admin qui a enregistré |
| `updated_at` | TIMESTAMPTZ | NOT NULL, défaut `now()` | |

### 5.8 `trahison_step_times` (V9 du module)

Les temps mesurés du jeu de trahison (T3.6), une ligne par étape réellement résolue par un groupe, écrite par
`telemetry.StepTimes` (paquet `events.trahison.telemetry`) quand la salle le signale ; ni un rejeu du temps libre, ni
`debug_solve`, ni l'ouverture de fin de `ROOMS` ne comptent. Les médianes (`percentile_cont(0.5)`) servent à la route admin
`GET /events/trahison/telemetry/step-times` et au temps affiché d'une salle (dès 3 mesures d'une étape).

| Colonne | Type | Contraintes | Notes |
|---|---|---|---|
| `id` | BIGSERIAL | PK | |
| `room_id` | TEXT | NOT NULL | La salle de la banque |
| `room_version` | INTEGER | NOT NULL | Sa version au moment du jeu |
| `step_id` | TEXT | NOT NULL | |
| `mechanism` | TEXT | NOT NULL | |
| `params` | JSONB | NOT NULL, défaut `{}` | Les paramètres de l'étape |
| `seconds` | INTEGER | NOT NULL | De l'ouverture de l'étape à sa résolution |
| `hints_given` | SMALLINT | NOT NULL, défaut 0 | Aides données à l'étape |
| `group_size` | SMALLINT | NOT NULL | Joueurs du groupe |
| `recorded_at` | TIMESTAMPTZ | NOT NULL, défaut `now()` | |

Index : `(room_id, step_id)` et `(mechanism)`.

### 5.9 `trahison_map_notes` (V10 du module)

| Colonne | Type | Rôle |
|---|---|---|
| `game_id` | `UUID` | Partie (clé avec `account`) |
| `account` | `UUID` | Joueur, fantôme, maître du jeu ou spectateur |
| `strokes` | `JSONB` | Traits par étage, en coordonnées du hub |
| `notes` | `TEXT` | Bloc-notes |
| `updated_at` | `TIMESTAMPTZ` | Dernière écriture |

Seul l'auteur lit et écrit sa ligne pendant la partie ; à la fin, tout le monde peut tout lire (D15).

### 5.10 `event_hub_ambiances` (V14 du module)

| Colonne | Type | Rôle |
|---|---|---|
| `hub_uuid` | `UUID` | Clé : le hub (un renommage le garde). Pas de clé étrangère : une ligne dont le hub a disparu est ignorée, puis effacée au changement suivant |
| `ambiance` | `VARCHAR(130)` | Id d'ambiance Showtime (`cobblemon_battle_showtime:holy`, `phantasmon_events:...`) ; pas de ligne : aucune |
| `updated_by` | `UUID` | L'admin qui l'a choisie |
| `updated_at` | `TIMESTAMPTZ` | Dernier changement |

Côté client (`hub/HubAmbiances`) : l'ambiance est donnée à Showtime (`ShowtimeHooks.setAreaAmbiance`) tant que le joueur se tient dans une zone du hub (source, copie ou ancre ordinaire) ; elle reste fixée à la zone, pas au joueur. Un combat la remplace le temps du combat.

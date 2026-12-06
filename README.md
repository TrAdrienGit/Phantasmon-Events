# Phantasmon Events

> Add-on client de Phantasmon (jar séparé, qui dépend de Phantasmon et de Cobblemon Battle Showtime). Commencé le
> 2026-10-29 : voir le [plan](Documentation/plan.md).

Outils pour organiser des événements communautaires Cobblemon (tournois, ligue, jeux) au-dessus de Phantasmon, sur
un serveur où l'on ne peut **installer aucun mod serveur**.

## Ce qu'il fait (état au 2026-12-06)

| Partie | Contenu | État | Doc |
|---|---|---|---|
| Hubs miroirs | Une zone d'un serveur copiée dans le monde solo de l'organisateur (blocs, deltas en direct, blocs fantômes), joueurs en avatars, vocal, combats Ghost ; onglet « Hubs Event » du gestionnaire des hubs ; une ambiance de Showtime par hub ; entrées et sorties silencieuses | Validé en jeu | [`plan.md`](Documentation/plan.md) |
| Copie sur notre serveur dédié | Mod serveur qui tient une copie du hub sur un serveur à nous | Écrit, pas encore essayé en jeu | [`plan.md`](Documentation/plan.md) |
| Dresseurs PNJ | Posés par un admin dans un événement, défiés par la roue de Cobblemon ; niveaux d'IA (dont expert et Reborn), intro, ambiance et format imposés (doubles compris depuis le 2026-11-27), éditeur à listes déroulantes, debug de l'IA | Validé en jeu ; IA Reborn à réglages validée en jeu ; doubles pas encore validés en jeu | [`plan.md`](Documentation/plan.md) |
| Tournois | Ronde suisse et double élimination, check-in, formulaire de création, annonces, pages web | Validé à deux comptes ; reste un essai grandeur nature | [`plan-tournois.md`](Documentation/plan-tournois.md) |
| Récompenses de la Ligue | Intros réservées (champion d'arène par type, Conseil 4, Maître de la Ligue) et ambiance « Arène du champion » | Validé en jeu | [`plan.md`](Documentation/plan.md) |
| League Reborn | Tous les terrains de Pokémon Reborn comme règle Showdown, graines et Roche Amplifield, une ambiance et un stade par terrain, transitions entre terrains, combats vus de loin ; terrain affiché aussi sur un serveur Cobblemon Delta (2026-12-03) | Validé en jeu | [`terrains/conception.md`](Documentation/terrains/conception.md) |
| Site public « Village 14 » | `/home`, `/tournament`, `/download` (`/d` ; bundle Phantasmon + Events sous la clé `events`, Phantasmon seul sous `core`), `/wiki` (graphes des terrains) ; `/league` masquée, avec des données d'exemple à remplacer | En ligne | [`backend-reference.md`](Documentation/backend-reference.md) |
| Jeu de trahison | Soirée à 9 joueurs : salles d'escape game, votes secrets, rôles, mort et fantômes, vocal, maître du jeu, éditeurs du plan et des salles | Code fini et déployé, **pas encore essayé en jeu** | [`trahison/README.md`](Documentation/trahison/README.md), [`trahison/reprise.md`](Documentation/trahison/reprise.md) |
| Compatibilité LeagueWay | Skin des Ghost, touches du jeu de trahison | Validé | |

Idées pas encore commencées : [`idees-events.md`](Documentation/idees-events.md).

Sans adresse de backend réglée dans Phantasmon, Events ne fait rien (commande, touches et page Tournois masquées). Dans
le menu Phantasmon, la page Tournois suit Hubs ; la page « Maître du jeu Trahison » (admins) est parmi les outils, après
Musique.

## Construire et publier

- `./gradlew build --refresh-dependencies` (JDK 25, bytecode Java 21) : `build/libs/phantasmon-events-<E>.jar`, Events
  seul. Phantasmon et Showtime doivent être dans le Maven local (`publishToMavenLocal` dans leurs dépôts).
- `./gradlew bundleJar` : `build/bundle/phantasmon-<P>+events-<E>.jar`, Events avec Phantasmon imbriqué (jar-in-jar
  de Fabric) ; ne fait pas partie de `build`.
- Module serveur : `./gradlew jar` dans `backend/` : `backend/build/libs/phantasmon-events-backend-<E>.jar`
  ([`backend-reference.md`](Documentation/backend-reference.md)).

Events n'a plus de page à lui sur Modrinth et CurseForge : le bundle est le fichier principal du projet « Phantasmon »,
Phantasmon seul le fichier additionnel. La release GitHub d'Events porte le bundle, Events seul et le module serveur.
Première release prévue : 0.2.0, pas encore faite. Détails : [`publication/`](Documentation/publication/).

## Commandes

Toutes côté client, sous `/phantasmon event`. Le reste passe par le menu de Phantasmon et les écrans d'Events.

| Commande | Qui | Effet |
|---|---|---|
| `tournament` | Tous | Ouvre la page des tournois du menu |
| `hub create <nom> <rayon>`, `anchor <hub> [copy\|source]`, `resize <hub> <delta>`, `debug <hub>`, `delete <hub>` | Admin | Hubs miroirs ([`plan.md`](Documentation/plan.md)) |
| `hub clean <hub>` | Admin | Retire les blocs fantômes posés à la main dans une copie ; les vrais blocs reviennent |
| `hub tp <joueur>` | Admin | En solo seulement : se téléporte vers l'avatar d'un joueur dans le hub |
| `npc create <événement> <nom>`, `npc move`, `npc edit`, `open <événement>`, `close <événement>`, `list` | Admin | Dresseurs PNJ ([`plan.md`](Documentation/plan.md)) |
| `trahison …` (`ping`, `spectate`, `letter`, `menu`, et pour l'admin `gm`, `whisper`, `say`, `voice`, `door`, `edit`, `room`, `export`, `exports`, `check`, `minigame`) | Tous / Admin | Jeu de trahison ([`trahison/procedure-soiree.md`](Documentation/trahison/procedure-soiree.md), guides des éditeurs) |

## Principes

- Un **hub miroir** se pose sans vérification d'espace vide et reprend le terrain réel du serveur où il est posé ;
  sens **unique** : serveur → monde solo, rien n'est jamais renvoyé vers le serveur.
- Toute la logique d'un événement vit dans le backend (état, chronos, points, portes, votes), dans le module
  `backend/` chargé par le backend Phantasmon depuis son dossier `addons/` (D-41) ; Minecraft ne sert qu'à
  l'affichage, côté client.

## Limites connues dès maintenant

- Le contenu des coffres n'est pas envoyé au client : la copie du terrain ne peut pas l'inclure.
- Sans mod serveur, tout ce que les joueurs voient d'ajouté est client (faux blocs, entités locales).

## Problèmes connus

- **Plage de dépendance à Showtime** : `fabric.mod.json` demande `cobblemon_battle_showtime >=1.7.30 <2.0.0` (Phantasmon
  en demande déjà `>=1.7.39`), sans vérification de la plus ancienne version de Showtime qui suffit aux méthodes
  appelées. La borne vers Phantasmon est `>=0.2.0 <0.3.0` depuis la 0.2.0 (2026-12-07), qui apporte `MenuSlot` et
  `isBackendSet`.

## Documentation

Dernière révision complète : 2026-12-07, sur le commit `b372f42`.

## License

Apache License 2.0 — see [`LICENSE`](./LICENSE). Free to use, modify and redistribute; forks and redistributions must keep [`NOTICE`](./NOTICE) and credit the original author.

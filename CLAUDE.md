# Phantasmon Events : contexte pour Claude

Add-on facultatif de Phantasmon (jar séparé, dépend de Phantasmon et de Showtime) : hubs miroirs, dresseurs PNJ,
tournois, ligue, League Reborn, jeu de trahison. Toute la logique d'un événement vit dans le module `backend/`, chargé
par le backend Phantasmon depuis `addons/` ; Minecraft ne fait qu'afficher.

## Fiche du projet
| Réglage | Valeur |
|---|---|
| Diffusion | GitHub public |
| Branche principale | main |
| Commit | après validation |
| Push | avec le commit |
| Déploiement | automatique (voir la famille) |
| Release | sur ordre |
| Version | `gradle.properties` |
| Langue du code et des commits | anglais |
| Langue de la documentation | français |
| Licence | Apache-2.0 |

## Commandes
- `./gradlew build --refresh-dependencies` (JDK 25) après un changement du client ou de Showtime.
- Le module serveur est construit et installé par `Phantasmon-Backend/scripts/deploy-ubuntu.sh`.
- `./gradlew bundleJar` : jar de publication (Events avec Phantasmon imbriqué), dans `build/bundle/` ; voir `Phantasmon-Client/Documentation/publication/release-checklist.md`.

## Règles propres
- Un hub miroir est à sens unique, du serveur vers le monde solo : rien n'est renvoyé au serveur.
- Dépôt public : aucun nom civil, adresse, chemin local ni secret dans les fichiers.

## Où lire la suite
| Besoin | Fichier |
|---|---|
| Plan et état | `README.md`, `Documentation/plan.md` |
| Module serveur | `Documentation/backend-reference.md` |
| Jeu de trahison | `Documentation/trahison/` (`reprise.md`, `decisions.md`, `contexte-agent.md` pour les agents) |
| Terrains | `Documentation/terrains/conception.md` |

# IA Reborn : prise en compte des terrains (portage par lots)

Demande de la propriétaire (2026-11-20) : une seule IA Reborn à réglages, `reborn-<niveau>-<hidden|open>-<first|auto>-<noterrain|terrain>`.
Le réglage `terrain` doit faire raisonner l'IA **exactement comme Pokémon Reborn** sur ses terrains (League Reborn).
Ce fichier sert de brief aux agents qui portent le code, lot par lot.

## Où sont les choses

- Code Java : `src/main/java/com/mystaria/events/ai/RebornBattleAI.java` (~7 500 lignes). C'est une traduction de
  `Battle_AI.rb` au niveau `BESTSKILL`, en combat simple. Les méthodes Java portent le nom Ruby en Javadoc
  (« Reborn's {@code xxx} »). Le score des attaques est un `switch` sur les codes de fonction (`case 0x0A -> …`), comme le
  `case move.function` de Ruby.
- Source Ruby (lecture seule) : `Scripts/Battle_AI.rb` du dossier du jeu Pokémon Reborn (12 700 lignes). Données des terrains côté
  Ruby : `Battle_Field.rb` (`moveData`, `typeFieldBoost`, `moveFieldBoost`, `fieldDefenseBoost`), `Battle_Move.rb`.
- Données des terrains côté Phantasmon : `src/main/resources/assets/phantasmon_events/league_reborn/fields.json`, une clé par
  terrain (`moves` : `mult`, `acc`, `type`, `change`… ; `types` : `mult` + `cond` ; `naturePower`, `secretPower`,
  `mimicry`, `statusMods`, `seed`). Le moteur de combat qui applique vraiment les terrains : `league_reborn/engine.js`
  (lire pour comprendre un effet, ne jamais le modifier). Charger fields.json depuis Java : voir
  `com.mystaria.events.reborn.LeagueReborn.read`, à rendre accessible au besoin (méthode package-private ou utilitaire).

## Ce qui existe déjà (ne pas refaire)

- `Options` (record) et `options.terrain()`.
- `rebornField` : le terrain en cours, lu dans les lignes `|-leaguereborn|start|…` / `|-leaguereborn|field|…`.
- `fe()` renvoie l'id du terrain (`"electerrain"`, `"burning"`…) **ou `""` quand le réglage est `noterrain` ou sans
  terrain**. `fe("a", "b")` = `@battle.FE == :A || @battle.FE == :B`. **Tout code de terrain passe par `fe()`** : ainsi,
  en `noterrain`, l'IA garde exactement son comportement actuel.
- Correspondance des ids : symbole Ruby en minuscules (`:ELECTERRAIN` → `electerrain`, `:PSYTERRAIN` → `psyterrain`,
  `:FLOWERGARDEN3` → `flowergarden3`). `@battle.ProgressiveFieldCheck(PBFields::FLOWERGARDEN, a, b)` = un des
  `flowergardenN` avec a ≤ N ≤ b. `@battle.FE == :INDOOR` = pas de terrain (`fe().isEmpty()`).
- Le terrain précédent (`@battle.field.backup`) n'est pas suivi ; s'il te le faut, ajoute-le à partir des lignes
  `-leaguereborn` (le moteur garde une pile).

## Règles

1. Ne porter que les terrains de Reborn (ceux de fields.json). Ignorer les terrains de Rejuvenation/Desolation
   (`COLOSSEUM`, `CONCERT*`, `FROZENDIMENSION`, `DIMENSIONAL`, `DEEPEARTH`, `BEWITCHED`, `HAUNTED`, `DARKNESS*`,
   `INFERNAL`, `BACKALLEY`, `CITY`, `SKY`, `CLOUDS`, `VOLCANIC`, `VOLCANICTOP`, `DANCEFLOOR`, `CORRUPTED`…) et toute
   branche `Rejuv &&` (faux dans Reborn).
2. Ignorer les combats doubles (`@battle.doublebattle` faux), les crests (`crested`), les Z-moves s'ils ne sont pas déjà
   gérés, les objets que Cobblemon n'a pas. `$game_variables[:DifficultyModes]` / `FieldFrenzy` : mode normal (le `mult`
   tel quel).
3. Traduire fidèlement, branche par branche, au bon endroit dans la méthode Java correspondante. Si la méthode Java
   manque, l'écrire (même nom Ruby en Javadoc). Une branche impossible à porter : un commentaire `// Reborn: … (not
   ported: raison)` et une ligne dans le compte rendu.
4. Ne rien changer d'autre que ce que demande le lot. Ne pas toucher à engine.js, fields.json, ni aux autres dépôts.
   Ne pas commiter, ne pas déployer.
5. Code en anglais, commentaires courts, style du fichier (tabulations, `ExpertBattleAI.id`, `B`/`Mv`).
6. Vérifier : `cd W:/GitHub/Phantasmon/Phantasmon-Events && JAVA_HOME="/c/Program Files/Microsoft/jdk-25.0.4.101-hotspot" ./gradlew compileJava -q`
   doit passer.
7. Compte rendu court (≤ 25 lignes) : nombre de branches portées, liste des non portées avec la raison, méthodes
   ajoutées. Ajouter la même chose en fin de ce fichier, section « Journal ».

## Lots

| Lot | Contenu Ruby | Java |
|-----|--------------|------|
| 1 | `pbRoughDamage` (l. 10967), `pbBetterBaseDamage` (11977), `pbTypeModNoMessages` (7874), `pbRoughAccuracy` (7514), `moveSuccessful?`, `canGroundMoveHit?`, `pbChangeMove` (type/puissance changés par le terrain), et les aides de `Battle_Field.rb` (`typeFieldBoost`, `moveFieldBoost`, `fieldDefenseBoost`) lues dans fields.json | `roughDamage`, `typeMod`, `roughAccuracy`… Le `roughDamage` Java actuel est **simplifié** (il passe par `ExpertBattleAI.rawDamage`) : le réécrire pour suivre `pbRoughDamage` pas à pas (talents, objets, météo, terrain), sans changer ce qui ne dépend pas du terrain plus que nécessaire pour la fidélité |
| 2 | `hpGainPerTurn` (7673), `totalHazardDamage`, `hazardremovalcode`, `pbStatChangingSwitch`, `getSwitchInScoresParty`, `pbAIfaster?`, `pbFormChangeUponSwitchIn`, `getFieldDisruptScore` (8220) et la partie terrain de `getAbilityDisruptScore`, `getItemScore` | méthodes correspondantes ; `getFieldDisruptScore` sera sans doute à écrire en entier |
| 3 | `getMoveScore` l. 1092 → 2323 (codes 0x00 → 0xB9), plus les aides `*code` qu'ils appellent qui testent le terrain | `moveScore` et ses `case` |
| 4 | `getMoveScore` l. 2324 → 3409 (0xBA → fin), et toutes les aides restantes l. 3410 → 7500 qui testent le terrain (`selfstatboost`, `screencode`, `hailcode`, `*terraincode`, `volcanoeruptioncode`…) | idem |

## Test en jeu

**Validé en jeu par la propriétaire ; commité le 2026-12-01.**

Déployé le 2026-11-20 (backend + V15, Events 0.1.45). À vérifier, avec « Debug IA » activé sur le PNJ :

- [x] Le menu PNJ : choisir « Reborn » fait apparaître les 4 menus ; enregistrer puis rouvrir garde les réglages.
- [x] Un ancien PNJ Reborn-Tweak s'ouvre en Reborn / Cachée / Auto Lead / Ignorés.
- [x] First Lead : le PNJ envoie son premier Pokémon. Auto Lead : il choisit selon ton équipe.
- [x] Ouverte : dès le 1er tour, le debug montre tes vraies attaques (pas d'« Attaque <Type> » inventée).
- [x] Terrains pris en compte, sur un terrain marqué (ex. Feu, Eau, Herbu) : le debug montre des scores qui changent
      avec le terrain (attaque boostée préférée, attaque annulée à 0).
- [x] Aucune ligne rouge « choix refusé » ni « Reborn AI failed » dans le chat ou les logs.

## Journal

### Lot 1 (2026-11-20) : dégâts, précision, efficacité

Fait dans `RebornBattleAI.java` (+ `LeagueReborn.fieldData(id)`, accesseur public sur fields.json). Compilation OK.

Méthodes réécrites : `roughDamage` (suit `pbRoughDamage` pas à pas : forme réelle du coup, efficacité, puissance de base par code de fonction, attaque/défense avec talents/objets/météo/terrain, formule, boosts de terrain, météo, jet 0.85 IA / 1.0 adversaire, STAB, objets finaux, critique, clone), `typeMod` (suit `pbTypeModNoMessages` : talents qui absorbent, types secondaires de terrain, `typeModifier`), `roughAccuracy` (suit `pbRoughAccuracy`).
Méthodes ajoutées : `betterBaseDamage`, `changeMove`, `moveSuccessful`, `isPriorityMove`, `canGroundMoveHit`, `moveType` (`pbType`), `typeModifier` (`pbTypeModifier` + `irregularTypeMods`), `fieldAddedType` (`fieldTypeChange`), `moveFieldBoost`, `typeFieldBoost`, `fieldDefenseBoost`, `critRate`, `fieldCondition` (les `cond` du moteur), aides météo (`isSun`…), `B.airborne/species`, `Mv.copy`. Suivi ajouté : gravité, Water/Mud Sport, dernier coup (`previousMove`).
Terrains portés (tous via `fe()`) : toutes les données `moves`/`types`/`acc` de fields.json, plus les branches Ruby de bigtop, chess (coups d'échecs), electerrain, watersurface/underwater, cave, mountain/snowymountain, mirror, glitch, holy, fairytale, forest/flowergarden, inverse, rocky, burning, corrosive*, wasteland, murkwatersurface, desert/ashenbeach, icy, factory, shortcircuit, misty, rainbow, dragonsden, starlight/newworld, psyterrain, darkcrystalcavern, crystalcavern.
Non portés : roll aléatoire de Short-Circuit / Crystal Cavern / type aléatoire de Rainbow (aléatoire) ; pièces d'échecs (Reine/Cavalier, pas de suivi) ; compteurs de terrain et terrain précédent (`counterAbove1` vrai seulement si le coup ajoute 2, `backupIsWater` faux) ; stats « spéciales » de Glitch ; Aegislash (forme lame) ; Stakeout, Metronome (objet), Retaliate, Stomping Tantrum, Return/Frustration (bonheur) ; Cloud Nine/Air Lock sur la météo ; branches Rejuv/crests/doubles. Hors terrain, `bodypress` et les immunités Ballon/Lévitation magnétique gardent leur comportement d'avant.
Changements hors terrain assumés (fidélité Ruby) : les coups à dégâts fixes (Dragon Rage, Contre, Fin de partie… codes 0x6A-0x73) ont maintenant des dégâts ; type des talents -ate/Normalize, Weather Ball/Terrain Pulse/Nature Power (Nature Power : seulement avec le réglage `terrain`) ; Substitute et écrans suivent Ruby (plus d'exception Infiltrator/Brickbreak sur les écrans).

### Lot 2 (2026-11-20) : soins/dégâts par tour, hasards, entrée en jeu, score de terrain

Fait dans `RebornBattleAI.java`, tout via `fe()` (ou `options.terrain()` pour l'entrée en jeu). Compilation OK.

Portés :
- `hpGain` (`hpGainPerTurn`) : dégâts passifs Burning / Underwater / Murkwater (type du terrain ÷ 8, doublés selon talents, Tar Shot), Corrosive et Desert (Peau Sèche, Peau Herbe, Feuille Garde, Rideau Fleur), Corrosive Mist (Anneau Hydro), Swamp/Corrosive (Racines), sommeil en Swamp, Vampigraine en Wasteland (+0,125), Malédiction annulée en Holy ; soins Anneau Hydro (×2 Misty/Swamp/Water/Underwater, 0 en Corrosive Mist), Racines (×2 Forest/Flower Garden, ×2 de plus aux niveaux 4-5, 0 en Swamp/Corrosive), Peau Sèche (Corrosive poison, Misty, Swamp, Water, Underwater), Corps Gel (Icy, Snowy Mountain), Soin Poison (Corrosive, Wasteland), Grassy (terrain d'herbe de Reborn), Rainbow (endormi), Forest/Short-Circuit/Water/Underwater (Sapsipper, Volt Absorb, Water Absorb).
- `hazardDamage` (`totalHazardDamage`) : entrée Corrosive (poison ×2), graines Icy (Spikes) et Cave (Stealth Rock). Les branches `skill > BESTSKILL` (Crystal Cavern, Rocky, Cave pour Stealth Rock) sont mortes au niveau BESTSKILL : non portées. La structure garde le comportement `noterrain` (Spikes / Stealth Rock inchangés).
- `hazardRemoval` (`hazardremovalcode`) : Inverse (efficacité de Stealth Rock inversée), Rocky/Cave (+3 / +2).
- `priority` (utilisé par `faster` = `pbAIfaster?`) : Gale Wings en Mountain/Snowy Mountain sous vents forts, Grassy Glide en Grassy.
- `statChangingSwitch` (nouveau, `pbStatChangingSwitch`, seulement avec le réglage terrain) : Toile Gluante (−2 en Forest), graine du terrain (`seed` de fields.json), Intrepid Sword/Dauntless Shield (Fairy Tale), Prism Power, Stance Change et talents Fairy Tale, Illuminate (Starlight), Water Compaction (Misty), Mirror (évasion/précision), Forewarn/Anticipation (Psy Terrain), Mimicry (type du terrain).
- `switchInScores` (`getSwitchInScoresParty`) : appel de `statChangingSwitch`, rôle FIELDSETTER avec `canChangeFE?` (Underwater/New World/même terrain) + Conversion/Conversion 2 → Glitch, Retournement → Inverse, Mist → Misty (seulement avec le réglage terrain), Perish Body annulé en Holy.
- `fieldDisrupt` (nouveau, `getFieldDisruptScore`, écrit en entier, 34 terrains) + `accuracyWeatherAbilityActive`, `hasAny`, `partyHasAny` ; pas encore appelé (Lot 3, `getMoveScore`). Le terrain précédent n'est pas utilisé par cette méthode : pas de suivi ajouté.

Non portés : `pbFormChangeUponSwitchIn` (les formes ne sont pas modélisées : Castform, Cherrim, Darmanitan, Wishiwashi, Minior), partie terrain de `getAbilityDisruptScore` et de `getItemScore` (seules branches : Dimensional et Colosseum, absents de Reborn), compteurs de terrain (`field.counter == 1` en Misty / Water Surface / Underwater : +1,8 / +1,3 non portés), Lunar Dance en New World, effets de piégeage (Fire Spin, Sand Tomb… : pas de suivi), Dig/Dive pour Burning, branches `skill > BESTSKILL`, pièces d'échecs (Roi prioritaire), branches Rejuv/crests/doubles.
Écarts assumés : condition Ruby de l'Anneau Hydro en Corrosive Mist (`… || !neutralizinggas`, toujours vraie) : seule la partie voulue est portée ; Peau Sèche sous la pluie garde le 0,125 existant ; `hpGainPerTurn` Ruby est appelé sans argument dans `getSwitchInScoresParty` (soins de l'actif) alors que Java l'applique au remplaçant (inchangé).

### Lot 3 (2026-11-20) : `getMoveScore` l. 1092 → 2323 (0x00 → 0xB9)

Fait dans `RebornBattleAI.java`, tout via `fe()` (ou `options.terrain()` pour les cas qui n'existaient pas du tout). Compilation OK.

Portés :
- Partie générale de `moveScore` : `pbChangeMove` en tête (Weather Ball / Terrain Pulse / Nature Power) et type via `moveType` (`pbType`) ; coup Sol qui ne touche pas (sauf Cave, sauf Mille Flèches) ; `moveFieldBoost == 0` / `typeFieldBoost == 0` → 0 ; Psy Terrain (terrain Reborn) bloque la priorité, Mirror Armor en Starlight ; Danseur ×0,1 en Big Top ; Perish Body annulé en Holy ; Aegislash (Fairy Tale) ; Fairy Aura en Fairy Tale (coup contre cible semi-invulnérable) ; **changement de terrain par le coup** : `fieldChangeOf` (`fields.json` `moves[id].change` + `changeCond`) puis `score *= sqrt(fieldDisrupt(actuel) / fieldDisrupt(nouveau))`.
- Codes 0x00 (Icy Tectonic Rage, Mirror, Flower Garden Cut/X-Scissor), 0x01 (Splash en Water Surface), 0x05 (Sludge Wave, Smog, Poison Gas), 0x0A (Scald/Steam Eruption en Icy), 0x0E (Glitch), 0x13 (Signal Beam, Sweet Kiss), 0x1C → 0x36 et 0x3A (tableaux de stats par terrain, Mirror/Rainbow/Ashen Beach/Psy Terrain/Grassy/Big Top/Dragon's Den/Forest/Flower Garden/Factory/Rocky/Crystal Cavern/Chess/Glitch/Fairy Tale/Corrosive…), 0x42, 0x44 (Bulldoze Icy/Cave), 0x46, 0x47, 0x48, 0x4B, 0x4F, 0x50/0x51 (Motor Drive en Electric Terrain, Steam Engine en eau), 0x54 (New World), 0x55 (Psy Terrain, Ashen Beach), 0x56 (Mist : `getFieldDisruptScore` + facteurs de types), 0x5B (Mountain / Snowy Mountain), 0x5E/0x5F (Conversion → Glitch), 0x60 (Camouflage = `mimicry`), 0x70 (Fissure Icy, Fairy Aura), 0x71-73 (Mirror Coat en Mirror), 0x75 (Surf), 0x76 (Séisme), 0x78, 0x8B, 0x95 (Magnitude), 0x9D/0x9E (Mud/Water Sport : codes de base ajoutés, seulement avec le réglage terrain), 0xA2/0xA3 (Mirror), 0xA4 (Secret Power, `secretPower`, seulement avec le réglage terrain), 0xA5 (False Surrender en Chess), 0xA6 (Mind Reader), 0xA8 (Miracle Eye), 0xAB (Gale Wings en Mountain), 0xAE (Mirror Move en Mirror), 0xB5/0xB6 (Metronome en Glitch).
- Aides complétées (parties terrain) : `flinch()` (Rocky ×1,1 ; `field.duration > 0` et score de terrain > 1 → ×1,3 ; la durée restante est maintenant suivie : `rebornTurns`), `protect()` (`field.duration`), `tailwind()` / `oppstatrestorecode` / `hazecode` (via `speedGrowing`), `secretcode`, `nevermisscode` (Fairy Aura), `ohkode` (Fairy Aura) ; ajoutés : `fieldChangeOf`, `fieldRatio`, `mirrorNeverMiss`, `icyShake`, `glitchChange`, `fieldMimicry`, `arr`.

Non portés : branches `backup == WATERSURFACE` d'Icy (le terrain précédent n'est pas suivi : on prend toujours la branche « sinon », ×1,2 / ×0,8 selon les réserves) ; `field.counter` (Cave ×0,3, Sludge Wave ×0 en eau, `counterAbove1` jamais vrai) ; Wide Guard (0xAC reste à 0 comme avant : sa base n'est pas portée, les multiplicateurs de terrain aussi) ; pièces d'échecs (Pion), Sleep Powder en Flower Garden 5 et Petal Blizzard (doubles) ; `lockoncode` (Fairy Aura : non porté) ; Colosseum/Concert/Crowd/City/Deep Earth/Haunted/Back Alley/Dance Floor/Volcanic(Top)/Sky/Swamp (Rejuv) et amplifieldrock ignorés ; `volcanoeruptioncode` sans objet.
Laissé au Lot 4 (cités par le brief) : `selfstatboost`, `selfstatdrop`, `oppstatdrop`, `screencode`, `hailcode`, `*terraincode`, `poisoncode`/`burncode` (seules branches : Chess/Colosseum, non portées), `typechangecode`, `snatchcode`, `protectcode` (partie `duration` faite).
Écarts assumés : Mud/Water Sport, Secret Power et Splash n'étaient pas notés avant ; ils ne le sont toujours pas en `noterrain`. `moveScore` applique maintenant `changeMove`/`moveType` dans tous les réglages (fidélité Ruby, comme le Lot 1 pour les dégâts). Les tests de talents de Reborn en 0x76/0x95 Cave (`!= A || != B`, toujours vrai) sont reproduits tels quels.

### Lot 4 (2026-11-20) : `getMoveScore` l. 2324 → 3409 (0xBA → fin) et aides l. 3410 → 7500

Fait dans `RebornBattleAI.java`, tout via `fe()` (ou `options.terrain()` pour ce qui n'existait pas du tout). Compilation OK. En `noterrain`, comportement inchangé.

Portés (≈ 95 branches) :
- Codes de `moveScore` : 0xC2 (Meteor Assault/Starlight), 0xC4 (Underwater/New World/Rainbow, Dark Crystal Cavern), 0xC9/0xCC (Cave), 0xCB (Water Surface/Underwater, Murkwater), 0xCE (Cave), 0xCF (Fire Spin, Sand Tomb, Infestation, Thunder Cage, Snap Trap), 0xD0 (Whirlpool : Ashen Beach, eau, Murkwater), 0xD2 (Superheated, Petal Dance, Outrage/Thrash et type du terrain), 0xD3 (Icy), 0xD5/0xD8/0x16C (Heal Order, Moonlight, Shore Up, Water Compaction), 0xD7, 0xDA/0xDB (Aqua Ring/Ingrain), 0xE0 (Explosion), 0xE3/0xE4, 0xE8, 0xFF-0x102 (météo : Rainbow par la pluie/soleil, Flower Garden, Starlight, Burning, Mountain…), 0x103-0x105 (Spikes, Toxic Spikes, Stealth Rock : eau, Wasteland, Corrosive, Cave/Rocky/Crystal Cavern), 0x10B/0x506 (fantôme adverse), 0x10D (Holy), 0x10F (Rainbow), 0x118 (New World), 0x119, 0x11A (Telekinésie, version Reborn, seulement avec le réglage terrain), 0x11F, 0x138, 0x13B, 0x13E, 0x13F, 0x141 (Wasteland, Forest), 0x142 (Topsy-Turvy → Inverse), 0x143, 0x149 (Crafty Shield, seulement avec le réglage terrain), 0x15B (Mirror), 0x175, 0x17B (Chess), 0x17C, 0x183 (Big Top), 0x187, 0x207/0x501/0x505, 0x306 (Steel Roller, seulement avec le réglage terrain), 0x308.
- Aides : `selfBoost` (Psy Terrain compte l'Attaque, Motor Drive/Steam Engine via `speedGrowing`), `selfDrop` (Glitch : `specialDefenceHigher` ajouté), `screen` (Aurora Veil sur les terrains givrés, Mirror), `hyperBeam` (Glitch), `recoil` (Wild Charge/Electric), `encore` (Big Top), `weatherMove` (New World/Underwater), `sun`/`rain`/`sand`/`hail` (terrains qui comptent comme la roche météo, Superheated), `serene` (Rainbow), `focusPunch` (Electric), `wonderRoom`, `electricTerrain`/`grassyTerrain`/`psychicTerrain`/`mistyTerrain` (branche non-Rejuv : `canChangeFE?` + `fieldDisrupt` ; Misty garde le test à l'envers de Reborn), `statChangingSwitch` (Magma Armor/Dragon's Den), `hpGain` (Comatose/Electric), Fairy Aura sur les coups en deux tours et Évasion (`noGuardLike`).
- `fieldDisrupt` branché : 0xFF/0x100 (pluie/soleil pour faire un Rainbow), 0x306, les quatre `*terraincode`.
- Méthodes ajoutées : `canChangeFE`, `starlightNoShade`, `noGuardLike`, `specialDefenceHigher`.

Non portés (dans le périmètre du lot) : 0xC3 Weasel Slash (absent du Java, seul le terrain d'herbe de Rejuv) ; Infestation sur Flower Garden (branche morte en Ruby : `FE == ProgressiveFieldCheck(...)` compare à un booléen) ; 0xCD Phantom Force (Java sans temps de charge) ; Pledges 0x106-108 (doubles) ; Floral Healing 0x162, Flower Shield, Rototiller, Aromatic Mist (doubles, 0 en simple) ; Wide Guard 0xAC ; Future Sight dans `protect` (pas de compteur) ; Shelly (x4 sous la pluie, dresseur précis) ; pièces d'échecs (Pion dans poison/burn/petrify, Roi dans Sucker Punch/ordre) ; Z-moves 0x800-0x805 ; `Rejuv &&` ignorés ; `pussydeathcode` Factory Steel Beam équivaut au test général déjà porté ; `lastMoveUsed` de Crafty Shield remplacé par `previousMove`.
Balayage final (`grep "FE\b|ProgressiveFieldCheck" Battle_AI.rb`, lignes qui nomment un terrain de Reborn, ~455 au total, script de comparaison par fonction/code) : **il reste ≈ 56 lignes sans équivalent Java**, dont 15 mortes en Reborn (Rejuv, `skill > BESTSKILL`, Weasel Slash/Grassy, Infestation) et ≈ 41 réellement non portées : pièces d'échecs (9), doubles (≈ 17 : Pledges, Wide Guard, Flower Shield, Rototiller, Aromatic Mist, Floral Healing, Sleep Powder), Z-moves (3), Aegislash (3), changements de forme à l'entrée (4), Future Sight en `protect` (1), piégeage Magma Storm/Thunder Cage (2), Aftermath/Corrosive Mist et Mirror Armor/Starlight dans le choix de remplaçant (2). Le reste du balayage est couvert par les lots 1-3.

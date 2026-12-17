<p align="center">
  <img src="docs/vitrine/logo.png" width="200" alt="Logo de Filon">
</p>

<h1 align="center">Filon : le vein miner 100 % côté client</h1>

<p align="center"><b>Casse un bloc, le reste du filon se mine tout seul, même sur un serveur vanilla sans aucun mod.</b></p>

[English](README.md) · **Français**

Filon est un vein miner pour Minecraft (Fabric) qui vit **entièrement côté client**. FTB Ultimine et
ses cousins demandent au serveur de casser tout le filon d'un coup, ce qui exige le mod côté serveur.
Filon casse les blocs **un par un, à la vitesse normale**, avec exactement les paquets que tu
enverrais en les minant toi-même. Il marche sur un serveur vanilla qui n'a aucun mod, et un vrai
serveur Paper accepte chacun de ses blocs (c'est testé, voir [Tests](#tests)).

<p align="center">
  <img src="docs/demo.gif" width="720" alt="On vise un filon de diamants : il est entouré de bleu ; on casse un bloc : le reste est miné bloc par bloc, le bloc en cours en ambre">
</p>

<sub>Une vraie capture du jeu, enregistrée par le test automatique en jeu : un client avec Filon qui mine sur un serveur dédié qui n'a pas le mod.</sub>

## Ce qu'il fait

- **Minage en filon** : tiens la touche, casse un bloc, le reste du filon suit, le plus proche d'abord.
- **Formes** : molette, touche tenue, pour passer à un tunnel, un couloir 1 × 2, un escalier qui
  descend ou qui monte, un carré (tunnel et carré de 1 × 1 à 9 × 9), ou un arbre. Un tunnel contourne
  les coffres au lieu de les casser, et le gravier qui y retombe est miné aussi.
- **File d'attente** : pendant qu'un filon est miné, clique sur d'autres blocs : chacun (avec son
  filon, ou son tunnel…) rejoint la file au lieu d'arrêter Filon. Un clic droit sur un bloc de la file
  l'en retire. Tu désignes, Filon mine.
- **Sûr** : ne libère jamais la lave ni l'eau, s'arrête quand l'inventaire est plein au lieu de
  laisser les minerais par terre, ne casse jamais le bloc sous tes pieds, ni les coffres et autres
  conteneurs.
- **Récolte** : clic droit sur une plante mûre, touche tenue : le champ mûr est cueilli puis
  replanté avec les graines de ta barre d'outils.
- **Contour** : le filon visé est entouré dans le monde avant de le casser, puis les blocs qui
  restent pendant le minage. Un bloc caché reste caché.
- **Réglages** : `/filon` en jeu, un écran de réglages (YetAnotherConfigLib ou Cloth Config, depuis Mod
  Menu, `/filon config` ou une touche au choix), ou
  `config/filon.json`, relu dès que tu l'enregistres.
- **Statistiques** : `/filon stats`, et un journal de chaque session dans `config/filon/sessions.jsonl`.
- En français, anglais, allemand et espagnol.


| Tunnel 3 × 3 à moitié creusé : le reste est entouré, le bloc en cours en ambre | Arbre : les bûches au-dessus de la coupe, pas la souche |
|---|---|
| ![Un tunnel 3 × 3 en train d'être creusé](docs/screenshots/tunnel.png) | ![Le mode arbre entoure les bûches au-dessus de la coupe](docs/screenshots/tree.png) |
| **Récolte : le champ mûr, autour de la jeune pousse** | **Écran de réglages (Mod Menu + YetAnotherConfigLib)** |
| ![Aperçu d'une récolte de 14 plantes mûres](docs/screenshots/harvest.png) | ![L'écran de réglages](docs/screenshots/settings.png) |

<sub>Toutes les captures viennent du test automatique en jeu.</sub>

## Installation

1. Installe [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 ou plus récent pour ta version
   de Minecraft (ou choisis un profil Fabric dans ton lanceur).
2. Mets [Fabric API](https://modrinth.com/mod/fabric-api) pour cette version dans ton dossier `mods`.
3. Télécharge le jar de Filon pour ta version depuis la
   [dernière release](https://github.com/PIWI10/filon/releases/latest) et mets-le aussi dans `mods`.
4. Facultatif, pour l'écran de réglages : [YetAnotherConfigLib](https://modrinth.com/mod/yacl) ou
   [Cloth Config](https://modrinth.com/mod/cloth-config) (Lunar Client a déjà Cloth Config), et
   [Mod Menu](https://modrinth.com/mod/modmenu) pour son bouton. Tout marche aussi sans eux.

| Minecraft | Jar à télécharger |
|---|---|
| 26.4 | `filon-<version>+mc26.4.jar` |
| 26.3 | `filon-<version>+mc26.3.jar` |
| 26.2 | `filon-<version>+mc26.2.jar` |
| 26.1.2 | `filon-<version>+mc26.1.2.jar` |

Rien à installer sur le serveur. Filon a besoin de Java 25, la version sur laquelle Minecraft 26
tourne déjà.

## Utilisation

### Filons

1. Tiens **²** (la touche sous Échap ; c'est **`** sur un clavier QWERTY, la même touche que FTB Ultimine).
2. Casse un bloc normalement (clic gauche).
3. Le reste du filon (les blocs identiques qui se touchent, coins compris) est miné tout seul, le
   plus proche d'abord. Tu peux lâcher les deux touches.

- Tant que la touche est tenue, le filon visé est entouré et la barre d'action donne sa taille.
- Un minerai et sa version deepslate comptent comme un seul filon.
- Seuls les blocs à portée de bras (4,5 blocs) sont minés. Approche-toi et le filon continue. Au bout
  de 3 s sans rien à portée, il s'arrête.
- **Un clic gauche pendant un filon** (sur un autre bloc, un autre filon, un mur…) : il est **ajouté à
  la file**, entouré, et Filon le mine ensuite, le plus proche d'abord. Tu peux avancer, éclairer et
  repérer les filons suivants pendant qu'il mine. Le serveur ne laisse un joueur casser qu'un bloc à la
  fois : Filon et tes propres clics ne peuvent pas casser au même moment, et comme ça ils ne se
  disputent jamais la pioche. Les blocs qui contiennent quelque chose (coffres…) ne sont jamais
  ajoutés. `/filon queue off` remet l'ancien comportement : un clic gauche arrête le filon.
- **Clic droit sur un bloc de la file** (entouré) pour l'en retirer ; accroupi, tout son groupe (les
  blocs identiques de la file qui le touchent) en sort.
- **Pour arrêter** : un nouvel appui sur la touche Filon.
- Il s'arrête aussi quand tu changes d'outil, quand l'outil n'a plus que 2 de durabilité, ou quand tu
  as trop faim (si tu as fixé une limite). Il se met en pause quand un menu est ouvert ou que tu manges.
- Il ne casse jamais le bloc sur lequel tu te tiens, ni un bloc qui retient de la **lave ou de l'eau**
  (sur ses côtés ou par-dessus) : pas d'inondation, pas de lave qui te coule dessus. `/filon fluids off`
  pour l'autoriser.
- Il s'arrête quand ton **inventaire est plein** (plus aucune case libre), au lieu de laisser les
  objets par terre. `/filon full off` pour continuer quand même.
- Quand plus rien n'est à portée, une **flèche** montre le bloc de la file le plus proche : approche-toi
  et il continue (au bout de 3 s sans t'approcher, il s'arrête).
- Aucun filon ne démarre si l'outil en main ne fait pas tomber le bloc (un minerai à la main, par
  exemple) : rien n'est gâché.
- Tu préfères appuyer une fois plutôt que tenir ? `/filon mode toggle` fait de la touche un interrupteur.
- La touche se change dans Options → Commandes → Touches → Filon.

### Formes

Tiens la touche Filon et **fais tourner la molette** : la forme change (pas la case de la barre
d'outils), et la barre d'action dit laquelle. `/filon shape <nom>` fait pareil.

| Forme | Ce que mine un coup |
|---|---|
| `vein` | les blocs identiques qui se touchent (par défaut) |
| `tunnel` | 3 × 3 (ou la taille réglée par `/filon size`), qui s'enfonce dans la face frappée (vers le bas si tu frappes le dessus) |
| `corridor` | 1 de large × 2 de haut, à ta hauteur |
| `stairs_down` / `stairs_up` | un escalier d'un bloc de large, trois de haut, dans la direction où tu regardes |
| `square` | une seule couche de 3 × 3 (ou la taille réglée par `/filon size`) |
| `tree` | les bûches de la même essence, à hauteur de la coupe ou au-dessus, à 6 blocs au plus : la souche et une maison en rondins à côté restent |

Les formes ne cassent jamais l'air, les liquides, les blocs incassables, ni les blocs qui contiennent
quelque chose (coffres, fourneaux, panneaux…). La liste de blocs et la règle de l'outil adapté
s'appliquent aussi. Le gravier ou le sable qui retombe dans un tunnel creusé est miné aussi. L'arbre est abattu aussi loin que porte ton bras : un tronc très haut demande une
seconde coupe plus haut.

### Récolte

Tiens la touche Filon et fais un **clic droit sur une plante mûre** (blé, carottes, pommes de terre,
betteraves, verrues du Nether…). Les plantes mûres de la même espèce autour sont cueillies une à une
(environ cinq par seconde, cueillette et semis alternent), et chacune est replantée avec une graine de
ta main secondaire, de ta main principale ou de ta barre d'outils (la case revient ensuite). Les
jeunes pousses restent. Une plante n'est cueillie que si la terre dessous est aussi à portée : chaque
plante cueillie est donc replantée. `/filon replant off` cueille sans replanter.

## Commandes

Chaque réglage se change en jeu avec `/filon`. C'est une commande client : elle marche sur n'importe
quel serveur et rien ne lui est envoyé.

| Commande | Effet |
|---|---|
| `/filon` | Affiche les réglages |
| `/filon help` | Liste les commandes |
| `/filon config` | Ouvre l'écran de réglages (demande YetAnotherConfigLib ou Cloth Config). Une touche peut le faire aussi : Options → Commandes → Touches → Filon → Ouvrir les réglages |
| `/filon shape <forme>` | `vein`, `tunnel`, `corridor`, `stairs_down`, `stairs_up`, `square`, `tree` |
| `/filon max <1-1024>` | Taille maximale d'un filon ou d'une forme, premier bloc compris (64 par défaut) |
| `/filon mode hold\|toggle` | Tenir la touche, ou un appui pour activer et un pour désactiver |
| `/filon tool on\|off` | Ne démarrer qu'avec un outil qui fait tomber le bloc (activé par défaut) |
| `/filon diagonals on\|off` | Suivre les arêtes et les coins, ou les faces seulement (activé par défaut) |
| `/filon floor on\|off` | Ne jamais casser le bloc sous tes pieds (activé par défaut) |
| `/filon variants on\|off` | Un minerai et sa version deepslate forment un seul filon (activé par défaut) |
| `/filon preview on\|off` | Afficher la taille du filon visé (activé par défaut) |
| `/filon highlight on\|off` | Entourer le filon dans le monde (activé par défaut) |
| `/filon color <#RRVVBB>` | Couleur du contour (`#4FD8FF` par défaut) |
| `/filon replant on\|off` | Replanter après une récolte (activé par défaut) |
| `/filon size <1-9>` | Côté du tunnel et du carré (impair ; 3 par défaut) |
| `/filon fluids on\|off` | Ne jamais casser un bloc qui retient lave ou eau (activé par défaut) |
| `/filon full on\|off` | S'arrêter quand l'inventaire est plein (activé par défaut) |
| `/filon autotool on\|off` | Prendre dans la barre l'outil qui casse le mieux chaque bloc (**désactivé** par défaut : beaucoup de serveurs interdisent l'« auto-tool ») |
| `/filon stats` · `/filon stats reset` | Ce que Filon a miné depuis le lancement du jeu (sessions, blocs, blocs les plus minés) |
| `/filon queue on\|off` | Un clic gauche pendant un filon met le bloc dans la file, ou arrête le filon (par défaut : la file) |
| `/filon margin <n>` | S'arrêter quand l'outil n'a plus que cette durabilité (2 par défaut, 0 = jusqu'à la casse) |
| `/filon food <0-20>` | S'arrêter quand la faim descend à cette valeur (0 par défaut = jamais) |
| `/filon list off\|allow\|deny` | Ignorer la liste de blocs, ne miner que ses blocs, ou jamais ses blocs |
| `/filon add [bloc\|#tag]` | Ajoute un bloc ou un tag à la liste. Sans argument : le bloc visé |
| `/filon remove <bloc\|#tag>` · `/filon clear` | Retire une entrée, ou vide la liste |
| `/filon reload` · `/filon reset` | Relit le fichier, ou revient aux réglages par défaut |

Deux exemples :

```
/filon list allow            seuls les blocs de la liste forment des filons…
/filon add #minecraft:logs   …et la liste, c'est : toutes les bûches
```

```
/filon list deny         tous les blocs forment des filons, sauf…
/filon add               …le bloc visé (la pierre, par exemple)
```

## Réglages

`config/filon.json` est créé au premier lancement et réécrit par les commandes et l'écran de
réglages. Tu peux aussi le modifier pendant que le jeu tourne : il est relu dès que tu l'enregistres.
S'il n'est pas un JSON valide, Filon le dit dans le tchat et garde les réglages précédents.

```json
{
  "maxBlocks": 64,
  "mode": "hold",
  "shape": "vein",
  "replant": true,
  "queueOnClick": true,
  "size": 3,
  "protectFluids": true,
  "stopWhenFull": true,
  "autoTool": false,
  "durabilityMargin": 2,
  "protectFloor": true,
  "requireCorrectTool": true,
  "diagonals": true,
  "oreVariants": true,
  "minFood": 0,
  "preview": true,
  "highlight": true,
  "color": "#4FD8FF",
  "listMode": "off",
  "blocks": []
}
```

| Clé | Valeurs | Sens |
|---|---|---|
| `maxBlocks` | 1 à 1024 | Taille maximale d'un filon ou d'une forme, premier bloc compris |
| `mode` | `hold`, `toggle` | Comment la touche arme le minage |
| `shape` | `vein`, `tunnel`, `corridor`, `stairs_down`, `stairs_up`, `square`, `tree` | Ce que mine un coup |
| `replant` | `true`, `false` | Replanter après une récolte |
| `size` | 1, 3, 5, 7, 9 | Côté du tunnel et du carré |
| `protectFluids` | `true`, `false` | Ne jamais casser un bloc qui retient lave ou eau |
| `stopWhenFull` | `true`, `false` | S'arrêter quand l'inventaire n'a plus de case libre |
| `autoTool` | `true`, `false` | Prendre le meilleur outil de la barre pour chaque bloc (souvent interdit sur les serveurs) |
| `queueOnClick` | `true`, `false` | Un clic gauche pendant un filon met le bloc dans la file (`false` : il arrête le filon) |
| `durabilityMargin` | 0 ou plus | Durabilité laissée à l'outil quand le filon s'arrête |
| `protectFloor` | `true`, `false` | Ne jamais casser le bloc sous tes pieds |
| `requireCorrectTool` | `true`, `false` | Pas de filon (ni de bloc d'une forme) si le bloc ne tomberait pas |
| `diagonals` | `true`, `false` | 26 voisins (faces, arêtes, coins) ou les 6 faces |
| `oreVariants` | `true`, `false` | Minerai et minerai deepslate forment le même filon |
| `minFood` | 0 à 20 | Niveau de faim où le filon s'arrête (0 = jamais) |
| `preview` | `true`, `false` | Taille du filon dans la barre d'action, touche armée |
| `highlight` | `true`, `false` | Contour dans le monde |
| `color` | `#RRVVBB` | Couleur du contour (le bloc en cours est toujours ambre) |
| `listMode` | `off`, `allow`, `deny` | Rôle de `blocks` |
| `blocks` | identifiants et tags | `"minecraft:stone"`, `"#minecraft:logs"`… |

Un fichier écrit par Filon 1.0 (`maxBlocs`, `margeDurabilite`, `protegerSol`) est encore lu et passe
aux nouveaux noms.

## Compatibilité

| Minecraft | Fabric API | Tests unitaires | En jeu, serveur vanilla | En jeu, Paper | Écran de réglages |
|---|---|---|---|---|---|
| 26.4 | 0.169.3+26.4 | 78 réussis | 11 scènes réussies | 5 scènes, 0 bloc refusé | s'ouvre (YACL, Cloth Config) |
| 26.3 | 0.169.0+26.3 | 78 réussis | 11 scènes réussies | 5 scènes, 0 bloc refusé | s'ouvre (YACL, Cloth Config) |
| 26.2 | 0.161.1+26.2 | 78 réussis | 11 scènes réussies | 5 scènes, 0 bloc refusé | s'ouvre (YACL, Cloth Config) |
| 26.1.2 | 0.155.4+26.1.2 | 78 réussis | 11 scènes réussies | 5 scènes, 0 bloc refusé | s'ouvre (YACL, Cloth Config) |

- **Côté client seulement.** Le serveur ne voit que des paquets de minage ordinaires ; les tests en jeu
  le vérifient contre un serveur dédié vanilla sans le mod et contre Paper.
- La seule dépendance obligatoire est Fabric API. Mod Menu, YetAnotherConfigLib et Cloth Config sont facultatifs.
- Pas que les minerais : un filon, c'est « le même bloc, qui se touche » (bûches, gravier…). Les
  minerais nommés `x_ore` / `deepslate_x_ore` sont regroupés comme ceux du jeu, ceux des mods compris.
- Une nouvelle version de Minecraft, c'est un fichier dans `versions/` et, quand le code du jeu a
  changé, une petite classe dans `src/compat/`.

## Est-ce autorisé ?

Pour le serveur, Filon ressemble à un joueur qui mine bien : rien n'est instantané, les paquets et les
temps de cassage sont ceux du jeu. Il envoie les paquets d'un clic gauche sur un bloc, et pour une
récolte ceux d'un clic droit sur la terre labourée et du choix d'une case de la barre d'outils (le
même changement de case a lieu avec `/filon autotool on`, désactivé par défaut parce que beaucoup de
serveurs interdisent l'« auto-tool »). La molette, la file, le contour et les commandes ne quittent
jamais ton ordinateur. La recherche ne lit que les
blocs que ton client connaît déjà : sur un serveur avec un anti-xray, les minerais cachés ne sont pas
envoyés au client, donc Filon ne les voit pas non plus.

Certains serveurs interdisent quand même ce genre d'automatisation. Lis le règlement ou demande au
staff avant de l'utiliser.

## Fonctionnement technique

En bref :

- Le filon ou la forme est planifié par `ShapePlanner`, de la géométrie pure nourrie par deux
  prédicats (« même bloc », « minable »), donc testée sans monde.
- Chaque bloc est cassé par les appels normaux du client (`startDestroyBlock` /
  `continueDestroyBlock`) : paquets du jeu et vrai temps de cassage. Filon ne fabrique jamais de paquet.
- `Minecraft.continueAttack` appelle `stopDestroyBlock()` à chaque tick dès que le clic gauche est
  relâché. Un mixin en tête de cette méthode passe la main à Filon pendant un filon ; un autre, en tête
  de `startAttack`, change un nouveau clic en bloc ajouté à la file. Un dernier mixin prend la molette
  quand la touche Filon est tenue.
- Le contour passe par les « gizmos » du jeu, le même appel sur toutes les versions ; seuls les plis
  du volume sont tracés, pas le quadrillage de chaque bloc.
- Les quelques appels qui changent d'une version de Minecraft à l'autre sont dans `src/compat/mc<version>/`.

**La version longue, avec schémas (en anglais) : [docs/HOW-IT-WORKS.md](docs/HOW-IT-WORKS.md).**

```
src/main/java/fr/piwi/filon/
  FilonClient.java       point d'entrée : touche, événements, aperçu, molette, surveillance du fichier
  VeinSession.java       un filon, une forme ou une récolte en cours, tick par tick
  ShapePlanner.java      les formes, en géométrie pure (testée)
  MiningShape.java       la liste des formes
  VeinSearch.java        parcours en largeur, sans monde Minecraft (testé)
  VeinFinder.java        applique les réglages et les règles de sécurité au monde
  VeinOutline.java       le contour d'un groupe de blocs (testé)
  VeinHighlight.java     le dessine avec les gizmos du jeu
  BlockFilter.java       la liste autoriser / interdire (identifiants et tags)
  FilonCommands.java     /filon
  FilonConfig.java       les réglages · ConfigStore.java : le fichier, le rechargement à chaud
  mixin/                 startAttack et continueAttack (file, minage), la molette
  screen/                l'écran de réglages facultatif (YACL ou Cloth Config) et son entrée Mod Menu
src/compat/mc<version>/  ce qui change d'une version de Minecraft à l'autre
src/test/                tests unitaires et aléatoires · src/jmh/ : mesures de vitesse
src/gametest/            les tests en jeu (serveur dédié, Paper)
versions/<mc>.properties une fiche par version de Minecraft prise en charge
```

## Compiler

Il faut le JDK 25 (par exemple `mise install java@temurin-25`).

```sh
./gradlew build              # version par défaut (voir gradle.properties)
./gradlew build -Pmc=26.4    # une autre version prise en charge
./build-all.sh               # un jar par version prise en charge
```

Les jars sont écrits dans `build/libs/filon-<version>+mc<minecraft>.jar`.

## Tests

```sh
./gradlew test                                  # tests unitaires et aléatoires
./gradlew runClientGameTest -Pmc=26.4           # test en jeu contre un serveur dédié
./gradlew runClientGameTest -Pmc=26.4 -PwithScreens   # … avec l'écran de réglages (YACL)
./gradlew runClientGameTest -Pmc=26.4 -PwithCloth     # … avec l'écran de réglages (Cloth Config)
scripts/ingame.sh 26.1.2 26.4                   # pareil dans un sway sans écran, aucune fenêtre sur ton bureau
scripts/paper.sh 26.4                           # le test en jeu contre un vrai serveur Paper
./gradlew test runClientGameTest jacocoAllReport   # couverture des deux, fusionnée
./gradlew pitest                                # tests de mutation de la logique pure
./gradlew jmh                                   # mesures de vitesse
```

**Tests unitaires et aléatoires** (78 tests). La recherche, les formes, le contour, le fichier
de réglages, les règles de blocs, les commandes et les quatre fichiers de traduction. En plus
d'exemples calculés à la main, **17 800 mondes tirés au hasard** (graine fixe) vérifient des
propriétés contre des versions naïves indépendantes (le contour contre un balayage de chaque segment
de la grille, la recherche contre un calcul de distances par point fixe). Un cas qui échoue est réduit
bloc par bloc jusqu'au plus petit contre-exemple avant d'être affiché.

**Tests de mutation** (PIT). La couverture dit quelles lignes tournent ; elle ne dit pas si un test
remarquerait un bug à cet endroit. PIT modifie le code exprès, un petit changement à la fois (un `<`
devient `<=`, un `+` un `-`, une valeur rendue est remplacée…), et relance les tests contre chaque
version. Sur la logique pure (recherche, contour, formes, réglages, entrées de blocs) : **221
mutations sur 231 sont attrapées, solidité des tests 97 %**. Les 10 restantes sont des changements
sans effet (l'ordre de tri des arêtes du contour, la taille initiale d'une table, un retour anticipé
qui rend déjà une liste vide…) ou des lignes qu'aucun test n'atteint.

**Test en jeu.** Un vrai client Minecraft se connecte à un serveur dédié **sans le mod** et joue ces
scènes avec touches, souris et molette simulées. Chaque vérification est faite **sur le serveur** :

1. mode maintenu : les blocs à portée sont minés, ceux hors de portée, un charbon voisin et un
   minerai isolé restent, le temps de cassage est le normal, et la flèche montre un bloc hors de portée ;
2. commandes `/filon`, mode bascule, un bloc exclu par identifiant et un par tag ;
3. pas de filon sans l'outil adapté, puis un filon à la main une fois le réglage coupé ;
4. `config/filon.json` modifié en jeu est relu et limite le filon ;
5. un filon en diagonale avec un minerai deepslate dans un mur de pierre (il enregistre aussi
   l'animation ci-dessus) ;
6. le contour est vérifié **sur les pixels d'une capture**, allumé puis éteint ;
7. la molette (même par quarts de cran, comme un pavé tactile) passe au tunnel sans changer de case ;
   le tunnel 3 × 3 est creusé, un coffre sur son
   chemin et les parois restent ;
8. mode arbre : les bûches au-dessus de la coupe tombent, la souche et les feuilles restent ;
9. récolte sur un champ de 9 × 9, plus grand que la portée du bras : chaque plante dont la terre est à
   portée est cueillie et replantée, les autres restent mûres, la jeune pousse aussi, la houe revient en main.

10. file d'attente : pendant un filon de fer, un clic sur un filon d'or ajoute ses 3 blocs à la file,
    un clic sur un coffre est refusé, tout sauf le coffre est cassé côté serveur ; avec
    `/filon queue off`, le clic arrête le filon ;
11. sécurité et confort : un minerai qui retient de la lave reste (la lave aussi), l'inventaire plein
    arrête Filon avant le bloc suivant, un clic droit retire un bloc de la file, le gravier retombé
    dans un tunnel est miné, `/filon size 5` donne un carré de 5 × 5, et avec `autotool` un carré de
    terre et de pierre est creusé à la pelle et à la pioche tour à tour, la pelle revenant en main.

Avec `-PwithScreens` (YetAnotherConfigLib) ou `-PwithCloth` (Cloth Config, comme dans Lunar), plus Mod
Menu, une scène de plus ouvre l'écran de réglages par `/filon config` et depuis Mod Menu ; avec Cloth
Config, elle enregistre aussi depuis l'écran et vérifie que les réglages affichés sont mis en service.

**Contre Paper.** `scripts/paper.sh` télécharge Paper (somme de contrôle vérifiée), le lance, et joue
un filon, un tunnel, une récolte et un second filon ajouté à la file, le choix automatique de l'outil et du gravier qui retombe dans un tunnel contre lui. Le test pilote Paper par RCON et lui demande, bloc par
bloc, ce que contient chaque position (`execute if block …`). Paper vérifie de son côté la distance et
le temps de cassage de chaque bloc ; il n'en a refusé aucun.

**Couverture** : 87,6 % des lignes, 78,0 % des branches (tests unitaires et test en jeu lancé avec chaque écran de réglages, YetAnotherConfigLib et Cloth Config, fusionnés : JaCoCo tourne aussi dans le jeu ; sans bibliothèque d'écran, le chiffre est plus bas, puisque ces classes n'y sont pas chargées).

**Vitesse** (JMH, un seul fil, Intel Core Ultra 9 290HX) :

| | 64 blocs | 256 blocs | 1024 blocs |
|---|---|---|---|
| Recherche du filon (en largeur) | 16 µs | 86 µs | 0,43 ms |
| Contour du filon | 34 µs | 0,28 ms | 1,28 ms |
| Plan d'un tunnel | 0,6 µs | 2,1 µs | 6,7 µs |

Un tick de jeu dure 50 ms. Pendant que tu vises, la recherche est refaite quand le bloc visé change
(et toutes les demi-secondes) ; le contour n'est reconstruit que quand les blocs changent. Coder les positions dans des `long` rangés dans des
tables de primitives (fastutil, livré avec le jeu) a rendu le contour de 18 à 43 % plus rapide ; les
tests aléatoires garantissent que le résultat n'a pas changé.

Sur GitHub Actions, chaque push compile et teste chaque version prise en charge. Avant chaque release,
le test en jeu tourne sur chaque version contre le serveur vanilla, contre Paper et avec l'écran de
réglages (dans un compositeur Wayland sans écran, rendu logiciel) ; les jars ne sont publiés que si
tout passe.

## Licence

[CC0 1.0](LICENSE) : domaine public, fais-en ce que tu veux.

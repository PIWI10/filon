<p align="center">
  <img src="docs/vitrine/logo.png" width="200" alt="Logo de Filon">
</p>

<h1 align="center">Filon : le vein miner 100 % côté client</h1>

<p align="center"><b>Casse un bloc, le reste du filon se mine tout seul, même sur un serveur vanilla sans aucun mod.</b></p>

[English](README.md) · **Français**

Filon est un vein miner pour Minecraft (Fabric) qui vit **entièrement côté client**. FTB Ultimine et
ses cousins demandent au serveur de casser tout le filon d'un coup, ce qui exige le mod côté serveur.
Filon casse les blocs **un par un, à la vitesse normale**, avec exactement les paquets que tu
enverrais en les minant toi-même. Il marche sur un serveur vanilla qui n'a aucun mod.

| 1. Vise : la barre d'action donne la taille du filon | 2. Casse un bloc : le reste suit, bloc par bloc | 3. Terminé : 7 diamants pour un clic |
|---|---|---|
| ![Aperçu d'un filon de 7 diamants](docs/screenshots/preview.png) | ![Le filon en train d'être miné](docs/screenshots/mining.png) | ![Le filon est miné](docs/screenshots/done.png) |

<sub>Les trois captures viennent du test automatique en jeu : un vrai client qui mine sur un serveur dédié qui n'a pas le mod.</sub>

## Installation

1. Installe [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 ou plus récent pour ta version
   de Minecraft (ou choisis un profil Fabric dans ton lanceur).
2. Mets [Fabric API](https://modrinth.com/mod/fabric-api) pour cette version dans ton dossier `mods`.
3. Télécharge le jar de Filon pour ta version depuis la
   [dernière release](https://github.com/PIWI10/filon/releases/latest) et mets-le aussi dans `mods`.

| Minecraft | Jar à télécharger |
|---|---|
| 26.4 | `filon-<version>+mc26.4.jar` |
| 26.3 | `filon-<version>+mc26.3.jar` |
| 26.2 | `filon-<version>+mc26.2.jar` |
| 26.1.2 | `filon-<version>+mc26.1.2.jar` |

Rien à installer sur le serveur. Filon a besoin de Java 25, la version sur laquelle Minecraft 26
tourne déjà.

## Utilisation

1. Maintiens **²** (sous Échap ; c'est ` en QWERTY, la même touche que FTB Ultimine).
2. Casse un bloc normalement (clic gauche).
3. Le reste du filon (blocs identiques qui se touchent, y compris par les coins) est miné tout seul,
   le plus proche d'abord. Tu peux relâcher les deux touches.

- Tant que la touche est tenue, la barre d'action indique combien de blocs compte le filon visé.
- Un minerai et sa version deepslate comptent comme le même filon.
- Seuls les blocs à portée de bras (4,5 blocs) sont minés. Si tu t'approches, la suite reprend.
  Après 3 s sans aucun bloc à portée, le filon s'arrête.
- **Arrêter** : un nouveau clic gauche, ou rappuyer sur la touche Filon.
- Le filon s'arrête aussi si tu changes d'outil ou si l'outil n'a plus que 2 de durabilité.
- Il se met en pause quand un menu est ouvert ou que tu manges.
- Il ne casse jamais le bloc sur lequel tu te tiens.
- Aucun filon ne démarre si l'outil en main ne fait pas tomber le bloc (un minerai à la main, par
  exemple) : rien n'est gâché.
- Tu préfères un appui à une touche tenue ? `/filon mode toggle` en fait un interrupteur.
- La touche se change dans Options → Commandes → Touches → Filon.

## Commandes

Tous les réglages se changent en jeu avec `/filon`. C'est une commande client : elle marche sur
n'importe quel serveur et rien ne lui est envoyé.

| Commande | Effet |
|---|---|
| `/filon` | Affiche les réglages |
| `/filon help` | Liste les commandes |
| `/filon max <1-1024>` | Taille maximale d'un filon, premier bloc compris (64 par défaut) |
| `/filon mode hold\|toggle` | Maintenir la touche, ou un appui pour activer et un pour désactiver |
| `/filon tool on\|off` | Ne démarre qu'avec un outil qui fait tomber le bloc (activé par défaut) |
| `/filon diagonals on\|off` | Suit les arêtes et les coins, ou les faces seulement (activé par défaut) |
| `/filon floor on\|off` | Ne casse jamais le bloc sur lequel tu te tiens (activé par défaut) |
| `/filon variants on\|off` | Un minerai et sa version deepslate forment un seul filon (activé par défaut) |
| `/filon preview on\|off` | Affiche la taille du filon visé (activé par défaut) |
| `/filon margin <n>` | S'arrête quand il reste cette durabilité à l'outil (2 par défaut, 0 = jusqu'à la casse) |
| `/filon food <0-20>` | S'arrête quand la barre de faim descend à cette valeur (0 par défaut = jamais) |
| `/filon list off\|allow\|deny` | Ignore la liste de blocs, ne mine que ses blocs, ou ne mine jamais ses blocs |
| `/filon add [bloc\|#tag]` | Ajoute un bloc ou un tag à la liste. Sans argument : le bloc que tu vises |
| `/filon remove <bloc\|#tag>` · `/filon clear` | Retire une entrée, ou vide la liste |
| `/filon reload` · `/filon reset` | Relit le fichier, ou revient aux réglages par défaut |

Deux exemples :

```
/filon list allow        seuls les blocs de la liste forment des filons…
/filon add #minecraft:logs   …et la liste, c'est : toutes les bûches
```

```
/filon list deny         tous les blocs forment des filons, sauf…
/filon add               …le bloc que tu vises (la pierre, par exemple)
```

## Réglages

`config/filon.json` est créé au premier lancement et réécrit par les commandes. Tu peux aussi le
modifier pendant que le jeu tourne : il est relu dès que tu l'enregistres. Si le fichier n'est pas du
JSON valide, Filon le dit dans le tchat et garde les réglages précédents.

```json
{
  "maxBlocks": 64,
  "mode": "hold",
  "durabilityMargin": 2,
  "protectFloor": true,
  "requireCorrectTool": true,
  "diagonals": true,
  "oreVariants": true,
  "minFood": 0,
  "preview": true,
  "listMode": "off",
  "blocks": []
}
```

| Clé | Valeurs | Sens |
|---|---|---|
| `maxBlocks` | 1 à 1024 | Taille maximale d'un filon, premier bloc compris |
| `mode` | `hold`, `toggle` | Comment la touche arme le minage en filon |
| `durabilityMargin` | 0 ou plus | Durabilité qui reste à l'outil quand le filon s'arrête |
| `protectFloor` | `true`, `false` | Ne jamais casser le bloc sous tes pieds |
| `requireCorrectTool` | `true`, `false` | Pas de filon si le bloc ne tomberait pas |
| `diagonals` | `true`, `false` | 26 voisins (faces, arêtes, coins) ou les 6 faces |
| `oreVariants` | `true`, `false` | Minerai et minerai deepslate dans le même filon |
| `minFood` | 0 à 20 | Niveau de faim auquel le filon s'arrête (0 = jamais) |
| `preview` | `true`, `false` | Taille du filon dans la barre d'action quand la touche est armée |
| `listMode` | `off`, `allow`, `deny` | Rôle de `blocks` |
| `blocks` | identifiants et tags | `"minecraft:stone"`, `"#minecraft:logs"`… |

Un fichier écrit par Filon 1.0 (`maxBlocs`, `margeDurabilite`, `protegerSol`) est toujours lu, puis
converti aux nouveaux noms.

## Compatibilité

| Minecraft | Compilé avec Fabric API | Tests unitaires | Test en jeu |
|---|---|---|---|
| 26.4 | 0.169.3+26.4 | 36 réussis | 5 scènes réussies |
| 26.3 | 0.169.0+26.3 | 36 réussis | 5 scènes réussies |
| 26.2 | 0.161.1+26.2 | 36 réussis | 5 scènes réussies |
| 26.1.2 | 0.155.4+26.1.2 | 36 réussis | 5 scènes réussies |

- **Client seulement.** Vérifié par le test en jeu contre un serveur dédié vanilla sans le mod : le
  serveur ne voit que des paquets de minage ordinaires.
- La seule dépendance est Fabric API. C'est un mod Fabric classique : un jar dans `mods`.
- Pas limité aux minerais : un filon, c'est « le même bloc, qui se touche » (bûches, gravier…). Les
  minerais nommés `x_ore` / `deepslate_x_ore` sont regroupés comme ceux du jeu de base.
- Une nouvelle version de Minecraft, c'est une fiche dans `versions/` et, quand le code du jeu a
  changé, une petite classe dans `src/compat/`.

## Est-ce autorisé ?

Pour le serveur, Filon ressemble à un joueur qui mine bien : rien d'instantané, les paquets et les
temps de cassage sont ceux du jeu. Certains serveurs interdisent quand même ce genre
d'automatisation. Lis le règlement ou demande au staff avant de l'utiliser.

## Fonctionnement technique

- Le filon est trouvé par un parcours en largeur depuis le bloc cassé (26 voisins, ou 6 sans les
  diagonales), limité à `maxBlocks`. Pendant le minage, le bloc à portée le plus proche passe
  toujours en premier.
- Chaque bloc est cassé par les appels normaux du client (`startDestroyBlock` /
  `continueDestroyBlock`), donc avec les paquets vanilla et le vrai temps de cassage. Filon n'envoie
  jamais de paquet à lui.
- Point clé : `Minecraft.continueAttack` appelle `stopDestroyBlock()` à chaque tick dès que le clic
  gauche est relâché. Un mixin en tête de cette méthode donne la main à Filon pendant un filon.
  C'est le seul mixin.
- Les réglages sont de simples données (`FilonConfig`), remplacées d'un coup : un filon en cours
  garde les réglages avec lesquels il a démarré.
- Les quelques appels qui changent d'une version de Minecraft à l'autre sont dans
  `src/compat/mc<version>/` (la 26.2 a déplacé l'écran ouvert vers `mc.gui.screen()` ; la 26.3 a
  remplacé le mouvement du bras et ajouté `ServerboundPunchPacket`). Tout le reste est commun.

```
src/main/java/fr/piwi/filon/
  FilonClient.java     point d'entrée : touche, événement de cassage, aperçu, surveillance du fichier
  VeinSession.java     un filon en cours, tick par tick
  VeinSearch.java      parcours en largeur, sans le monde de Minecraft (testé à part)
  VeinFinder.java      applique les réglages au monde
  BlockFilter.java     la liste d'autorisation ou d'exclusion (identifiants et tags)
  FilonCommands.java   /filon
  FilonConfig.java     les réglages · ConfigStore.java : le fichier, rechargement à chaud
  mixin/MinecraftMixin.java
src/compat/mc<version>/   ce qui change d'une version de Minecraft à l'autre
src/test/                 tests unitaires · src/gametest/ : le test en jeu
versions/<mc>.properties  une fiche par version de Minecraft prise en charge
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
./gradlew test                          # tests unitaires : recherche, réglages, rechargement, règles de blocs
./gradlew runClientGameTest -Pmc=26.4   # test en jeu
```

Le test en jeu lance un vrai client Minecraft, le connecte à un serveur dédié **sans le mod**, joue
cinq scènes avec un clavier et une souris simulés, et vérifie **côté serveur** ce qui a été cassé :

1. mode maintenu : les blocs à portée sont minés ; les blocs hors de portée, un charbon voisin et
   un minerai isolé restent ; le temps de cassage est le temps normal ;
2. commandes `/filon`, mode bascule, un bloc exclu par son identifiant et un autre par un tag ;
3. pas de filon sans l'outil adapté, puis un filon à la main une fois le réglage coupé ;
4. `config/filon.json` modifié en cours de partie est relu et limite le filon ;
5. un filon en diagonale avec un minerai deepslate dans un mur de pierre (c'est aussi lui qui prend
   les captures ci-dessus).

Il ouvre une fenêtre de jeu pendant environ une minute et demie. Pour ne pas la voir sur ton
bureau, lance-le dans un compositeur Wayland sans écran, comme le fait
[`ingame.yml`](.github/workflows/ingame.yml).

Sur GitHub Actions, chaque push compile et teste chaque version prise en charge. Un tag `v*` joue
en plus le test en jeu sur chaque version (rendu logiciel, sans carte graphique), et ne publie les
jars dans une release qu'ensuite.

## Licence

[CC0 1.0](LICENSE) : domaine public, fais-en ce que tu veux.

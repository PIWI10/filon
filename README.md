<!-- vitrine:debut -->
<p align="center">
  <img src="docs/vitrine/logo.png" width="200" alt="Filon logo">
</p>

<h1 align="center">Filon: the vein miner that lives on the client</h1>

<p align="center"><b>Break one block and the rest of the vein mines itself, even on a vanilla server with no mods.</b></p>

<p align="center">
  Blocks break one by one, at normal speed, with the same packets you would send by mining them yourself.<br>
  Minecraft 26.1.2 to 26.4, Fabric. One code base, four jars, tested in game before every release.
</p>

<p align="center">
  <img src="docs/vitrine/badge-1.png" height="24" alt="Minecraft: 26.1.2 to 26.4">
  <img src="docs/vitrine/badge-2.png" height="24" alt="Fabric: client side">
  <img src="docs/vitrine/badge-3.png" height="24" alt="server: no mod needed">
  <img src="docs/vitrine/badge-4.png" height="24" alt="license: CC0 1.0">
</p>

<p align="center">
  <a href="#install">Install</a> ·
  <a href="#how-to-use">How to use</a> ·
  <a href="#commands">Commands</a> ·
  <a href="#settings">Settings</a> ·
  <a href="#compatibility">Compatibility</a> ·
  <a href="#is-it-allowed">Is it allowed?</a>
</p>

<p align="center">
  <a href="#install"><img src="docs/vitrine/bouton-1.png" height="36" alt="Install"></a>
  <a href="#commands"><img src="docs/vitrine/bouton-2.png" height="36" alt="Commands"></a>
</p>
<!-- vitrine:fin -->

**English** · [Français](README.fr.md)

Filon is a vein miner for Minecraft (Fabric) that lives **entirely on the client**. FTB Ultimine and
its cousins ask the server to break the whole vein at once, so the server needs the mod too. Filon
breaks the blocks **one by one, at normal speed**, with exactly the packets you would send by mining
them yourself. It works on a vanilla server that has no mod at all, and a real Paper server accepts
every block of it (that is tested, see [Tests](#tests)).

<p align="center">
  <img src="docs/demo.gif" width="720" alt="Aim at a diamond vein: it is outlined in blue; break one block: the rest is mined block by block, the block being broken in amber">
</p>

<sub>A real game capture, recorded by the automated in-game test: a client with Filon mining against a dedicated server that does not have the mod.</sub>

## What it does

- **Vein mining**: hold the key, break one block, the rest of the vein follows, nearest first.
- **Shapes**: scroll with the key held to switch to a tunnel, a 1 × 2 corridor, stairs going down or
  up, a square (tunnel and square from 1 × 1 to 9 × 9), or a tree. A tunnel goes around chests
  instead of breaking them, and gravel that falls into it is mined too.
- **Queue**: while a vein is being mined, left-click other blocks: each one (with its vein, or its
  tunnel…) joins the queue instead of stopping Filon. Right-click a queued block to take it out.
  You point, Filon mines.
- **Safe**: never lets lava or water out, stops when the inventory is full instead of dropping the
  ores on the ground, never breaks the block you stand on, nor chests and other containers.
- **Harvest**: right-click a ripe crop with the key held: the ripe field is picked and replanted with
  the seeds in your hotbar.
- **Outline**: the vein you aim at is outlined in the world before you break it, then the blocks
  left while it is being mined. Hidden blocks stay hidden.
- **Settings**: `/filon` in game, a settings screen (YetAnotherConfigLib or Cloth Config, from Mod Menu,
  `/filon config` or a key of your choice), or
  `config/filon.json`, reloaded as soon as you save it.
- **Statistics**: `/filon stats`, and a journal of every session in `config/filon/sessions.jsonl`.
- English, French, German and Spanish.


| Tunnel 3 × 3, half dug: the rest is outlined, the block being broken is amber | Tree: the logs above the cut, not the stump |
|---|---|
| ![A 3 × 3 tunnel being dug](docs/screenshots/tunnel.png) | ![Tree mode outlines the logs above the cut](docs/screenshots/tree.png) |
| **Harvest: the ripe field, around the young crop** | **Settings screen (Mod Menu + YetAnotherConfigLib)** |
| ![Harvest preview of 14 ripe crops](docs/screenshots/harvest.png) | ![The settings screen](docs/screenshots/settings.png) |

<sub>All captures come from the automated in-game test.</sub>

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer for your Minecraft
   version (or pick a Fabric profile in your launcher).
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for that version in your `mods` folder.
3. Download the Filon jar for your version from the
   [latest release](https://github.com/PIWI10/filon/releases/latest) and put it in `mods` too.
4. Optional, for the settings screen: [YetAnotherConfigLib](https://modrinth.com/mod/yacl) or
   [Cloth Config](https://modrinth.com/mod/cloth-config) (Lunar Client already has Cloth Config), and
   [Mod Menu](https://modrinth.com/mod/modmenu) for its button. Everything also works without them.

| Minecraft | Jar to download |
|---|---|
| 26.4 | `filon-<version>+mc26.4.jar` |
| 26.3 | `filon-<version>+mc26.3.jar` |
| 26.2 | `filon-<version>+mc26.2.jar` |
| 26.1.2 | `filon-<version>+mc26.1.2.jar` |

Nothing to install on the server. Filon needs Java 25, the version Minecraft 26 already runs on.

## How to use

### Veins

1. Hold **`** (the key under Esc; it is **²** on a French keyboard, the same key as FTB Ultimine).
2. Break a block as usual (left click).
3. The rest of the vein (identical blocks that touch, corners included) is mined on its own, nearest
   block first. You can let go of both keys.

- While the key is held, the vein you aim at is outlined and the action bar gives its size.
- An ore and its deepslate version count as one vein.
- Only blocks within arm's reach (4.5 blocks) are mined. Walk closer and the vein carries on. After
  3 s with nothing in reach, it ends.
- **Left-click during a vein** (on another block, another vein, a wall…): it is **added to the queue**,
  outlined, and Filon mines it after, nearest first. You can walk, light the way and pick the next
  veins while it mines. The server only lets a player break one block at a time, so Filon and your
  own clicks cannot break blocks at the same moment: this way they never fight over the pickaxe.
  Blocks that hold something (chests…) are never queued. `/filon queue off` brings back the old
  behaviour: a left click stops the vein.
- **Right-click a queued block** (outlined) to take it out of the queue; crouch to take out its
  whole group (the identical queued blocks it touches).
- **To stop**: press the Filon key again.
- It also stops when you switch tools, when the tool has only 2 durability left, or when you get too
  hungry (if you set a limit). It pauses while a menu is open or while you eat.
- It never breaks the block you are standing on, nor a block that holds back **lava or water** (on its
  sides or above it): no flood, no lava pouring on you. `/filon fluids off` to allow it.
- It stops when your **inventory is full** (no free slot), instead of leaving the drops on the
  ground. `/filon full off` to go on anyway.
- When nothing left is within reach, an **arrow** points to the nearest queued block: walk closer
  and it carries on (after 3 s without moving closer, it ends).
- No vein starts when the tool in your hand would not make the block drop (an ore mined by hand,
  for instance), so nothing is wasted.
- Rather press once than hold? `/filon mode toggle` turns the key into an on/off switch.
- The key is changed in Options → Controls → Key Binds → Filon.

### Shapes

Hold the Filon key and **scroll**: the shape changes (the hotbar does not), and the action bar says
which one. `/filon shape <name>` does the same.

| Shape | What one break mines |
|---|---|
| `vein` | the identical blocks that touch (default) |
| `tunnel` | 3 × 3 (or the size set with `/filon size`), going into the face you hit (down if you hit the top) |
| `corridor` | 1 wide × 2 high, at your height |
| `stairs_down` / `stairs_up` | a staircase one block wide, three blocks high, in the direction you look |
| `square` | one 3 × 3 layer (or the size set with `/filon size`) |
| `tree` | the logs of the same kind, at the height of the cut or above, up to 6 blocks from it: the stump and a log house next to it stay |

Shapes never break air, liquids, unbreakable blocks, or blocks that hold something (chests,
furnaces, signs…). The block list and the correct-tool rule apply to them too. Gravel or sand that
falls into a dug tunnel is mined as well. The tree is felled
as far as your reach goes: a very tall trunk needs a second cut higher up.

### Harvest

Hold the Filon key and **right-click a ripe crop** (wheat, carrots, potatoes, beetroots, nether wart…).
The ripe crops of the same kind around it are picked one by one (about five a second, picking and
replanting take turns), and each one is replanted with
a seed from your off hand, your main hand or your hotbar (the slot comes back afterwards). Young
crops are left to grow. A crop is only picked when the soil under it is in reach too, so every picked
crop gets replanted. `/filon replant off` picks without replanting.

## Commands

Every setting can be changed in game with `/filon`. It is a client command: it works on any server
and nothing is sent to it.

| Command | What it does |
|---|---|
| `/filon` | Show the current settings |
| `/filon help` | List the commands |
| `/filon config` | Open the settings screen (needs YetAnotherConfigLib or Cloth Config). A key can do it too: Options → Controls → Key Binds → Filon → Open the settings |
| `/filon shape <shape>` | `vein`, `tunnel`, `corridor`, `stairs_down`, `stairs_up`, `square`, `tree` |
| `/filon max <1-1024>` | Biggest vein or shape, first block included (default 64) |
| `/filon mode hold\|toggle` | Hold the key, or press once to turn on and once to turn off |
| `/filon tool on\|off` | Only start with a tool that makes the block drop (default on) |
| `/filon diagonals on\|off` | Follow edges and corners, or faces only (default on) |
| `/filon floor on\|off` | Never break the block you stand on (default on) |
| `/filon variants on\|off` | An ore and its deepslate version are one vein (default on) |
| `/filon preview on\|off` | Show the size of the vein you aim at (default on) |
| `/filon highlight on\|off` | Outline the vein in the world (default on) |
| `/filon color <#RRGGBB>` | Colour of the outline (default `#4FD8FF`) |
| `/filon replant on\|off` | Replant after a harvest (default on) |
| `/filon queue on\|off` | A left click during a vein queues the block, or stops the vein (default on: queue) |
| `/filon size <1-9>` | Side of the tunnel and of the square (odd; default 3) |
| `/filon fluids on\|off` | Never break a block that holds back lava or water (default on) |
| `/filon full on\|off` | Stop when the inventory is full (default on) |
| `/filon autotool on\|off` | Take the hotbar tool that breaks each block best (default **off**: many servers forbid "auto-tool") |
| `/filon stats` · `/filon stats reset` | What Filon mined since the game started (sessions, blocks, top blocks) |
| `/filon margin <n>` | Stop when the tool has this much durability left (default 2, 0 = until it breaks) |
| `/filon food <0-20>` | Stop when the hunger bar drops to this value (default 0 = never) |
| `/filon list off\|allow\|deny` | Ignore the block list, mine only its blocks, or never mine its blocks |
| `/filon add [block\|#tag]` | Add a block or a tag to the list. Without argument: the block you are looking at |
| `/filon remove <block\|#tag>` · `/filon clear` | Remove one entry, or empty the list |
| `/filon reload` · `/filon reset` | Read the file again, or go back to the default settings |

Two examples:

```
/filon list allow        only the blocks of the list form veins…
/filon add #minecraft:logs   …and the list is: every log
```

```
/filon list deny         every block forms veins, except…
/filon add               …the block you are looking at (stone, say)
```

## Settings

`config/filon.json` is created on first launch and rewritten by the commands and the settings
screen. You can also edit it while the game runs: it is read again as soon as you save it. If the
file is not valid JSON, Filon says so in the chat and keeps the previous settings.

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

| Key | Values | Meaning |
|---|---|---|
| `maxBlocks` | 1 to 1024 | Biggest vein or shape, first block included |
| `mode` | `hold`, `toggle` | How the key arms vein mining |
| `shape` | `vein`, `tunnel`, `corridor`, `stairs_down`, `stairs_up`, `square`, `tree` | What one break mines |
| `replant` | `true`, `false` | Replant after a harvest |
| `queueOnClick` | `true`, `false` | A left click during a vein queues the block (`false`: it stops the vein) |
| `size` | 1, 3, 5, 7, 9 | Side of the tunnel and the square |
| `protectFluids` | `true`, `false` | Never break a block that holds back lava or water |
| `stopWhenFull` | `true`, `false` | Stop when the inventory has no free slot |
| `autoTool` | `true`, `false` | Pick the best hotbar tool for each block (often forbidden on servers) |
| `durabilityMargin` | 0 or more | Durability left on the tool when the vein stops |
| `protectFloor` | `true`, `false` | Never break the block under your feet |
| `requireCorrectTool` | `true`, `false` | No vein (and no block of a shape) when the block would not drop |
| `diagonals` | `true`, `false` | 26 neighbours (faces, edges, corners) or the 6 faces |
| `oreVariants` | `true`, `false` | Ore and deepslate ore are the same vein |
| `minFood` | 0 to 20 | Hunger level at which the vein stops (0 = never) |
| `preview` | `true`, `false` | Vein size in the action bar while the key is armed |
| `highlight` | `true`, `false` | Outline in the world |
| `color` | `#RRGGBB` | Colour of the outline (the block being broken is always amber) |
| `listMode` | `off`, `allow`, `deny` | Role of `blocks` |
| `blocks` | ids and tags | `"minecraft:stone"`, `"#minecraft:logs"`… |

A file written by Filon 1.0 (`maxBlocs`, `margeDurabilite`, `protegerSol`) is still read and is
converted to the new names.

## Compatibility

| Minecraft | Fabric API | Unit tests | In-game, vanilla server | In-game, Paper | Settings screen |
|---|---|---|---|---|---|
| 26.4 | 0.169.3+26.4 | 78 pass | 11 scenes pass | 5 scenes, 0 blocks refused | opens (YACL, Cloth Config) |
| 26.3 | 0.169.0+26.3 | 78 pass | 11 scenes pass | 5 scenes, 0 blocks refused | opens (YACL, Cloth Config) |
| 26.2 | 0.161.1+26.2 | 78 pass | 11 scenes pass | 5 scenes, 0 blocks refused | opens (YACL, Cloth Config) |
| 26.1.2 | 0.155.4+26.1.2 | 78 pass | 11 scenes pass | 5 scenes, 0 blocks refused | opens (YACL, Cloth Config) |

- **Client only.** The server only sees ordinary mining packets; the in-game tests check it against a
  vanilla dedicated server without the mod and against Paper.
- The only required dependency is Fabric API. Mod Menu, YetAnotherConfigLib and Cloth Config are optional.
- Not limited to ores: a vein is "the same block, touching" (logs, gravel…). Ores named
  `x_ore` / `deepslate_x_ore` are grouped like the vanilla ones, modded ones included.
- A new Minecraft version is one file in `versions/` and, when the game's code changed, one small
  class in `src/compat/`.

## Is it allowed?

To the server, Filon looks like a player who mines well: nothing is instant, the packets and the
break times are the vanilla ones. It sends the packets of left-clicking a block, and for a harvest
those of right-clicking the farmland and of choosing a hotbar slot (the same slot change happens
with `/filon autotool on`, which is off by default because many servers forbid "auto-tool"). The
wheel, the queue, the outline and the commands never leave your computer. The search only reads blocks your client already knows: on
servers with anti-xray, hidden ores are not sent to the client, so Filon cannot see them either.

Some servers forbid this kind of automation all the same. Read the rules or ask the staff before
using it there.

## How it works

The short version:

- The vein or shape is planned by `ShapePlanner`, pure geometry fed by two predicates ("same block",
  "can be mined"), so it is tested without a world.
- Each block is broken through the client's normal calls (`startDestroyBlock` /
  `continueDestroyBlock`), hence the vanilla packets and the real break time. Filon never builds a
  packet of its own.
- `Minecraft.continueAttack` calls `stopDestroyBlock()` every tick as soon as the left button is up.
  A mixin at the head of that method hands control to Filon while a vein is being mined; one at the
  head of `startAttack` turns a new click into a queued block. Another mixin takes the mouse wheel
  while the Filon key is held.
- The outline is drawn with the game's own "gizmos", the same call on every version; only the creases
  of the volume are drawn, not the grid of every block.
- The few calls that differ between Minecraft versions sit in `src/compat/mc<version>/`.

**The long version, with diagrams: [docs/HOW-IT-WORKS.md](docs/HOW-IT-WORKS.md).**

```
src/main/java/fr/piwi/filon/
  FilonClient.java       entry point: key, events, preview, wheel, config watcher
  VeinSession.java       one vein, shape or harvest being mined, tick by tick
  ShapePlanner.java      the shapes, as pure geometry (unit-tested)
  MiningShape.java       the list of shapes
  VeinSearch.java        breadth-first search, no Minecraft world needed (unit-tested)
  VeinFinder.java        applies the settings and the safety rules to the world
  VeinOutline.java       the outline of a group of blocks (unit-tested)
  VeinHighlight.java     draws it with the game's gizmos
  BlockFilter.java       the allow / deny list (ids and tags)
  FilonCommands.java     /filon
  FilonConfig.java       the settings · ConfigStore.java: the file, hot reload
  mixin/                 startAttack and continueAttack (queue, mining), the mouse wheel
  screen/                the optional settings screen (YACL or Cloth Config) and its Mod Menu entry
src/compat/mc<version>/  what changes from one Minecraft version to the next
src/test/                unit and randomised tests · src/jmh/: benchmarks
src/gametest/            the in-game tests (dedicated server, Paper)
versions/<mc>.properties one file per supported Minecraft version
```

## Build from source

You need JDK 25 (for instance `mise install java@temurin-25`).

```sh
./gradlew build              # default version (see gradle.properties)
./gradlew build -Pmc=26.4    # another supported version
./build-all.sh               # one jar per supported version
```

The jars are written to `build/libs/filon-<version>+mc<minecraft>.jar`.

## Tests

```sh
./gradlew test                                  # unit and randomised tests
./gradlew runClientGameTest -Pmc=26.4           # in-game test against a dedicated server
./gradlew runClientGameTest -Pmc=26.4 -PwithScreens   # … with the settings screen (YACL)
./gradlew runClientGameTest -Pmc=26.4 -PwithCloth     # … with the settings screen (Cloth Config)
scripts/ingame.sh 26.1.2 26.4                   # the same in a headless sway, no window on your desktop
scripts/paper.sh 26.4                           # the in-game test against a real Paper server
./gradlew test runClientGameTest jacocoAllReport   # coverage of both, merged
./gradlew jmh                                   # benchmarks
./gradlew pitest                                # mutation testing of the pure logic
```

**Unit and randomised tests** (78 tests). The search, the shapes, the outline, the settings
file, the block rules, the commands and the four translation files. On top of examples worked out by
hand, **17,800 random worlds** from a fixed seed check properties against independent naive
versions (the outline against a brute-force scan of every grid segment, the search against a
fixed-point distance computation). A failing case is shrunk block by block to the smallest
counter-example before it is reported.

**Mutation testing** (PIT). Coverage says which lines run; it does not say whether a test would
notice a bug there. PIT changes the code on purpose, one small change at a time (a `<` becomes `<=`,
a `+` a `-`, a return value is replaced…), and runs the tests against each version. On the pure
logic (search, outline, shapes, settings, block entries): **221 of 231 mutations are caught, test
strength 97 %**. The 10 left are equivalent changes (the sort order of the outline's edges, a hash
table's initial size, an early return that already returns an empty list…) or lines no test reaches.

**In-game test.** A real Minecraft client connects to a dedicated server **without the mod** and
plays these scenes with simulated keys, mouse and wheel. Every check is made **on the server**:

1. hold mode: blocks in reach are mined, blocks out of reach, a neighbouring coal ore and a lone ore
   are left, the break time is the normal one, and the arrow points to a block out of reach;
2. `/filon` commands, toggle mode, a block excluded by id and a block excluded by tag;
3. no vein without the correct tool, then a vein by hand once the setting is off;
4. `config/filon.json` edited while playing is reloaded and limits the vein;
5. a diagonal vein with a deepslate ore inside a stone wall (it also records the animation above);
6. the outline is checked **on the pixels of a screenshot**, on then off;
7. the wheel (also in quarter notches, as a touchpad sends them) switches to the tunnel without
   changing the hotbar slot; the 3 × 3 tunnel is dug, a
   chest in its way and the walls around are left;
8. tree mode: the logs above the cut fall, the stump and the leaves stay;
9. harvest on a 9 × 9 field, larger than your reach: every crop whose soil is in reach is picked and
   replanted, the others stay ripe, the young one is left, the hoe comes back.

10. queue: during an iron vein, a click on a gold vein queues its 3 blocks, a click on a chest is
    refused, everything but the chest is broken on the server; with `/filon queue off`, the click
    stops the vein;
11. safety and comfort: an ore holding back lava stays (and so does the lava), a full inventory
    stops Filon before the next block, a right-click takes a block out of the queue, gravel that
    falls into a tunnel is mined, `/filon size 5` gives a 5 × 5 square, and with `autotool` a
    3 × 3 square of dirt and stone is dug with the shovel and the pickaxe in turn, the shovel back in
    hand at the end.

With `-PwithScreens` (YetAnotherConfigLib) or `-PwithCloth` (Cloth Config, as in Lunar), with Mod Menu,
one more scene opens the settings screen with `/filon config` and from Mod Menu; with Cloth Config,
it also saves from the screen and checks that the settings shown are the ones put in use.

**Against Paper.** `scripts/paper.sh` downloads Paper (checksum checked), starts it, and plays a
vein, a tunnel, a harvest, a queued second vein, the automatic tool choice and gravel falling into a
tunnel against it. The test drives Paper over RCON and asks it, block by
block, what each position holds (`execute if block …`). Paper checks the distance and the break
time of every block on its side; it refused none.

**Coverage**: 87.6 % of lines, 78.0 % of branches (unit tests and the in-game test run with each settings screen, YetAnotherConfigLib and Cloth Config, merged: JaCoCo also runs inside the game; a run without any screen library reports less, since the screen classes are not loaded there).

**Speed** (JMH, one thread, Intel Core Ultra 9 290HX):

| | 64 blocks | 256 blocks | 1024 blocks |
|---|---|---|---|
| Vein search (breadth-first) | 16 µs | 86 µs | 0.43 ms |
| Outline of the vein | 34 µs | 0.28 ms | 1.28 ms |
| Tunnel plan | 0.6 µs | 2.1 µs | 6.7 µs |

A game tick lasts 50 ms. While you aim, the search runs again when the aimed block changes (and every
half second); the outline is rebuilt only when the blocks change. Storing positions as packed `long`s in primitive hash sets (fastutil, shipped
with the game) made the outline 18 to 43 % faster; the randomised tests guarantee the result did not
change.

On GitHub Actions, every push builds and unit-tests each supported version. The in-game test runs
on each version against the vanilla server, against Paper and with the settings screen (in a
headless Wayland compositor, software rendering) before every release; the jars are published only
if all of them pass.

## License

[CC0 1.0](LICENSE): public domain, do what you want with it.

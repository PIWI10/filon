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
them yourself. It works on a vanilla server that has no mod at all.

| 1. Aim: the action bar gives the size of the vein | 2. Break one block: the rest follows, block by block | 3. Done: 7 diamonds for one click |
|---|---|---|
| ![Preview of a 7-block diamond vein](docs/screenshots/preview.png) | ![The vein being mined](docs/screenshots/mining.png) | ![The vein is mined](docs/screenshots/done.png) |

<sub>The three captures come from the automated in-game test: a real client mining on a dedicated server that does not have the mod.</sub>

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.20.1 or newer for your Minecraft
   version (or pick a Fabric profile in your launcher).
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) for that version in your `mods` folder.
3. Download the Filon jar for your version from the
   [latest release](https://github.com/PIWI10/filon/releases/latest) and put it in `mods` too.

| Minecraft | Jar to download |
|---|---|
| 26.4 | `filon-<version>+mc26.4.jar` |
| 26.3 | `filon-<version>+mc26.3.jar` |
| 26.2 | `filon-<version>+mc26.2.jar` |
| 26.1.2 | `filon-<version>+mc26.1.2.jar` |

Nothing to install on the server. Filon needs Java 25, the version Minecraft 26 already runs on.

## How to use

1. Hold **`** (the key under Esc; it is **²** on a French keyboard, the same key as FTB Ultimine).
2. Break a block as usual (left click).
3. The rest of the vein (identical blocks that touch, corners included) is mined on its own, nearest
   block first. You can let go of both keys.

- While the key is held, the action bar shows how many blocks the vein you are aiming at contains.
- An ore and its deepslate version count as one vein.
- Only blocks within arm's reach (4.5 blocks) are mined. Walk closer and the vein carries on. After
  3 s with nothing in reach, it ends.
- **To stop**: left-click again, or press the Filon key again.
- The vein also stops when you switch tools or when the tool has only 2 durability left.
- It pauses while a menu is open or while you eat.
- It never breaks the block you are standing on.
- No vein starts when the tool in your hand would not make the block drop (an ore mined by hand,
  for instance), so nothing is wasted.
- Rather press once than hold? `/filon mode toggle` turns the key into an on/off switch.
- The key is changed in Options → Controls → Key Binds → Filon.

## Commands

Every setting can be changed in game with `/filon`. It is a client command: it works on any server
and nothing is sent to it.

| Command | What it does |
|---|---|
| `/filon` | Show the current settings |
| `/filon help` | List the commands |
| `/filon max <1-1024>` | Biggest vein, first block included (default 64) |
| `/filon mode hold\|toggle` | Hold the key, or press once to turn on and once to turn off |
| `/filon tool on\|off` | Only start with a tool that makes the block drop (default on) |
| `/filon diagonals on\|off` | Follow edges and corners, or faces only (default on) |
| `/filon floor on\|off` | Never break the block you stand on (default on) |
| `/filon variants on\|off` | An ore and its deepslate version are one vein (default on) |
| `/filon preview on\|off` | Show the size of the vein you aim at (default on) |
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

`config/filon.json` is created on first launch and rewritten by the commands. You can also edit it
while the game runs: it is read again as soon as you save it. If the file is not valid JSON, Filon
says so in the chat and keeps the previous settings.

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

| Key | Values | Meaning |
|---|---|---|
| `maxBlocks` | 1 to 1024 | Biggest vein, first block included |
| `mode` | `hold`, `toggle` | How the key arms vein mining |
| `durabilityMargin` | 0 or more | Durability left on the tool when the vein stops |
| `protectFloor` | `true`, `false` | Never break the block under your feet |
| `requireCorrectTool` | `true`, `false` | No vein when the block would not drop |
| `diagonals` | `true`, `false` | 26 neighbours (faces, edges, corners) or the 6 faces |
| `oreVariants` | `true`, `false` | Ore and deepslate ore are the same vein |
| `minFood` | 0 to 20 | Hunger level at which the vein stops (0 = never) |
| `preview` | `true`, `false` | Vein size in the action bar while the key is armed |
| `listMode` | `off`, `allow`, `deny` | Role of `blocks` |
| `blocks` | ids and tags | `"minecraft:stone"`, `"#minecraft:logs"`… |

A file written by Filon 1.0 (`maxBlocs`, `margeDurabilite`, `protegerSol`) is still read and is
converted to the new names.

## Compatibility

| Minecraft | Built against Fabric API | Unit tests | In-game test |
|---|---|---|---|
| 26.4 | 0.169.3+26.4 | 36 pass | 5 scenes pass |
| 26.3 | 0.169.0+26.3 | 36 pass | 5 scenes pass |
| 26.2 | 0.161.1+26.2 | 36 pass | 5 scenes pass |
| 26.1.2 | 0.155.4+26.1.2 | 36 pass | 5 scenes pass |

- **Client only.** Checked by the in-game test against a vanilla dedicated server without the mod:
  the server only sees ordinary mining packets.
- The only dependency is Fabric API. It is a regular Fabric mod: one jar in `mods`.
- Not limited to ores: a vein is "the same block, touching" (logs, gravel…). Ores named
  `x_ore` / `deepslate_x_ore` are grouped like the vanilla ones.
- A new Minecraft version is one file in `versions/` and, when the game's code changed, one small
  class in `src/compat/`.

## Is it allowed?

To the server, Filon looks like a player who mines well: nothing is instant, the packets and the
break times are the vanilla ones. Some servers forbid this kind of automation all the same. Read the
rules or ask the staff before using it there.

## How it works

- The vein is found by a breadth-first search from the block you broke (26 neighbours, or 6 without
  diagonals), capped at `maxBlocks`. During mining, the nearest reachable block is always next.
- Each block is broken through the client's normal calls (`startDestroyBlock` /
  `continueDestroyBlock`), hence the vanilla packets and the real break time. Filon never sends a
  packet of its own.
- The key point: `Minecraft.continueAttack` calls `stopDestroyBlock()` every tick as soon as the
  left button is up. A mixin at the head of that method hands control to Filon while a vein is
  being mined. It is the only mixin.
- The settings are plain data (`FilonConfig`), swapped atomically: a vein that is being mined keeps
  the settings it started with.
- The few calls that differ between Minecraft versions sit in `src/compat/mc<version>/`
  (26.2 moved the open screen to `mc.gui.screen()`; 26.3 replaced the arm swing and added
  `ServerboundPunchPacket`). Everything else is shared.

```
src/main/java/fr/piwi/filon/
  FilonClient.java     entry point: key, block-break event, preview, config watcher
  VeinSession.java     one vein being mined, tick by tick
  VeinSearch.java      breadth-first search, no Minecraft world needed (unit-tested)
  VeinFinder.java      applies the settings to the world
  BlockFilter.java     the allow / deny list (ids and tags)
  FilonCommands.java   /filon
  FilonConfig.java     the settings · ConfigStore.java: the file, hot reload
  mixin/MinecraftMixin.java
src/compat/mc<version>/   what changes from one Minecraft version to the next
src/test/                 unit tests · src/gametest/: the in-game test
versions/<mc>.properties  one file per supported Minecraft version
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
./gradlew test                          # unit tests: search, config, hot reload, block rules
./gradlew runClientGameTest -Pmc=26.4   # in-game test
```

The in-game test starts a real Minecraft client, connects it to a dedicated server **without the
mod**, plays five scenes with simulated keys and mouse, and checks **on the server** what was
broken:

1. hold mode: blocks in reach are mined, blocks out of reach, a neighbouring coal ore and a lone ore
   are left, and the break time is the normal one;
2. `/filon` commands, toggle mode, a block excluded by id and a block excluded by tag;
3. no vein without the correct tool, then a vein by hand once the setting is off;
4. `config/filon.json` edited while playing is reloaded and limits the vein;
5. a diagonal vein with a deepslate ore inside a stone wall (it also takes the screenshots above).

It opens a game window for about a minute and a half. To keep it off your desktop, run it inside a
headless Wayland compositor, the way [`ingame.yml`](.github/workflows/ingame.yml) does.

On GitHub Actions, every push builds and unit-tests each supported version. Pushing a `v*` tag plays
the in-game test on each version too (in software rendering, no GPU), and only then publishes the
jars as a release.

## License

[CC0 1.0](LICENSE): public domain, do what you want with it.

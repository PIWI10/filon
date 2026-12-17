# How Filon works

Filon is a vein miner that runs **only in the client**. The server is a plain vanilla (or Paper)
server that knows nothing about it. This page explains how that constraint shapes the design,
and how the project checks that it holds on four Minecraft versions.

- [The constraint](#the-constraint)
- [The mining loop](#the-mining-loop)
- [Shapes](#shapes)
- [Harvest and replant](#harvest-and-replant)
- [The outline](#the-outline)
- [One code base, four Minecraft versions](#one-code-base-four-minecraft-versions)
- [Settings](#settings)
- [How it is tested](#how-it-is-tested)

## The constraint

Server-side vein miners (FTB Ultimine and the like) receive one "I broke this block" message and
break the rest of the vein on the server, in the same tick. A client mod cannot do that: the
server only accepts what a player could do.

So Filon **plays the player's part**. Every block is broken through the client's own calls
(`MultiPlayerGameMode.startDestroyBlock` / `continueDestroyBlock`), which send the vanilla
packets and take the vanilla break time. Filon never builds a packet itself. The server sees a
player who mines well, and checks every block as usual (distance, tool, break time). The
[Paper test](#against-paper) shows that a strict server accepts all of it.

## The mining loop

```mermaid
flowchart LR
    A[Block broken<br/>key armed] --> B[Plan<br/>ShapePlanner]
    B --> C[VeinSession<br/>position → expected block]
    C --> D{every tick:<br/>continueAttack}
    D -->|nearest block in reach| E[continueDestroyBlock<br/>vanilla packets + time]
    E --> D
    D -->|nothing in reach for 3 s,<br/>or all done| F[Done]
    D -->|new click, key pressed again,<br/>tool changed, worn out, hungry| G[Stopped]
```

- **The hook.** `Minecraft.continueAttack` runs every tick and calls `stopDestroyBlock()` as soon
  as the left button is up. A mixin at its head hands control to `VeinSession` while a vein is
  running, so the mining goes on after the player lets go. When no vein runs, vanilla runs.
- **Expected blocks.** The session stores, for each planned position, the block it expects to find
  there. A position is done when its block is no longer that block (broken by Filon, by the player,
  by anyone). This is what lets a tunnel through stone, dirt and gravel be followed like a vein of
  one block, and what makes the session robust to the world changing under it.
- **Nearest first, within reach.** Each tick the nearest planned block within the player's
  interaction range is mined; the rest waits until the player walks closer. After 3 seconds with
  nothing in reach, the session ends and reports what was left.
- **Safety.** A block whose break takes far longer than it should (`3 × expected + 2 s`) is given up.
  The block under the player's feet is skipped (`protectFloor`). The session pauses while a menu is
  open or the player eats, and stops on a new click, a second press of the key, a tool change, a
  nearly broken tool or an empty hunger bar.
- **The queue.** The server tracks one block being broken per player, so a client cannot break two
  blocks at once without being refused (that is what anti-cheats call a nuker). Instead of fighting
  over the pickaxe, a new left click during a vein is taken at the head of `Minecraft.startAttack`
  (a second mixin on the same class): the clicked block and what the current shape adds to it join
  the session's map of expected blocks, and vanilla never starts breaking it. The player points,
  Filon mines. Taking the click itself, not the button state, also catches a click too short to be
  seen held at the next tick. With `/filon queue off`, the same click stops the vein.
- **The queue as plain data.** The positions to mine live in `MiningQueue`, which knows nothing of the
  world: "is the block still there?", "in reach?", "to skip?" come in as predicates. Choosing the
  nearest block, dropping broken ones and removing a right-clicked group are therefore unit-tested
  on plain tables, including a randomised check that the block chosen is always the true minimum.
- **Liquids, full inventory, falling blocks.** A block is skipped while lava or water touches it on a
  side or from above (checked when planning and again right before breaking it, since liquids flow).
  When the inventory has no free slot, the session stops instead of dropping the ores on the ground.
  For geometric shapes, the dug positions are remembered: gravel or sand that falls back into one
  goes back into the queue, and the session waits a moment for it before ending.
- **Automatic tool (off by default).** Before each block, the hotbar tool that makes it drop and
  breaks it fastest is selected; the original slot comes back at the end. It is a slot change, as a
  player would do, but many servers forbid "auto-tool", hence off by default.
- **Snapshots.** The session keeps the settings it started with; a change during a vein applies to
  the next one.

## Shapes

`ShapePlanner` is pure geometry. It takes the hit (block, face, player's facing, feet height, budget)
and **two predicates**, and returns the positions in the order they should be mined:

| Shape | Positions |
|---|---|
| `vein` | breadth-first search over "same block" (26 or 6 neighbours), ore and deepslate ore together |
| `tunnel` | 3 × 3 layers going into the face that was hit, centre first |
| `corridor` | 1 × 2 at the player's height, going in |
| `stairs_down` / `stairs_up` | one block wide, three high, one block lower (higher) per step |
| `square` | one 3 × 3 layer |
| `tree` | the vein of logs, but never below the cut and never more than 6 blocks from it |

The world only enters through the predicates: `sameKind(pos)` for the vein and the tree,
`mineable(pos)` for the geometric shapes. `mineable` is where the safety rules live: never air,
liquids, unbreakable blocks or **block entities** (a tunnel goes around a chest instead of breaking
it), always the block list, and the correct-tool rule when it is on.

Because the planner has no world, it is tested on plain sets of positions, including a randomised
check of the rules every shape must follow (see [tests](#unit-and-randomised-tests)).

## Harvest and replant

A right-click on a ripe crop with the key armed starts a harvest. Fabric's `UseBlockCallback` sees
the click (and lets vanilla continue: right-clicking a ripe crop does nothing in vanilla). The plan
is the ripe crops of the same species connected to the clicked one, walking through unripe ones
without touching them, within 8 blocks.

The session then does one action every 2 ticks:

1. **Replant** a picked crop with `useItemOn` on the farmland, the same right-click a player does.
   The seed is `crop.asItem()` (wheat → wheat seeds, carrots → carrot…), taken from the off hand, the
   main hand, or a hotbar slot that Filon selects; the original slot is restored when the harvest ends.
   A replant that cannot happen yet (no seed picked up yet, soil out of reach) waits its turn.
2. Otherwise **pick** the nearest ripe crop with `startDestroyBlock` (crops break at once, as on a
   click). Only crops whose soil is in reach too are picked, so every picked crop can be replanted.

## The outline

While the key is armed, the vein (or shape, or field) under the crosshair is outlined in the world,
and during mining the blocks left are outlined, the block being broken in amber.

**Drawing.** Minecraft 26 has a "gizmo" system: lines and quads that the game draws itself, collected
per tick or per frame. Filon adds its gizmos at the end of the client tick, which runs inside the
per-tick collection. Same call on every supported version, and no mixin in the renderer. The depth
test is kept: a block hidden behind others stays hidden, so the outline shows nothing the player
cannot already see.

**Geometry.** Drawing every block's 12 edges would give a grid. `VeinOutline` draws the outline of
the *volume* instead. Each edge of the block grid is shared by four cells:

```
 one filled      three filled      two, diagonal     two, side by side    four
  ┌──┬──┐         ┌──┬──┐          ┌──┬──┐           ┌──┬──┐              ┌──┬──┐
  │██│  │         │██│██│          │██│  │           │██│██│              │██│██│
  ├──●──┤         ├──●──┤          ├──●──┤           ├──●──┤              ├──●──┤
  │  │  │         │██│  │          │  │██│           │  │  │              │██│██│
  └──┴──┘         └──┴──┘          └──┴──┘           └──┴──┘              └──┴──┘
   corner          inner corner     crease            flat: no edge        inside: no edge
```

An edge is drawn when its four cells make a crease: one or three filled, or two filled diagonally.
Unit edges on the same grid line are then merged into long segments (a bar of 5 blocks is 12 lines,
not 60). The faces that touch a block outside the volume get a translucent tint, pushed out by a few
thousandths of a block so they do not fight with the block's texture.

The outline is recomputed only when the set of blocks changes.

## One code base, four Minecraft versions

One jar per Minecraft version, from one code base:

- `versions/<mc>.properties` gives the Fabric API version, and the optional YACL, Cloth Config and Mod Menu
  versions, for each Minecraft version. `./gradlew build -Pmc=26.3` picks one.
- The few calls that differ live in `src/compat/mc<version>/` (one small `Compat` class), chosen by
  the same file. Everything else is shared.

| Difference | 26.1.2 | 26.2 | 26.3 / 26.4 |
|---|---|---|---|
| Open screen | `mc.screen`, `mc.setScreen` | `mc.gui.screen()`, `mc.gui.setScreen` | same as 26.2 |
| Arm swing after a mining tick | `swing(hand)` + crack particles | same | `swing(hand, animation, false)` + `ServerboundPunchPacket` |
| Swing after a right-click | `SwingSource.CLIENT` | same | `SwingSource.PREDICTED`, item's interact animation |
| Toasts (test only) | `mc.getToastManager()` | `mc.gui.toastManager()` | same |

Each of these was found by reading the game's own code (`javap` on the deobfuscated jars), so that
Filon does exactly what vanilla does at that point on each version.

## Settings

`FilonConfig` is plain data, never modified once in use: every change (command, screen, file
edited by hand) builds a copy and swaps it in. `config/filon.json` is written to a temporary file
and moved into place, so it is never half written, and it is watched: saved by hand, it is read
again within a second; if it is not valid JSON, the previous settings stay and the player is told why.
Files from older versions (French keys of 1.0) are still read.

The settings screen is built with whichever library is installed: YetAnotherConfigLib, or else Cloth
Config (the one Lunar Client ships, and many modpacks). `SettingsScreens` picks one; it is reached
from Mod Menu, `/filon config`, or an optional key (Lunar hides Mod Menu). All three are optional
(`suggests` in `fabric.mod.json`, `compileOnly` in the build): the classes that use a library are
only loaded when it is there, and without any of them everything stays reachable with `/filon`.

## How it is tested

### Unit and randomised tests

`./gradlew test` runs the pure parts against Minecraft's real registries (loaded by
`fabric-loader-junit`, no window):

- the vein search, the shapes, the outline, the settings file, the block rules, the commands, the
  translation files (same keys and placeholders in the four languages, every key used in the code
  exists);
- **randomised properties**: thousands of random shapes from a fixed seed (`RandomShapes`). Each
  result is compared with an independent naive version (the outline against a brute-force scan of
  every grid segment; the vein search against a fixed-point distance computation), plus invariants
  (translation, truncation gives a prefix, faces count). When a property fails, the shape is shrunk
  block by block to the smallest counter-example before it is reported.

### In-game test

`./gradlew runClientGameTest` starts a real client, connects it to a **dedicated server without
the mod**, and plays scenes with simulated keys, mouse and wheel. Every check is made **on the
server**: what was really broken, what was replanted.

1. hold mode: reach, break time, neighbouring ore left alone;
2. commands, toggle mode, block list by id and by tag;
3. no vein without the correct tool;
4. config file edited during play;
5. a diagonal vein in a wall (also the README screenshots and animation);
6. the outline, checked **on the screenshot pixels** (in magenta, on, then off);
7. the wheel (also in quarter notches, as a touchpad sends them) switches to the tunnel without
   changing the hotbar slot; the tunnel goes around a chest;
8. tree mode keeps the stump and the leaves;
9. harvest on a field larger than the reach: picked == replanted, the young crop stays, the hoe comes back;
10. queue: a click on a gold vein during an iron vein queues it, a click on a chest is refused; with
    `queue off`, the click stops the vein;
11. safety and comfort: lava held back, full inventory stops, right-click unqueues, gravel refill,
    `size 5`, automatic tool with the original slot back.

With `-PwithScreens` (YACL) or `-PwithCloth` (Cloth Config), plus Mod Menu, one more scene opens the
settings screen both ways; with Cloth Config it also saves from the screen and checks the result. Without it, the same scene checks that `/filon config` says what is missing instead of failing.

### Against Paper

`scripts/paper.sh 26.4` downloads Paper (checksum checked), starts it in offline mode, and plays
five scenes (vein, tunnel, harvest, queue, automatic tool and gravel) against it. The test drives Paper over RCON, and asks it,
block by block, whether each position holds what it should (`execute if block …`). Paper checks
the distance and the break time of every block on its side; zero refusals means Filon behaves like
a player.

### Mutation testing

Coverage says which lines run, not whether a test would notice a bug there. `./gradlew pitest` runs
PIT on the pure logic: it changes the code one small mutation at a time (a boundary, an operator, a
return value…) and runs the tests against each mutant. **221 of 231 mutants are killed (test
strength 97 %)**; the survivors are equivalent mutants (sort order of the outline's edges, a hash
table's initial size, an early return that already returns an empty list) or unreached lines.

Two practical notes. PIT ships its own copy of ASM, older than what Fabric's mixins need for Java 25,
so it cannot run inside `fabric-loader-junit`: it runs without Fabric Loader, on the classes and tests
that need no game registry. And like JMH, it is launched by a plain `JavaExec` task from Maven
Central jars, without a Gradle plugin, so no CI job depends on the Gradle Plugin Portal.

### Coverage and speed

- JaCoCo runs in the unit tests **and in the game's JVM** during the in-game test; `jacocoAllReport`
  merges both (most of `VeinSession` only runs in a real client).
- `./gradlew jmh` measures the search, the outline and the tunnel plan from 64 to 1024 blocks.

### CI

GitHub Actions builds and unit-tests every version on each push. The in-game test (vanilla server,
Paper, settings screen) runs on every version in a headless Wayland compositor with software
rendering, by hand or before each release; a release is published only if every version passes.
Locally, `scripts/ingame.sh` does the same in a headless sway, without a window on the desktop.

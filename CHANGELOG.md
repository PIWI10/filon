# Changelog

## 1.4.0

- **Lava and water stay where they are**: a block that holds back a liquid (on a side or from above) is never broken, checked when planning and again just before breaking. `/filon fluids on|off`.
- **Full inventory**: Filon stops when no slot is free, instead of leaving the drops on the ground. `/filon full on|off`.
- **Right-click a queued block** to take it out of the queue; crouch to take out its whole group.
- **Gravel and sand** that fall into a dug tunnel go back into the queue and are mined too.
- **Arrow**: when nothing left is within reach, an arrow points to the nearest queued block.
- **Size** of the tunnel and the square: 1 to 9 (`/filon size`, settings screen).
- **Automatic tool**, off by default (`/filon autotool on`): the hotbar tool that breaks each block best, the original slot back at the end. Many servers forbid "auto-tool": check the rules.
- **Statistics**: `/filon stats` (sessions, blocks, top blocks since launch) and a journal in `config/filon/sessions.jsonl`; the end message gives the duration.
- Code: the queue is a world-free class (`MiningQueue`), unit-tested including a randomised check.
- Tests: in-game scene 12 (lava, full inventory, right-click, gravel, size 5, automatic tool) and a Paper scene (automatic tool, gravel); mutation testing with PIT (`./gradlew pitest`): 221 of 231 mutants killed, test strength 97 %.

## 1.3.0

- **Queue**: during a vein, a left click on another block adds it to the queue (with its vein, or its tunnel…) instead of stopping Filon; it is outlined at once and mined after, nearest first. The server only lets a player break one block at a time, so this is how you keep "mining" while Filon works: you point, Filon mines. Blocks that hold something are never queued. `/filon queue on|off` (`queueOnClick`), also in the settings screen.
- The Filon key stops the vein. With `/filon queue off`, a left click stops it too, as before, now even when the click is too short to be seen held (it used to start breaking the clicked block without stopping the vein).
- **Settings screen with Cloth Config** too (the library Lunar Client ships): `/filon config`, Mod Menu, or a new **key** (unbound by default: Options → Controls → Filon → Open the settings, useful in Lunar, which hides Mod Menu). YetAnotherConfigLib is still used when present.
- Tests: in-game scene (gold vein queued during an iron vein, chest refused, old behaviour with the queue off) and the same queue against Paper; settings scene with Cloth Config, saved from the screen.

## 1.2.0

- **Outline in the world**: while the key is armed, the vein (or shape, or field) you aim at is outlined, then the blocks left while it is mined, the block being broken in amber. Only the creases of the volume are drawn, not the grid of every block; hidden blocks stay hidden (depth test). `/filon highlight on|off`, `/filon color <#RRGGBB>`.
- **Shapes**: scroll with the Filon key held (the hotbar does not move) or `/filon shape`: 3 × 3 tunnel, 1 × 2 corridor, stairs down, stairs up, 3 × 3 square, tree. Shapes never break air, liquids, unbreakable blocks or blocks that hold something (a tunnel goes around a chest). Tree mode never goes below the cut nor further than 6 blocks from it.
- **Harvest**: right-click a ripe crop with the key armed: the connected ripe crops are picked and replanted with seeds from your hands or hotbar (the slot comes back). Young crops are left. `/filon replant on|off`.
- **Settings screen** with YetAnotherConfigLib, from Mod Menu or `/filon config`. Both are optional; everything still works with `/filon` alone.
- **German and Spanish**, next to English and French.
- A tunnel through different blocks is followed like a vein: each planned position remembers the block it expects.
- Tests: randomised property tests with shrinking (outline, search, shapes) checked against naive implementations; four new in-game scenes (outline checked on the screenshot pixels, wheel + tunnel + chest, tree, harvest), a settings-screen scene, and the in-game test against a real **Paper** server, checked over RCON. Coverage of the unit tests and of the game's JVM, merged. JMH benchmarks.
- `scripts/ingame.sh` and `scripts/paper.sh` play the in-game tests locally without a window; `scripts/demo-gif.sh` builds the README animation from the test's frames.

## 1.1.0

- **Minecraft 26.2 and 26.4** are now supported, next to 26.1.2 and 26.3: one jar per version.
- **`/filon` command**: every setting can be changed in game (`/filon help`). It is a client command, nothing is sent to the server.
- **Toggle mode** (`/filon mode toggle`): press the key once to turn vein mining on, once to turn it off, instead of holding it.
- **Block list** (`/filon list allow|deny`, `/filon add`, `/filon remove`): only mine some blocks, or never mine some blocks. Entries are block ids or tags (`#minecraft:logs`). `/filon add` without an argument adds the block you are looking at.
- **Correct tool required** (on by default): no vein when the tool in hand would not make the block drop, so you never waste an ore vein by hand.
- **Preview**: while the key is armed, the action bar shows how many blocks the vein you are looking at contains.
- **Hot reload**: `config/filon.json` is read again as soon as you save it; a broken file is reported in chat and the previous settings stay in use.
- New settings: `diagonals`, `oreVariants`, `minFood`, `preview`.
- The config keys are now in English (`maxBlocks`, `durabilityMargin`, `protectFloor`); the French keys of 1.0.0 are still read and the file is rewritten with the new names.
- Unit tests for the search, the config and the block rules. The in-game test now plays five scenes against a dedicated server without the mod, and GitHub Actions runs it on every supported version before a release is published.

## 1.0.0

- First version: hold the key, break a block, the rest of the vein is mined block by block at normal speed. Minecraft 26.1.2 and 26.3.

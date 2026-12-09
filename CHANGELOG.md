# Changelog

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

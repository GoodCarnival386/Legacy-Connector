# Worlds saved by the original game

A world written by 1.7.10 to 1.12.2 Forge opens with its mods' blocks, items and block entities (chests, machines) in place when the same mods are
installed. Code: `core/original`. Unit tested against the game's data fixer; not yet run in a game.

## Which worlds

- A `level.dat` with FML's table and no `DataVersion`, or one up to 1343 (1.12.2). `core/OriginalWorld` puts such a world to the player before
  anything is written ([Configuration](Configuration.md), "Worlds with missing mods"), and a backup is made on a yes. Other worlds pay one null check.
- **1.6.4 and older cannot be converted**: their `level.dat` lists item numbers by mod without the blocks' or items' names.
- A world already opened by an earlier version of the layer has lost FML's table and been rewritten; only its backup can still be converted.

## Id tables

1.7.10 keeps `FML.ItemData` (name behind `\u0001` for a block, `\u0002` for an item, and its number), 1.8.9 to 1.12.2
`FML.Registries."minecraft:blocks"` and `"minecraft:items"` (Forge's `FMLContainer`). The game drops `FML` with its first write of `level.dat`, so the
table is written back under `legacyconnector_original` and stays for as long as the world does: a chunk may be read for the first time years later.

A 1.7.10 mod's own data names blocks and items by number (an inventory in a block entity, a list of ids). The layer keeps old numbers per world anyway
(`core/numbers`), so an original world starts with the numbers of its table, and such data reads as it was written.

## Chunks

The game's upgrade knows no mod number: above 255 it gives air, and a lower one (1.7.10 mods often have them) is read as the vanilla block that got
the number after 1.7.10. So `ChunkStorage.upgradeChunkTag` is wrapped. Out of a copy of the old chunk come the mod blocks, the block entities at their
places and the mods' entities; the mods' stacks in the rest (the game's chests, dropped items, frames, what mobs carry) are wrapped in a stand-in the
upgrade carries along. The game upgrades what is left, then:

- the hosted block states (name and metadata, through the version's `OriginalLane`) go into the upgraded sections;
- each block entity goes to the host block entity of its block, the old NBT unchanged inside it, so the mod's own `readFromNBT` reads it;
- the stand-ins become hosted stacks, read by the version's shim as the old game read them. What a mod's stack holds in its own tag is left as it is.

There is no rewrite pass: a chunk is converted when it is read and reaches the disk when the game saves it. A dedicated server's or the client's
"Optimize world" cannot convert such a world and fails on it.

## Players

`playerdata` and `level.dat`'s player: mod stacks are wrapped when the file is read, before the game's upgrade, and hosted when the player is loaded
(inventory, armour, ender chest).

## What has nothing here

Written, as it was, to `legacyconnector/original-kept/<namespace>/<dimension>/c.<x>.<z>.nbt` in the world folder: blocks of mods that are not installed
(position, name, metadata), block entities that could not be converted (their whole old NBT), stacks without an item, the mods' entities, and the
whole chunk when its conversion failed. Nothing reads these files yet. Sections of ID extenders (NotEnoughIDs, JustEnoughIDs) are not read.

## Not converted

| Content | What it would take | How hard |
|---|---|---|
| Entities of mods (kept in the files above) | Old names to the hosted entity types, position and NBT kept. | Medium |
| Scheduled ticks of mod blocks | `TileTicks` entries, same id table. | Easy to medium |
| Biomes of mods | Chunk biome bytes, by the numbers the mods register now (same configs as then, else wrong). | Medium |
| Mod dimensions | `DIM<n>` folders to `dimensions/<namespace>/<path>`. FML saved no names for dimension numbers: only the numbers installed mods register now can be matched. Needs a folder move, so only after the question. | Medium to hard |
| `WorldSavedData` in `data/` | Same files; check that each name loads. | Unknown |
| Extended properties (1.7.10), capabilities (1.12.2) of players and entities | Keep the old tags and hand them to the mod on first load. | Hard |
| Mods renaming blocks between the world's version and the installed one | Forge's missing-mappings event with the world's table. | Medium |

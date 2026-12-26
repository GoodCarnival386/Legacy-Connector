# Worlds saved by the original game

Goal: a world written by 1.7.10 or 1.12.2 Forge opens with its mods' content in place when the same mods are installed. **Work in progress**: the id
tables and the blocks are converted; everything else below is planned. Code: `core/original`. Nothing here has been run in a game yet.

## Which worlds

- A `level.dat` with FML's table and no `DataVersion`, or one up to 1343 (1.12.2). `core/OriginalWorld` puts such a world to the player before
  anything is written ([Configuration](Configuration.md), "Worlds with missing mods"). Other worlds pay one null check.
- **1.6.4 and older cannot be converted**: their `level.dat` lists item numbers by mod without the blocks' or items' names.
- A world already opened by an earlier version of the layer has lost FML's table and been rewritten; only its backup can still be converted.

## Id tables

1.7.10 and 1.8 keep `FML.ItemData` (name behind `\u0001` for a block, `\u0002` for an item, and its number), 1.9 to 1.12.2
`FML.Registries."minecraft:blocks"` and `"minecraft:items"`. The game drops `FML` with its first write of `level.dat`, so the table is written back
under `legacyconnector_original` and stays for as long as the world does: a chunk may be read for the first time years later.

## Chunks

The game's upgrade knows no mod number: above 255 it gives air, and a lower one (1.7.10 mods often have them) is read as the vanilla block that got
the number after 1.7.10. So `ChunkStorage.upgradeChunkTag` is wrapped: the positions of mod numbers are taken out of a copy of the old chunk, the game
upgrades the rest, and the hosted states (name and metadata through the version's platform, `OriginalLane`) go into the upgraded sections. There is no
rewrite pass: a chunk is converted when it is read and reaches the disk when the game saves it. A chunk that fails is logged with its position and left
as the game upgrades it. Sections of ID extenders (NotEnoughIDs, JustEnoughIDs) are not read.

Blocks no installed mod has are left as air. Their positions, names and metadata are noted in `legacyconnector/original-kept/<namespace>/<dimension>/`
in the world folder. Nothing reads these notes yet: installing the mod later helps only chunks the game has not saved since; the backup has all.

## Planned

| Content | How | How hard |
|---|---|---|
| Items (players, ender chests, containers, frames, dropped) | Before the game's upgrade: 1.7.10 `id` number, 1.12.2 name, both with `Damage` as subtype, to the hosted item. The same wrap for chunks; player data and `level.dat`'s player need their own hook. | Medium |
| Block entities and their contents | Old `id` string (`TileEntity` mapping or registry name) to the hosted block entity, old NBT unchanged inside. 1.7.10 stacks inside it hold numbers: walk for compounds of short `id`, `Damage`, byte `Count` whose number is a mod's. A mod's own format (a `short[]` of ids) stays unconverted. | Medium to hard |
| Entities of mods | Old names (`modid.Name`) to the hosted entity types, position and NBT kept. | Medium |
| Scheduled ticks of mod blocks | `TileTicks` entries, same id table. | Easy to medium |
| Biomes of mods | Chunk biome bytes, by the numbers the mods register now (same configs as then, else wrong). | Medium |
| Mod dimensions | `DIM<n>` folders to `dimensions/<namespace>/<path>`. FML saved no names for dimension numbers: only the numbers installed mods register now can be matched. Needs a folder move, so only after the question. | Medium to hard |
| `WorldSavedData` in `data/` | Same files; check that each name loads, and the stacks inside as for block entities. | Unknown |
| Extended properties (1.7.10), capabilities (1.12.2) of players and entities | Keep the old tags and hand them to the mod on first load. | Hard |
| Mods renaming blocks between the world's version and the installed one | Forge's missing-mappings event with the world's table. | Medium |

The question will name the mods of the table that are not installed. Counting their placed blocks needs a scan of every region file before the world
opens; it is left out unless wanted.

**Until block entities are converted, a converted machine or chest gets a new, empty block entity, and saving its chunk drops the old contents.** The
question therefore keeps saying that the content is lost.

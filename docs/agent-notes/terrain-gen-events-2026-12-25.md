# Terrain generation events: what a handler's answer does (2026-12-25)

`DecorateBiomeEvent`, `PopulateChunkEvent`, `OreGenEvent` and `InitMapGenEvent` are posted for hosted worlds (`TerrainEvents1710/1122`,
`VanillaOreGate*`, `MapGens1710`, `MapGenStructures*`); a scan of the subscribing test jars found the answer, not the event, missing:
`Decorate` results were thrown away, and `Populate` only listened for `DUNGEON` and `ICE`.

Design: a handler answers per chunk and dimension, so no biome modifier can state it. `DeniedKinds` maps vanilla placed features to kinds; the
event of a kind goes out when its first feature is about to be placed (once per chunk, then left out of the population pass), only while a mod
listens, through the generation region. A chunk of a legacy biome is not asked for decoration kinds (its own decorator does).

Left out:
- `Populate.ANIMALS` (spawning is no placed feature; 3 jars) and `LAKE` (the game has no water lakes any more).
- The Nether and the End (as before for dungeons and ice).
- 1.12.2 `InitMapGenEvent` for caves and ravines (Quark's bigger caves only); structure replacements were hosted already, 1.7.10 caves too.
- Features of other namespaces: only `minecraft:` ones belong to a kind.

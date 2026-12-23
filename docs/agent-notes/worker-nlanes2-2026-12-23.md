# Recipe lists, Beta's static lists, tile entities of another kind (2026-12-23, branch nlanes2)

Coding only: javac and unit tests by hand; no Gradle, no server, no client.

| Point | Beta 1.7.3 | 1.7.10 and older on its shim | 1.8.9 to 1.11.2 | 1.12.2 |
| --- | --- | --- | --- | --- |
| Recipe list read by a mod | was always empty; holds the game's recipes in Beta's order, then the mods' | done before | done before | names, no list |
| Kept list after a registration elsewhere: reads | live (one list) | fixed: was a stale copy | fixed: was a new snapshot per call | not affected, the registry is live |
| Kept list: changes | live | fixed in c66cc3eba1 | fixed: the index was that of the snapshot | not affected |
| `size() - 1` after adding while a server runs | right | fixed: what a world brings no longer follows after later recipes | fixed: the entry for the game's recipes stands in front, from the start | not affected |
| Tile entity whose constructor takes the state | not affected: replaced with the block | the 1.4.7 lane fixed; 1.7.10 always asks the mod's `shouldRefresh` | fixed | fixed |

## `shouldRefresh` in 1425 jars of 1.12.2

- 4408 tile entity classes in 591 jars; 2579 (363 jars) have an override in their class chain, 1829 (374 jars) take Forge's default ("every other state").
- 665 classes in 288 jars declare the override. Most compare the blocks only, which the layer answers as Forge did. A few want a new tile within one block: by a
  variant (Botania's crate, Railcraft, ComputerCraft: another class), at every change (BrandonsCore, Computronics' chat box, BiblioCraft), by metadata (NuclearCraft's shield) or by
  type (Mob Totems).
- 109 blocks in 85 jars pass arguments to the constructor of their tile; 72 of them (34 jars) are on the default. Of twelve read, one changes such a state in place
  and never sets the kind again: Mob Totems (the carving knife turns a totem into another; its tile kept the old effect). Twilight Forest's jets change class or
  lose the tile, Ice and Fire puts its own tile back, the others are fixed per placed block.
- So the layer now also replaces a tile when the block makes it with other values for the new state (`TileKinds`). Otherwise it stays, on purpose.

## Left open

- No Beta mod with a mob and no `AddRenderer` in its client build was found: 86 local archives (19 client archives register entities, all call it) and a dozen Modrinth projects for b1.7.3.
  The pinned client runs take Modrinth jars only and the one fixture built from source is for 1.7.10, so there is no scenario for that case.
- Beta: no classes for Snowball, Giant, Slime, Ghast; a mod's own biome starts with empty spawn lists, where Beta gave it the game's mobs (ecology rule in `CLAUDE.md`).

## Server checks owed

```checks
check: nlanes2-redpower
suite: b173-redpower
control-log: b1\.7\.3 vanilla content
reject-log: The crafting recipe .* of a b1\.7\.3 mod failed

check: nlanes2-aether102
suite: b173-aether102
control-log: b1\.7\.3 vanilla content

check: nlanes2-ee355
suite: b173-ee355
control-log: b1\.7\.3 vanilla content

check: nlanes2-ae164
suite: fam164ae
control-log: Loading \d+ legacy mod
reject-log: IndexOutOfBounds

check: nlanes2-mc189
suite: mc189
control-log: Loading \d+ legacy mod

check: nlanes2-mc1102
suite: mc1102
control-log: Loading \d+ legacy mod

check: nlanes2-mc1112
suite: mc1112
control-log: Loading \d+ legacy mod

check: nlanes2-mek1122
suite: mekanism1122
control-log: Loading \d+ legacy mod
reject-log: shouldRefresh.*failed
```

On a client: `redpandas1144-renderer`, `tconstruct164-removed-recipe`, `minetweaker1710-furnace-remove`, `minetweaker1710-furnace-change`.

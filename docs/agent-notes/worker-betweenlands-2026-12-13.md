# Worker notes: The Betweenlands #316 and Botania #470 (2026-12-13)

Test jars (never committed): `test-mods-issues/316/TheBetweenlands-3.9.6-universal.jar` (CurseForge file 4479688), `test-mods-issues/470/Botania r1.10-364.4.jar`
(file 3330934), both in the main checkout. A client from a worktree works: copy the jar to `run-screenshots/mods/1.12.2/`, start
`SCENARIO=control NOPERF=1 EXTRA="-PshotHeap=4G" bash tools/dev/quick-shots.sh` and drive it with `tools/dev/js.sh` and `run-screenshots/control/in/*.cmd`
(`cmd /...`, `shot name`, `use`, `slot n`). BL's dimension: `execute in thebetweenlands:betweenlands run tp @s 0 120 0`. Mod classes are reachable from js through the
class loader of a shim class (`Java.type("legacyconnector.v1_12_2.net.minecraft.world.World").class.getClassLoader().loadClass(name)`).

## #316 status (items of Lipkiy34's 12-item report)

| Item | State |
|---|---|
| 1 `DeferredGenWrites` ClassCastException | fixed in code (stand-in dropped when another block is written at the position; stale attach steps skipped); not run against the dungeon (no way to place it quickly) |
| 2 spike trap sprites | `ModelLoaderRegistry` model of a `ModelResourceLocation` now lists the variant's textures; the "Failed to retrieve texture ...spike_block_active_top" warnings are gone from the client log; armed trap not looked at |
| 3 `EntityFallingBlock` | fixed in code (`World.spawnEntity` of 1.12.2: air state does not spawn, origin block removed); not run |
| 4 walls | fixed and seen in a screenshot (mud brick wall pieces connect; betweenstone wall drawn) |
| 5 Beam Origin mirror stencil | NOT looked at (needs the dungeon top; reporter could not find the cause either) |
| 6 Sludge Menace sideways | NOT looked at |
| 7 entity brightness | fixed in code (`LegacyEntityRenderer1122.lightOf`); the wall faces could not be summoned (`/summon` removes them without a wall), not seen |
| 8 held bucket fluid translucent | NOT fixed; guess: 1.12 drew items with alpha test (cutout), 1.21 item sheet blends textures of alpha 223-244; a `render_type: cutout` on the generated bucket model is the thing to try |
| 9 greatsword attack speed | fixed in code (`AttributeView1122` puts the removed foreign modifier back as the original, transient); not run |
| 10 fluid tick rate | fixed (`tickRate = viscosity / 200` as Forge) |
| 11 `title.oldgl` | not touched (reporter: possibly fixed with `render.legacyShaders`) |
| 12 multi-layer blocks | fixed and seen (Beam Lens frame + teal crystal) |
| sky inside the rift crack, pebble pile in water, rubber block from the bucket | not looked at |

## #470 Botania

Pylons (mana, natura, gaia) draw with their glow in world, in hand and in the hotbar on this tree (screenshot `pyl1`). The reporter's "pylons still missing"
most likely predates the legacy-shader commits of 2026-12-12 (15:00 to 19:00 local), which are what fixed them (the pylon renderer needs the `pylonGlow` program).
Gaia Guardian: not seen. `/summon botania:doppleganger` makes an entity that is not on the server one tick later; `EntityDoppleganger.spawn` returned false silently
for a beacon with four gaia pylons at (+-4, +1, +-4) and a Gaia Spirit (`botania:life_essence`); suspects: `world.getTileEntity(beacon) instanceof TileEntityBeacon`
(the shim's view of the vanilla beacon), `checkArena`. Next step: javap `vazkii/botania/common/entity/EntityDoppleganger` (`spawn`, `checkArena`) and check each condition from js.

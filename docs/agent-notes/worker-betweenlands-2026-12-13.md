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

## Client verification pass (second worker, 2026-12-13)

Client with Botania + Betweenlands in `run-screenshots/mods/1.12.2/`, flat world, driven from js (run js bodies that touch legacy worlds on the server thread:
`server.submit(new (Java.extend(Java.type("java.util.function.Supplier"),{get:function(){...}}))()).get()`; a legacy `World.getTileEntity` from the client thread
returns null for a vanilla block entity, which looked like a defect and is not one).

- #470 Gaia Guardian: NO DEFECT. Botania spawns it only when the item is used on the beacon while SNEAKING (otherwise the beacon opens its GUI, as in 1.12),
  the item is Terrasteel Ingot (`botania:terrasteel`, meta 4) or Gaia Spirit Ingot (`botania:gaia_ingot`, meta 14), not `life_essence` (meta 5). With four gaia pylons,
  a flat arena and a sneaking player the boss spawns (seen, `boss1.png`), the boss bar draws, the boss is a dark silhouette with the grain shader (`doppleganger.frag`),
  landmines and pixies spawn. `/summon botania:doppleganger` removes itself (no players/arena registered), as in 1.12.
- #316 item 9 confirmed: ancient greatsword attack speed 1.5 (4 - 2.5), diamond sword 1.6. Item 3 confirmed: legacy `EntityFallingBlock` spawned through `World.spawnEntity` removes
  the origin block, falls and lands as sand. Item 10 confirmed: legacy tickRate swamp 5, tar 10, rubber 7 (the legacy block flows by its own ticks; the modern
  `getTickDelay` stays 5 and is unused). Item 2 confirmed: armed spike traps (`spike_trap[meta=1]`) show their spikes (seen with an impaled cow, `spk6.png`).
- Item 8 (held bucket fluid): measured, not fixed. The fluid sprite (`swamp_water_still`) has alpha ~224 and the tint is white (`Fluid.getColor` default); the held bucket
  blends about 12 percent of the background through, which is what a blended 1.12 item draw gives too. A `render_type: cutout` would make it opaque but changes every
  legacy baked item with partial alpha; not done without a reference of the 1.12 look.
- Not examined: item 5 (Beam Origin stencil), item 6 (Sludge Menace: the entity is a tube of multipart dummies drawn by a custom renderer; a summoned one with `{NoAI:1b}` ends
  at y=0.05 near the origin, an NBT summon problem worth a look, the plain summon works), item 7 wall faces, the rift sky, the pebble pile in water. The rubber bucket places a
  spreading rubber fluid (levels 1-5 around the source) which draws as stepped terrain; whether 1.12 looked the same is unknown.

# Worker orespawn, 2026-12-13: #516 points 13-17 and #501 InventoryPlayer (code only, gate, no server or client run)

No OreSpawn jar was available on this machine (none downloadable without a CurseForge key), so nothing was run.

Fixed from code:
- 15: 1.7.10 `ItemSeedFood.onItemUse` plants the crop (vanilla rules). The 1.12.2 `ItemSeedFood` already had it.
- 17: `RendererLivingEntity.doRender` reads `shouldRenderPass` as flags: `(r & 240) == 16` calls `func_82408_c` and draws the pass again,
  `(r & 15) == 15` draws it twice more with the scrolling glint (additive, depth EQUAL, texture matrix), as 1.7.10 did.
  Not seen in a client.
- 16: the loader clears alpha 1..25 pixels (below the 0.1 alpha test) of legacy `textures/items/*.png`, so the held-item model builds
  its walls next to them. Not seen in a client; other item textures lose only pixels that were invisible under 1.7.10's alpha test.
- 14: `World.setBlock` in a generation region schedules the first fluid tick of a vanilla liquid that has an open side (1.7.10
  `onBlockAdded` did it). Source of the isolated sources not identified; this covers every generator. Not run.
- #501: `new InventoryPlayer(null)` (1.12.2) is a detached 41-slot inventory with NBT in 1.12.2's format; 1.7.10 already built a
  detached modern inventory but its NBT save/load needed a registry access from the player and failed; now legacy format.

Not fixed / left:
- 13: villagers. `StructureVillagePieces.mcc$build` already settles one villager per house (`mcc$settle`) for legacy-layout villages
  (those whose start has a chunk manager, which `MapGenVillage.Start` gives). If the reporter still sees none, check in a run whether
  `mcc$settle` finds a floor (searches ground-1..ground+2 within 3 of the piece centre, once per piece, in the chunk holding the centre)
  and whether `VillagerBridge.spawn` throws. The branch for stand-in (modern) villages spawns none, by design (modern villages bring their own).
- UltimateFishHook error, frogs/goldfish after the water-creature fix, vanilla hostiles in Mining: need the OreSpawn jar and a log.
  Hostiles come from the mod's own biome spawn lists; 1.7.10 spawned them too if the lists hold them.
- #501 point 5 (glass in held item models): not looked at.
- 1.12.2 `World.setBlock` has the same missing fluid tick; not changed.

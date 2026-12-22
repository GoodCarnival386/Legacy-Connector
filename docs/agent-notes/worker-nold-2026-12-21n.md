# nold: old152c and old164c findings of the 0.6.1 pre-flight

- old152c: Factorization 0.8.01 reads FML's private `RelaunchLibraryManager.deobfuscatedEnvironment` by name; the synthesized class lacked it. Not new since
  v0.6.0. Fixed for every synthesized Forge/FML class: `legacy/<ver>/forge-fields.txt` + `ForgeFields` (loader). Forge 1.4.7 has no such field.
- old164c: Growthcraft's archive holds 9 mod zips and has not been loaded since 063623fb9 (2026-12-07, limit of 4 inner archives). The suite now names the inner
  zips; unpack `Growthcraft-01-19-2014_2.zip` into a searched `test-mods-*/1.6.4` folder.
- Open: fields 1.4.7-1.6.4 mods read by name that hand-written shim classes lack (the scan matched names in constant pools, so check each use first):
  `GameData.modObjectTable`/`idMap`, `GameRegistry.fuelHandlers`, `VillagerRegistry.newVillagerIds`, `ForgeHooks.toolEffectiveness`,
  `FluidContainerRegistry.containerFluidMap`/`emptyContainers`/`filledContainerMap`, `KeyBindingRegistry.keyHandlers`, `FMLCommonHandler.scheduledClientTicks`,
  `FMLModContainer.eventBus`, `FMLDeobfuscatingRemapper.classNameBiMap`, `RelaunchClassLoader.cachedClasses`.

## Server checks owed

Command for both: `SEARCH_EXTRA="<this worktree>/test-mods-nold;test-mods-preflight" bash tools/dev/verify.sh old152c old164c` (`test-mods-nold/1.6.4` holds the nine
unpacked Growthcraft zips; worktree `agent-a413f87994584abaf`).

- old152c, jar `test-mods-audit/1.5.2/Factorization-0.8.01.jar`. Expected: 0 failed mods (was 3), no `miss_reflection` for `deobfuscatedEnvironment`, more than
  9 blocks and 310 items (the baseline's 15 and 402 may come from another Factorization build). Control: the other mods' content, unchanged from the pre-flight run.
- old164c. Expected: 142 blocks, 522 items, 51 entity types, the same 2 failed mods (alchemymod, MinorAlchemy). Entities alive should return to about 21; if it
  stays near 14, Growthcraft does not explain that number. Control: without the nine zips 112 / 469 / 50, as in the pre-flight run.

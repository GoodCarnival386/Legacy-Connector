# Thaumcraft 4 addon API for Thaumaturge

This optional NeoForge mod answers the Thaumcraft 4.2.3.5 public API (`thaumcraft.api`) that translated Forge 1.7.10 addons call with the native Thaumaturge (the Thaumcraft 6 port for NeoForge 1.21.1), the way `examples/thaumaturge-tc6-api` does for 1.12.2 addons. It is a standalone build (the root Gradle build does not include it). Its jar holds only its own code: no Thaumcraft class is committed or packaged.

## Install

1. Put this jar, Thaumaturge (with Curios and Lithostitched) and Legacy Connector in `mods/`.
2. Put your own Thaumcraft 4.2.3.5 jar in `mods/1.7.10/api/`. It is translated at launch and never loaded as a mod; the classes listed in `META-INF/legacyconnector/legacy-classes.txt` (`thaumcraft/api/**`) are added to this provider (loader `LegacyApiDonors`).
3. Put the Thaumcraft 4 addons in `mods/1.7.10/`.

| Pack contents | What happens |
|---|---|
| Thaumaturge + this provider + Thaumcraft 4 in `mods/1.7.10/api/` | Addons use the API through Thaumaturge (below). Thaumcraft 4's own content does not exist. |
| Thaumcraft 4 in `mods/1.7.10/` (no Thaumaturge) | Today's hosted mode: the real Thaumcraft 4 runs unchanged. |
| Thaumaturge and the real Thaumcraft 4 in `mods/1.7.10/` | The provider stands down (`legacyconnector-legacy-api-for`): two Thaumcrafts run side by side, each with its own content. Use `bridges.thaumcraft1710.enabled=false` or remove one for a single Thaumcraft. |

`bridges.thaumcraft1710.enabled=false` switches the bridge off.

## Build

```sh
./gradlew apiJar bundleJar    # at the repository root: gives build/libs/*-runtime-only.jar
./gradlew -p examples/thaumaturge-tc4-api build \
  -PtranslatedTc4=/path/to/Thaumcraft-1.7.10-4.2.3.5.jar.translated.jar \
  -PlegacyRuntime=/path/to/build/libs/legacyconnector-...-runtime-only.jar \
  -PthaumaturgeJar=/path/to/thaumaturge-1.21.1-NeoForge-1.1.1.jar
```

The translated Thaumcraft jar comes from `./gradlew checkLegacyMod -PkeepDir=<dir> -PlegacyJar=<Thaumcraft jar>`. All three jars are compile-only.

## What maps

| Thaumcraft 4 API | Thaumaturge |
|---|---|
| `getObjectAspects`, `generateTags` | the item aspect index; aspects keep their tag (`Tc4Aspects` in the main build maps TC4 tags to native ones; the fifteen compounds Thaumaturge dropped are split into native components) |
| `registerObjectTag` of addon items | `data/thaumaturge/data_maps/item/base_aspects.json` (data pack) |
| `addArcaneCraftingRecipe`, `addShapelessArcaneCraftingRecipe` | `thaumaturge:arcane_workbench_shaped` / `_shapeless` recipes (vis = sum of the primal costs, no crystals, no research gate) |
| `addCrucibleRecipe` | `thaumaturge:crucible` recipes |
| `addInfusionCraftingRecipe` | `thaumaturge:infusion` recipes (instability kept) |
| `addWarpToPlayer`, `addStickyWarpToPlayer` | `WarpHelper.addWarp` (normal, temporary, permanent) |
| `isResearchComplete` | native completion when the key resolves (`Tc4ResearchKeys`); research an addon registered itself counts as known |
| `consumeVisFromWand`, `consumeVisFromWandCrafting`, `consumeVisFromInventory` | vis stored in Thaumaturge wands (`WandAccess`), taken from the first wand that holds the whole cost |
| `hasDiscoveredAspect`, `getDiscoveredAspects` | every aspect counts as discovered |
| tiles implementing `IEssentiaTransport` | `EssentiaCapabilities.TRANSPORT` capability (`Tc4Addon`) |

Not mapped, answering with a safe default and listed once in the log (`Thaumcraft 4 bridge: ...` line at load complete): `generateVisEffect`, `getStackInRowAndColumn`, `registerEntityTag`, `addInfusionEnchantmentRecipe`, infusion recipes with an NBT output, `ResearchItem` entries (kept in the API's own lists), addon aspects that Thaumaturge does not have, recipes whose items belong to Thaumcraft 4 itself, wand caps, rods and foci of addons.

Thaumcraft 4's internal classes (`thaumcraft.common.*`, `thaumcraft.client.*`: `ConfigItems`, `ConfigBlocks`, `ItemWandCasting`, `Thaumcraft.proxy`, ...) are not bridged. An addon that uses only `thaumcraft.api` (Witchery) links and loads on a headless server; one that touches the internals (Automagy, Forbidden Magic, Thaumic Exploration and most others) fails in its preInit with `NoClassDefFoundError` for the internal class and is disabled, and the log says so. Only the main-build unit tests and a headless server start were run; nothing was checked in a client.

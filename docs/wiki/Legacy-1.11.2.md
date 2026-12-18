# Legacy 1.11.2 (Forge 13.20.x): status, translation and results

Minecraft 1.11.2 support, pulled forward by the maintainer on 2026-12-13 as the first step back towards 1.8.9 (order 1.11.2, 1.10.2, 1.9.4, 1.8.9). Back to [Home](Home.md).
Design and measurements before the work: [Legacy 1.11.2 estimate](Legacy-1.11.2-Estimate.md).
Status: **alpha, on by default (`versions.minecraft1112=false` turns it off)**. Offline link checks and headless server runs only; nothing on this page was played in a game client.

## What it is

Not a new shim. A 1.11.2 jar is a **source version** (`LegacyVersion.V1_11_2`, `LegacyJar.sourceVersion`): it is translated and hosted as a 1.12.2 jar (`LegacyJar.version`
stays `V1_12_2`, same shim, same platform), with the 1.11.2 names, signatures and calls rewritten first. Recognition (`Mc1112Jars`): the folder `mods/1.11.2/`, a declared
version (`mcmod.info` `mcversion`, `@Mod(acceptedMinecraftVersions)`), or class evidence when nothing is declared.

## What the forward layer translates

| Table / class | What it does |
|---|---|
| `McpMappings.forVersion(V1_11_2)` | chains `mcp_stable:32-1.11` under the 1.12.2 names (SRG ids are shared; extracted at build time, never committed). Fields 1.12 renamed (`EntityDragonPart.entityDragonObj` -> `MultiPartEntityPart.parent`) follow through their SRG id. |
| `forward/1.11.2/class-renames.tsv` | classes 1.12 moved or renamed (`IForgeRegistryEntry`, `VertexBuffer` -> `BufferBuilder`, `ChunkProviderSettings`, `EntityDragonPart` -> `MultiPartEntityPart`, ...). |
| `forward/1.11.2/bridge-methods.tsv` | methods whose signature changed. A mod's old-signature override gets a bridge with the 1.12 signature (`getSubItems`, `getSubBlocks`, `addInformation`, `getDrops`, `createIcon`, `GuiButton.drawButton`, `Entity.getBrightness`, `moveRelative`); calls of the old form on shim types are rewritten to the new one (the boolean "advanced tooltips" flag becomes an `ITooltipFlag`, a dropped parameter such as the partial ticks of `getBrightness` is left out, a new one gets its default). |
| `forward/1.11.2/call-redirects.tsv` | calls 1.12 removed: `GameRegistry.register`, recipes registered in code, `CraftingManager.getInstance().addRecipe`, super calls of the overridden 1.11 hooks. Runtime: `v1_11_2/bridge/Redirects1112`. |
| 1.12.2 shim, 1.11 members | members 1.12 removed live on the shim (as 1.7.2's do on the 1.7.10 shim): `EnumDyeColor.getMapColor`, `ItemTool.getToolMaterial`, `IRecipe.getRecipeSize` (default), `ShapedOreRecipe.getInput()` (`Object[]`: stack, ore stacks or null), `ShapelessOreRecipe.getInput()`, the 3-argument `ForgeEventFactory.onPlayerBlockPlace` (main hand), `AttachCapabilitiesEvent.Entity/Item/TileEntity/World` (the layer posts these, so listeners of the generic event and of the 1.11 subclasses both see it). |

### Achievements

1.12 replaced achievements with advancements. The 1.11.2 achievement API (`Achievement`, `AchievementList` with its UPPER_CASE vanilla tree, `IStatStringFormat`,
Forge's `AchievementPage`) lives on the 1.12.2 shim, and the mods' achievements become generated advancements exactly as 1.7.10's do
(`v1_7_10/bridge/Achievements1710`, shared generator):
one tab per achievement page, parent chains kept, the advancement awarded when the mod's code calls `EntityPlayer.addStat(achievement)` (`v1_11_2/bridge/Achievements1112`),
the game's toast and chat line in place of the old banner. `StatisticsManager(Server).hasAchievementUnlocked` / `canUnlockAchievement` read the player's record; a vanilla
achievement counts as earned when its modern advancement is (a mod achievement below "Getting Wood" can be earned). Not translated: the old achievement screen
(`GuiAchievements`: the advancements screen shows them), `StatisticsManagerServer.getProgress`/`setProgress` (progress objects), and on a client
`hasAchievementUnlocked` answers false (the record is on the server).

## Results (offline probe, 2026-12-18)

61 jars (most downloaded 1.11.2 Forge projects on Modrinth plus their dependencies), `tools/compat/probe.py <dir> --mc 1.11.2 --dry-run`, before the fixes of 2026-12-18:
46 link, 3 unresolved, 4 missing a dependency, 4 obsolete (engine mods), 4 not legacy.

- Unresolved: CodeChickenLib 1.11.2 (netty 4.0's `ByteBuf.forEachByte(ByteBufProcessor)`; 1.21 ships netty 4.1, which has only `ByteProcessor`), Draconic Evolution
  (Brandon's Core built against another CoFH energy API), ReplayMod (a mixin into `Minecraft`).
- The fixes of 2026-12-18 (achievements, old-signature calls, the 1.11 members above, `EntityDragonPart`) address the stubs found in 3 to 14 jars each.
- Still open: `ShapedRecipes.recipeItems` read as `ItemStack[]` (9 jars; 1.12 holds `Ingredient`s, a field access needs a rewrite of its own), `Items.ENCHANTED_BOOK`
  typed `ItemEnchantedBook` (7; 1.12 types it `Item`), `GameData.getItemRegistry` (3), CoFH's `IEnergyTransport$InterfaceType` (not an enum in the 1.12 build).

## Testing

Jars in `run-subtest/mods/1.11.2/` (test jars: `test-mods-1112/`, gitignored), suite `tools/dev/verify.sh mc1112`, offline probe `tools/compat/probe.py <dir> --mc 1.11.2`.

## What 1.10.2 adds on top

See the closing section of the [estimate](Legacy-1.11.2-Estimate.md): `ItemStack` null-as-empty, `stackSize` as a field, the stack parameters of `onItemUse` /
`onItemRightClick`, and `NonNullList` as a plain `List`.

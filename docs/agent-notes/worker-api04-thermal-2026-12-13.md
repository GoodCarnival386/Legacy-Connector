# Worker notes 2026-12-13: Addon API 0.4 and Thermal ore generation

Branch: `worktree-agent-ae5e74802232bc6b4` (worktree `.claude/worktrees/agent-ae5e74802232bc6b4`).

## Task B: Addon API 0.4 (requests R1, R2, R3 of Legacy-Connector-Extras `docs/api-requests.md`)

`LegacyApi.API_VERSION` is "0.4". Additions only; one behavioural note: `LegacyPhase` has a new constant `INTER_MOD` between `DISCOVERED` and
`REGISTERED` (an exhaustive `switch` over the phases in an add-on needs a case; `runWhen(REGISTERED, ...)` and the other uses are unaffected).

### R1 `org.kylepitcock.legacyconnector.api.LegacyOreDictionary`

```java
public static List<String> names(LegacyVersion version);                    // sorted, names with at least one stack
public static List<ItemStack> stacks(String oreName, LegacyVersion version); // modern stacks, wildcard -> damage 0, no duplicates, count 1
public static List<String> namesOf(ItemStack stack);                          // empty for vanilla / modern items
public static Optional<ResourceLocation> iconOf(ItemStack stack);            // "domain:name" of setTextureName (1.4.7-1.7.10 only)
```

Versions: 1.7.10, 1.6.4, 1.5.2, 1.4.7, 1.2.5 share ONE dictionary (the 1.7.10 shim's), so each answers the same list; 1.12.2 has its own;
1.20.1 and Beta 1.7.3 answer empty. Differences from the request: `names`/`stacks` return what the version's dictionary holds, which includes
the layer's own entries for vanilla and modern ore blocks (the mods see those too; a per-mod filter is not possible, the registrations do not
record the registering mod). `iconOf` is empty for 1.12.2 (textures are named in model files, not in code). `namesOf` answers by the version
of the stack's owner (`LegacyApi.versionOf`), through the version's `getOreIDs` (so it also includes names derived from modern tags).
Implementation: `api/internal/OreViews`.

### R2 `LegacyToolMaterials`

```java
public record Material(String name, int harvestLevel, int uses, float efficiency, float damage, int enchantability, ItemStack repairItem) {}
public static List<Material> of(LegacyVersion version);
```

As requested. Vanilla materials come first (WOOD, STONE, IRON, EMERALD or DIAMOND, GOLD), then additions in enum order (`EnumHelper`).
`repairItem` is `ItemStack.EMPTY` when none is set (not null). 1.4.7 to 1.7.10 share the 1.7.10 enum; Beta (fixed vanilla enum) and 1.20.1 (native
`Tier`) answer empty. Implementation: `api/internal/ToolViews`.

### R3 `LegacyAddon.onLegacyInterMod` (shape differs slightly from the request)

```java
// LegacyAddon
default void onLegacyInterMod(LegacyImc imc) {}
// LegacyImc (interface, implemented by the core)
boolean send(String targetLegacyModId, String key, String stringValue);
boolean send(String targetLegacyModId, String key, CompoundTag nbt);
boolean send(String targetLegacyModId, String key, ItemStack stack);
```

Differences: the methods return `boolean` (true = queued for a loaded legacy mod; false = unknown/failed target, Beta, or the phase has ended) instead
of `void`; a new phase `LegacyPhase.INTER_MOD` (the request's "new phase boundary") plus a mod-bus event `event.LegacyInterModEvent` (`imc()`) and
`runWhen(INTER_MOD, ...)` work too. `LegacyImc` is only valid during the phase. Messages are queued after the legacy mods' own, delivered per mod in the
mod's normal IMC step (after every init, before any postInit); sender id is `"legacyconnector"`. Target = legacy id as declared or the NeoForge id.
Forge 1.20.1 targets get a NeoForge `InterModComms` message. Hook: `LegacyLifecycle.runPhases` calls `AddonHost.enter(INTER_MOD)` right before
`phase(mods, "imc", ...)` (and between `DISCOVERED` and `REGISTERED` in the 1.20.1-only path). Core: `CrossImc.deliverFromAddon` (works with
`crossVersion` off), `api/internal/ImcSender`.

`LegacySupport` has four new features (`ORE_DICTIONARY_VIEW`, `ORE_ICON`, `TOOL_MATERIALS`, `INTER_MOD_MESSAGES`); the doc table in `docs/wiki/Addon-API.md`
is regenerated. Tests: `src/test/java/.../api/Api04Test.java`, `LegacySupportTest`, `ApiSignatureTest`.

Not tried in a game with a real add-on or the real mods (IMC delivery to a hosted mod, repair items of mod materials).

## Task A: Thermal ore generation

Issues #311 (1.12.2) and #293 (1.7.10) share one defect for the heights; the textures are 1.12.2 only.

### Ore heights (fixed, not verified in a game)

Cause: not a bug of the conversion but the documented cost of `deepLayer.mode = shifted` (World-Generation.md, "The deep layer"): every ore a legacy
generator places is written by a second run of the generator whose legacy y=0 sits at the world bottom (-64), so ore heights were the mod's numbers - 64.
The reporter's guess is exactly right: Thermal copper 40-75 and `copper_high` 48-96 (from `assets/thermalfoundation/world/01_thermalfoundation_ores.json`)
landed at -24..32. Tin 20-55, silver 5-30, lead 10-35, nickel/platinum/iridium 5-25 land at -44..-9 and below, i.e. in deepslate, which is why only copper
(the only ore reaching above modern y=0) had a stone variant in the screenshots.

Rule decided (documented in World-Generation.md, Configuration.md, new key `deepLayer.keepAboveY`, default 64): legacy y < 64 (below sea level) is
bedrock-relative and shifted down by 64 as before; an ore written at legacy y >= 64 (hills and mountains) keeps its own height (legacy y = modern y). Both
come from the two runs of the same generator (same random sequence), partitioned by the ore's legacy height: shifted pass keeps ore writes below the
pivot, normal pass keeps those at or above it. The partition is in `World.mcc$refuseOrePartition` (1.12.2, new 4-arg overload, old 3-arg kept for the
test) and `World.mcc$splitDrops` (1.7.10, `if (shifted)` branch); `LegacyConfig.deepKeepAboveY()`. A vein that straddles y=63/64 is cut there (about one
in seven veins of a copper-like 8-block cluster at heights spanning the pivot); that is the price, `deepLayer.keepAboveY=1000` restores the old behaviour.
Not changed: ores meant for legacy 0-63 (tin, silver, lead ...) stay in -64..-1 (deepslate variants). If the maintainer wants some of them in the stone
band too, `deepLayer.mode = split` (1.7.10 only, spreads the 0-63 band over -64..63) or a data pack moving the shifted feature are the existing tools; a
different default is a design decision I did not take.

Test: `ChunkOreView1122Test.oresAtOrAboveLegacySeaLevelStayWhereTheModPutThem` (the partition truth table). Not run: a server with the Thermal jars (a headless
ore probe, `tools/dev/ore-probe.sh`, is the check: copper should now reach modern y=96, count per chunk unchanged). The 1.7.10 branch is the same two-line
change but has no unit test (the method needs a generation region).

### Textures (1.12.2; fixed in code, unit-tested on a synthetic strip, not seen in a client)

Cause: Thermal's `ore_fluid_*` textures are animation strips (16 x 16*n with a .mcmeta) and have "ore" in their names. `TextureModernizer` (which replaces
old vanilla backgrounds under mod painting; netherrack, end_stone, sand, red_sand and gravel are all in its fingerprint table) skipped both: animated
textures (a .mcmeta next to the png, and non-square images) and ore-named ones (those belong to `OreBackgrounds`, which only runs for the 1.7.10 family in
`Assets1710`, so nothing modernized 1.12.2 ore textures at all; stone ores of 1.12.2 had the old stone too).
Fix: `TextureModernizer` classifies and applies animation strips frame by frame (`classify(path, png, skipOres)`, `scan(zip, skipOres)`, VERSION 2 so the
cached scans are redone); `ModernizedTextures` scans the ore-named textures of 1.12.2 jars (`modernizesOres`: all mods of the file are 1.12.2 and
`oreBackgrounds.enabled`/the keep flag are not off; a host set to `legacy` for stone, netherrack or endStone is honoured) and copies the .mcmeta next to
a replaced strip (the pack that provides a texture provides its animation data). Effect: energized netherrack, resonant end stone, both oil sands and, as
a consequence, every 1.12.2 ore on stone get the modern background; 1.7.10 behaviour unchanged. Limits: a custom `oreBackgrounds.stone = <texture>` host is not
applied to 1.12.2 (the modern stone is used); gravel is replaced like any base (the reporter could not tell).

Oil sand in deepslate: not a defect. The mod's JSON (`02_thermalfoundation_oil.json`) lets the `oil_sand` geode and `oil_sand_clathrate` replace sand,
sandstone AND stone at heights 10-80 under SANDY biomes; with the shift that is -54..16, i.e. deepslate level (the deepslate variant is made by TwinOres).
Red oil sand in Badlands: not a defect either. `thermalfoundation:ore_fluid` has the type `crude_oil_red_sand`, but none of the three world files
(`01_ores`, `02_oil`, `03_clathrates`) generates it, so the original mod never placed it (it is only a block; the oil sand generator in a Badlands, which
is SANDY in the 1.12 dictionary, places the ordinary oil sand). `oil_shale_clathrate` does use MESA and the dictionary has it.

### Can #293 be closed

The reporter confirmed every other 1.7.10 point (icon flicker, Augment screen, state loss, Florbs, buckets, covers, furnace) in his posts of 2026-12-13 and
the only thing left he named was the ore height. Once the nightly with this fix is retested for the ore heights (copper to 96) it can be closed; the
tin/lead/silver being deepslate-only (see above) is the documented rule and should be explained in the comment, not left as a surprise.

## What is left

- Server check of the ore heights with Thermal Foundation 1.12.2 (`test-mods-issues/311/ThermalFoundation-1.12.2-2.6.7.1-universal.jar` in the main checkout,
  needs CoFHCore, CoFHWorld, CodeChickenLib, RedstoneFlux next to it) and of the 1.7.10 jar; client look at the oil sand and netherrack textures.
- Decide whether 0-63 ores should also appear in the stone band (see above).

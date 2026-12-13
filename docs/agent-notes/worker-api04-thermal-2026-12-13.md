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

(see the end of this file; filled in as the work goes)

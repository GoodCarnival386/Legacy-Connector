# Legacy 1.18.2 (alpha, started)

Forge 1.18.2 mods (Forge 38 to 40) run through the Forge 1.20.1 pipeline: a 1.18.2 jar is translated in place with the 1.18.2 to 1.19.2 tables
(**forward stage B**), then with the 1.19.2 to 1.20.1 tables (stage C, [Legacy-1.19.2](Legacy-1.19.2.md)), then exactly like a 1.20.1 jar (stage D,
1.20.1 to NeoForge 1.21.1). There is no shim of its own: what Forge 40 had and Forge 41 to 43 removed is a set of layer classes and helpers in
`org.kylepitcock.legacyconnector.v1_18_2`. The plan and the measurements behind it are in [Legacy-1.18.2-Estimate](Legacy-1.18.2-Estimate.md).

Status: plumbing, stage B tables and the adapters are built and unit tested. A dedicated server with the whole ATM 7 pack (its original 1.18.2
jars) gets through mod loading and into data pack loading, but does not start yet (2026-12-15). **Nothing has been played in a game client.**

## How a jar is recognised

`loader/.../Mc1182Jars` (asked by `LegacyJarInspector` before `Mc1192Jars`: a wide-range 1.18.2 jar also matches 1.19.2's class markers). A
`mods.toml` jar is a 1.18.2 jar (`LegacyJar.version` = `V1_20_1`, `LegacyJar.sourceVersion` = `V1_18_2`) when

- its `minecraft` range contains a 1.18 version and no 1.19 or 1.20 one (`[1.18.2,1.19)`, `[1.18,1.19)`, `1.18.2`; 1.18 and 1.18.1 jars come along);
- it needs Forge 38 to 40 and has no range or one over several versions (`[1.18.2,)`), unless its classes use API added in 1.19 or later;
- nothing settles it, but the classes use API 1.19 removed or SRG ids only 1.18.2 has, or the file sits in `mods/1.18.2/`.

Forge 41 and later is never 1.18.2. Switch: `versions.minecraft1182` (default `true`; [Configuration](Configuration.md)), system property
`-Dlegacyconnector.mc1182=true/false` wins. The translation cache key carries the source version, so switching re-translates.

## The pipeline

- `ForwardStage.B_1182` (tables in `loader/src/main/resources/legacyconnector/forward/1.18.2/`) runs before `C_1192` and `D_1201`;
  `Mc1201Tables.forSource("1.18.2")` composes B, C and D. Class and member renames are composed; for calls, fields and lambdas the earlier stage's
  row wins on the same key; bridges and overrides of every stage apply. Rows are keyed by the final (host) names.
- SRG names: the 1.18.2 SRG to Mojang table (built at build time, never committed) sits under the 1.19.2 and 1.20.1 ones, with its identity changes
  (an SRG id that names another member in a later version keeps its 1.18.2 name).
- `forge-classes.tsv` renames Forge 40 classes to their Forge 43 names, or to a layer class (`hand` rows), or to `java/lang/Object`
  (`IForgeRegistryEntry`: its erasure in every descriptor). `Forge1201Transformer.mapClass` asks it first.
- `mc-uninterfaces.txt` / `mc-interfaces.txt`: classes that were interfaces and are classes now, and the reverse (`CraftingContainer` became an interface in 1.20).
- `Random1182Pass`: `java.util.Random` parameters of Minecraft methods became `RandomSource`; calls, overrides and lambdas are converted where the host
  method takes a `RandomSource` (also when only a stage's call table knows the `RandomSource` form).
- `ModelData1182Pass`: mods' own model data classes (see below).
- `mc-bridges.tsv` `self:`/`mark:` rows may name a full class (`org/.../v1_18_2/...`), so the stage keeps its helpers in its own package.

## What the adapters cover

| Forge 40 API | On NeoForge 1.21.1 |
|---|---|
| Text components (`TextComponent`, `TranslatableComponent`, ...), `sendMessage(Component, UUID)` | stand-ins over `Component`; chat types |
| `ForgeRegistryEntry`, `getRegistryName`/`setRegistryName`, `RegistryEvent.Register<T>`, `IRegistryDelegate` | names kept per object, the registry answers otherwise; the event is posted per hosted mod during NeoForge's `RegisterEvent`; one delegate per entry |
| `ClientRegistry` (key mappings, block entity renderers) | drained in the matching NeoForge events |
| `IModelData`, `ModelDataMap`, `EmptyModelData` | `ModelData` (a mutable `setData` writes the instance's own map) |
| `getQuads(state, side, Random, data)` overrides | the 1.21.1 `getQuads` bridge records the render layer; `MinecraftForgeClient.getRenderType()` answers it |
| `TextureStitchEvent.Pre` | posted while the client resources load; the sprites become `single` sources of the atlas definitions |
| `ModelRegistryEvent`, `ForgeModelBakery.addSpecialModel` | posted in `ModelEvent.RegisterAdditional`; special models are standalone models |
| `RenderLevelLastEvent` | posted at `RenderLevelStageEvent` `AFTER_LEVEL` |
| `MinecraftForgeClient.registerTooltipComponentFactory` | queued until NeoForge's tooltip factory event, afterwards added to its table |
| `FluidAttributes` (+ `Builder`, `Water`) | a NeoForge `FluidType` made from the attributes, registered under the fluid's id; `createAttributes()` overrides get a `getFluidType()`; client extensions ask the attributes; fluid textures go into the block atlas |
| `BiomeLoadingEvent`, `Biome.BiomeCategory`, `BiomeDictionary` | the event is posted from a biome modifier of the layer (add phase); categories and dictionary types are read from `minecraft:is_*` and `c:is_*` biome tags |
| `GlobalLootModifierSerializer`, `LootModifier.doApply(List)` | a registered serializer becomes a map codec of the loot modifier registry; the list result is bridged |
| `OverlayRegistry`, `IIngameOverlay`, `ForgeIngameGui`, `RenderGameOverlayEvent` | slot layers next to NeoForge's vanilla GUI layers draw the overlays; the events are posted from NeoForge's GUI events |
| `ModelLoaderRegistry`, `IModelLoader`, `IModelGeometry`, `IModelConfiguration` | NeoForge geometry loaders (registered at every model reload; one registered late is added to the reload in progress); a geometry bakes through `IUnbakedGeometry` with a configuration view over the baking context |
| `ModelBakery` passed to `bake`/`getMaterials`, `BlockModel.bake(ModelBakery, ...)`, `new ItemOverrides(ModelBakery, ...)` | 1.19.3 bakes through a `ModelBaker`: the layer keeps the baker of the bake in progress per thread and the bakery calls reach it; a mod's own `UnbakedModel` keeps its old methods and gains `bake(ModelBaker, ...)`/`resolveParents` |
| A mod's own `IModelData` class | `IModelData` is the final `ModelData` class since Forge 41: the class implements `LegacyModelData1182` instead and travels inside a `ModelData` (`ModelData1182Pass` of the loader boxes it at returns, last call arguments and field writes, unboxes it before casts and `instanceof`) |
| A mod's own `Tag.Entry` kind (an entry type other mods' tag files use, `"type": "<mod>:<kind>"`) | `Tag.Entry` is the class `TagEntry` since 1.19: a mod class that implemented it (and extended nothing else) extends `LegacyTagEntry1182` (`mc-uninterfaces.txt`, second column), a `TagEntry` whose 1.21.1 `build` calls the mod's 1.18.2 `build` (tags handed over as 1.18.2 `Tag`s); its dependency and `verifyIfPresent` overrides keep their names. A tag file 1.21.1 cannot read is read value by value through `Tag.Builder.parseEntry` (`TagBuilder1182.parseEntry`, where such mods inject); an entry whose `build` throws adds nothing and is logged once. Not covered: such entries in a NeoForge `remove` list (copied as plain entries), writing them with `TagEntry.CODEC` |
| 1.19.2-shaped calls (`renderStatic`, `drawInBatch`, `readBlockState`, `isValidBonemealTarget`, sound event holders, ...) | rows in the 1.18.2 tables (also reported to the 1.19.2 work) |
| `Options` fields (`graphicsMode`, `guiScale`, `renderDistance`, `fov`, ...) | 1.19 made them `OptionInstance`s: reads and writes go through the 1.16.5 helpers (`Options1165`; 1.18 kept 1.16's field types), `simulationDistance` and `setSoundCategoryVolume` through `v1_18_2/client/Options1182` |
| API that lasted from 1.16 to 1.18 (`LootTable.getRandomItems(LootContext)`, sound instances without a `RandomSource`, `Style.setUnderlined`, `LocalPlayer.chat`, `handlePerspective`, ...) | the stage A1 rows of 1.16.5 (`forward/1.16.5/mc-calls.tsv`, `mc-bridges.tsv`), which 1.17.1 and 1.18.2 jars do not pass, are repeated in stage B for the calls a 1.18.2 jar left unresolved |
| `ItemUsedOnBlockTrigger` | renamed `ItemInteractWithBlockTrigger` (1.19), which stage C maps onto `ItemUsedOnLocationTrigger` |
| `FriendlyByteBuf.writeCollection`/`readList`/`readCollection`/`writeMap`/`readMap`/`writeOptional`/`readOptional` with `BiConsumer`/`Function` element codecs | same wire format; the mod's lambdas are adapted to 1.21.1's codec interfaces (`v1_18_2/migrate/Buffers1182`) |
| A mod's `Level` subclass (`Level.<init>` without `maxChainedNeighborUpdates`) | the game's default is passed; stage C adds the registries |
| Short `gameEvent` overloads (`Level.gameEvent(event, pos)`, `(source, event, target)`, `Entity.gameEvent(event, pos)`, ...) | the full form they called (`GameEvents1182`) |
| `GameEvent` constants 1.19 renamed (`FISHING_ROD_CAST`/`REEL_IN`, `ELYTRA_FREE_FALL`, `PISTON_EXTEND`/`CONTRACT`, `RING_BELL`, `ENTITY_KILLED`, `DRINKING_FINISH`, `BLOCK_PRESS`/`UNPRESS`/`SWITCH`/`UNSWITCH`, `DISPENSE_FAIL`, `MOB_INTERACT`) | the event 1.21.1's vanilla code emits at the same place (`ITEM_INTERACT_START`/`FINISH`, `ELYTRA_GLIDE`, `BLOCK_ACTIVATE`/`DEACTIVATE`, `BLOCK_CHANGE`, `ENTITY_DIE`, `DRINK`, `ENTITY_INTERACT`), checked against the 1.21.1 classes |
| `AnvilRepairEvent.getItemResult`/`getItemInput`/`getIngredientInput`, `BlockEntity.getTileData`, `Entity.eyeBlockPosition`, `ColumnPos(BlockPos)`, `ICondition.IContext.getTag` | the 1.19+ names (`getOutput`/`getLeft`/`getRight`, `getPersistentData`), the floored eye block, `ColumnPos(x, z)`, the context's holders as a 1.18 `Tag` |
| `NoiseSettings` with 1.18's `NoiseSamplingSettings`, `NoiseSlider`s and `TerrainShaper` (`NoiseSettings.create`, `overworldNoiseSettings`, `NoiseRouterData.overworld(settings, ...)`, `nether`, `end`, ...) | stand-ins kept beside the 1.21.1 record (`v1_18_2/world/Noise1182`); the router builders rebuild 1.21.1's routers with the settings' own slides (lerps on clamped y gradients), base 3D noise (sampling per cell) and terrain shaper (vanilla settings give vanilla's numbers). Not covered: a terrain shaper built from a mod's own splines, seeded `NoiseRouter`s |
| 1.18.2 `noise_settings` files (router plus `sampling`/`top_slide`/`bottom_slide` in `noise`, no `spawn_target`) | loader `NoiseSettings1182`: the overworld's spawn target (1.18.2 used it for every dimension), `slide` as the file's slides, `old_blended_noise` with the file's sampling; `terrain_shaper_spline` is counted (`noise_settings_1182_spline`), not converted |
| 1.18.2 disks (`state`, `targets`), `leave_vine` without a probability, a dimension's inline 1.18.2 noise settings | loader `Worldgen1182`: a rule-based provider and a `matching_blocks` target (1.18.2 matched by block; sand and red sand keep their sandstone over air, gravel's 1.18.2 sandstone is not kept), 1.18.2's chance of 1 in 4, the settings converted as above |
| A sapling made without a tree grower (it grows its own trees) | a grower without features |
| A renamed vanilla enum's own `valueOf` (`AttributeModifier.Operation.valueOf("ADDITION")`) | the 1.20.1 rename table, as for `Enum.valueOf` |
| `LootPool` entries read by reflection | arrays, as Forge 40 kept them (only Forge 36 had patched them into lists) |
| `NoiseGeneratorSettings` (10 arguments), `NoiseBasedChunkGenerator`/`ChunkGenerator` constructors with registries and a seed, `seed`, `withSeed`, `defaultBlock`, `globalFluidPicker`, `new Beardifier(StructureFeatureManager, ChunkAccess)` | 1.21.1's forms (`ChunkGenerators1182`): the world's seed, the same generator, the beardifier of the chunk's structures |
| `StructureFeature.bootstrap()`, `((ConfiguredStructureFeature) structure).config` over any registered structure | empty, as in 1.18.2; `Structures1182.configOf` (a configuration of its own, equal to no mod's, for a vanilla or native structure) |
| A 1.18.2 structure whose start or piece code throws | left out of that chunk, logged once per structure (a chunk task that throws is never finished, and the server waits on it) |
| `Tag` as 1.18.2 had it (a class: `Tag.empty()`, `new Tag(values)`, `getValues()`), `TagManager.LoadResult.tags()` | the shared `Tag1171` stand-in is an interface, so the calls go through `Tags1182`; the load result's holder collections are seen as 1.18.2 tags |
| The vanilla tag classes' `create(String)` / `bind(String)` (`BlockTags`, `ItemTags`, `EntityTypeTags`, `FluidTags`, `GameEventTags`, `BiomeTags`, `ConfiguredStructureTags`) | 1.18.2 parsed the name, so a mod's own `"mod:name"` tag works; 1.21.1 puts every name under `minecraft`, which fails on a namespaced one. The calls go to `Tags1182.<kind>Tag`, which parses it |
| `instanceof IForgeRegistryEntry` on an entry not yet registered (an entity type, block entity type, recipe serializer, biome or feature a library holds until its event) | every Forge 40 registry class extended `ForgeRegistryEntry` (`RecipeSerializer` extended the interface), so an instance of a 1.18.2 Forge registry's entry type, or of a class that extended `ForgeRegistryEntry`, is an entry before it is registered (`Registry1182.isRegistryEntry`). Libraries that filter pending entries this way (LibX) register them all |
| `ForgeRegistries.BIOMES.getKey` / `getResourceKey` of a biome registered in code before any world | answered from the mods' entries registered so far, the reverse of `getValue` (`BuiltinRegistries1192.keyBeforeWorld`) |
| `getRegistryName()` of an enchantment from `ForgeRegistries.ENCHANTMENTS.getValue` | the wrapper of a data-driven enchantment answers its own id (recipes that name enchantments) |
| `Holder.Reference.getType()` (a mod binds the intrusive holder of an item its block built and it leaves out, so the freeze passes) | 1.19.3 kept the type as a private field: `HolderSets1192.referenceType` reads it (rows of stage C, so 1.19.2 mods get it too). The freeze of 1.18.2 and 1.19.2 failed only on unbound intrusive holders, 1.21.1's on every unregistered one: an object of a translated mod whose holder the mod bound itself is left out at the freeze, not put on the mod as a failure |
| A class literal of `ArgumentTypes` (a library that looks up `register(String, Class, ArgumentSerializer)` by reflection) | the class is `Arguments1182`, which has the same static members and registers into the argument type info registry |
| A registry made with `DeferredRegister.makeRegistry(Type.class, builder)` | typed for the legacy `RegistryEvent.Register<Type>` (`Registries1182.makeRegistry` calls `Registry1182.modRegistry`), as Forge 40 posted it; the owner registers its default entry there and other mods their entries. Before, such a registry had no default entry and every lookup of an unknown name failed ("this.defaultValue is null") |
| A registry made in the NewRegistry event (`event.create(new RegistryBuilder().setType(Type.class))`) | typed the same way (`ForgeApi1201.typeForLegacyEvent`). Before, the registry stayed empty and its entries nameless (`getRegistryName()` null): a stat registry's materials failed to load, and any ingredient that lists every item able to perform a tool action failed on that mod's tools |
| A hosted (translated) KubeJS reads `kubejs.plugins.txt` / `kubejs.classfilter.txt` from every mod file, native ones and the layer's own jar included, which name native 1.21.1 KubeJS plugins ("Failed to load plugin ... NoClassDefFoundError") | `IModFile.findResource` from translated code goes to `compat/kubejs/HostedKubeJSFiles`: those two files of a file with no legacy mod are absent; every other resource answers as before. 1.18.2-1.20.1 |
| `Level.random` was a thread-safe `java.util.Random`; a 1.21.1 level's `RandomSource` belongs to its thread (C2ME rejects other threads, vanilla detects contention). A spawn handler drawing from it while world generation placed a structure's mobs on a worker failed the chunk, and the server waited for that chunk forever | `Random1182`: the `Random` view of a level's random (registered on `LevelEvent.Load`) draws from a random of the calling thread when called off the level's thread |
| `ChunkGenerator.allConfigurations(registry, feature)` (removed in 1.19) | `Structures1182.allConfigurations`: the stand-in configured structures of that feature in the structure registry (for a vanilla feature's view, only its 1.18.2 structures; 1.21.1's own are left out, noted as degraded) |
| A legacy mod's hook (coremod, mixin) throwing inside a vanilla or native feature failed the chunk; under C2ME the chunk never completes and the server waits for it | `LegacyFeatureGuardMixin`: such a failure (a frame of a hosted mod on the stack) is charged to that mod, logged once and the feature places nothing there; failures without a hosted mod's frame are rethrown as before |
| A mod's mixin config plugin loading its own config spec (`ForgeConfigSpec.setConfig`) before the mixin configs are prepared: the call went to `ForgeApi1201`, whose verification loads `LevelAccessor` and its super interfaces, so every mixin on them failed "loaded too early" (the whole pack stopped at startup) | Config spec rewrites go to `ConfigSpecs1201` (1.16.5: `ConfigSpecs1165`), which name no Minecraft class; `ConfigSpecs1201NoMinecraftClassesTest` keeps every stage's config spec rows on such helpers |
| `ForgeConfigSpec.setConfig` before FML lists the mods (a mixin config plugin: Supplementaries' registry config, which decides whether its mineshaft lanterns and stronghold sconces are registered): the detached ModConfig asked for the active mod container and threw (no ModList), and NeoForge's `acceptConfig` would have saved a corrected config through a ModConfig without container | No container is asked for when there is no ModList; the config is corrected (spec defaults for missing entries, as Forge's setConfig did) before it is handed over, so nothing is saved; `ConfigSpecs1201SetConfigTest` reads defaults and file values outside any mod |
| Accessor mixins of fields 1.21.1 renamed, retyped or removed fell to the soft link (default or no-op stand-in) since the soft link check reads the layer's shim classes: BYG's `SurfaceSystem.randomFactory` (null random factory, its badlands bands threw in chunk generation and the world never finished loading), Repurposed Structures' `StructureTemplatePool.templates` setter, KubeJS's `RecipeManager.context`, Bookshelf's `Item.category` setter | `randomFactory` is renamed `noiseRandom` (1.18.2 `mc-members.tsv`); the `templates` and `category` setter rows, which only stage A had, are in the stages a 1.18.2 jar passes; `RecipeManager.$get$context` reads the reload's condition context from NeoForge's `ContextAwareReloadListener` (`RecipeCompat.recipeManagerContext`); `Accessors1182ChainTest` |
| Forge's `LivingSpawnEvent.SpecialSpawn` (NeoForge's `FinalizeSpawnEvent` after the rename) reached 1.16.5-1.19.2 mods for the mobs a structure template places while chunks generate, which Forge never posted it for: Sophisticated Backpacks asked the mob's own level for the local difficulty there, a synchronous chunk load from a generation thread waiting on the chunk being generated (world creation never finished under C2ME) | A mod made before 1.20.1 does not get the finalize event of a STRUCTURE spawn (`LoadGuard1201.specialSpawnPosted`); 1.20.1 mods get every one, as Forge 1.20.1 posted them; `SpecialSpawnStructure1201Test` |
| A legacy feature drawing from the level's random on a generation thread, often through vanilla code it runs there (Productive Bees creates a solitary nest's bee with the real level; vanilla's bee goals draw from `level.random`): up to 1.18.2 that random was a thread-safe `java.util.Random`, since 1.19 it belongs to the server thread (C2ME throws, the feature guard dropped every solitary nest) | While a hosted legacy mod's feature places off the server thread, the level's random answers from a random of that thread (`LegacyLevelRandom`, installed on level load); every other draw goes to the level's own random, so C2ME still reports vanilla's and modern mods' off-thread draws; `LegacyLevelRandomTest` |
| A lambda whose declared bridge signature (Scala lists them in `altMetafactory`) collapses onto the interface method once a type is erased: bdlib's `() => entry` as a `Supplier` bridged `()IForgeRegistryEntry`, which became `()Object`, and the JVM refused the lambda class ("Duplicate method name get"); Advanced Generators did not construct | Bridges equal to the interface method or to another bridge, and marker interfaces equal to the lambda's own, `Object` or a repeat, are dropped (`LambdaBridges1201`, every in-place jar); `LambdaBridges1201Test` defines and runs such a lambda |
| `BlockPredicateArgument.Result.create(Registry<Block>)` (1.18.2; the result is the predicate since 1.19), soft-linked in Additional Enchanted Miner | 1.18.2 call row to `BlockPredicates1171.create`, which returns the result |
| A mixin handler's return value (`CallbackInfoReturnable<T>`) where translated code knows `T` as a layer class that is not the game's: `getReturnValue()`/`setReturnValue` are typed Object, so no cast or call rule saw them. Placebo's `BlockModelShaper.stateToModelLocation` handler cast the game's model location record to the legacy class and threw inside the model reload; the first client resource reload failed and was rolled back | loader `CallbackReturns1201`, table `RETYPED` (model location, `ForgeModelBakery`/`ModelBakery`, model data): the value read becomes the layer's class, the value given back the game's |
| Forge 1.18.2's `ForgeModelBakery` extended `ModelBakery` and a mod's own `IModelData` was model data; their stand-ins are not, so code passing one on as a `ModelBakery` / `ModelData` (an upcast, no cast in the bytecode) failed verification: Immersive Engineering, Mekanism, Patchouli, Farmer's Delight, Structure Gel model setup | loader `StandInCoercions1201`: a typed frame analysis converts where such a value reaches an argument (any position, also lambda captures), a field or a return of the modern class (`ForgeModelBakery.toBakery`, `ModelDataBox1182.box`); `(ForgeModelBakery) bakery` wraps (`fromBakery`) |
| A mod's subclass of 1.18.2's `ModelDataMap` (FramedBlocks' `FramedBlockData`): mapped onto the final `ModelData`, whose constructor it cannot call | `ModelData1182Pass` puts `LegacyModelDataMap1182` (a property map, mod-side model data) under it |
| A block adding a property its 1.21.1 vanilla super class adds itself since (`LeavesBlock` got `waterlogged` in 1.19; Twilight Forest's mangrove leaves): "duplicate property", the block fell back to a plain stand-in | 1.20.1 call row `StateDefinition.Builder.add` to `StateBuilders1201.add`: a property equal to the one the parent added (name, class, values) is the parent's and is not added twice, so the block stays the mod's own; a different one under that name still throws |
| A rolled-back resource reload makes NeoForge post the mod setup events again (common/client setup, IMC, load complete); legacy handlers written for one call failed with "already registered", "Duplicate message kind", "Registry is already frozen" (about 15 mods in the ATM 7 client run) | `LoadGuard1201.legacyListener`: a legacy handler of a one-shot lifecycle event runs once; a second post is logged once and skipped |
| A mod registry whose default id the mod never registers (a "none" marker: Forbidden Arcanus' item modifiers, read for every item name): Forge answered null for an absent name, 1.21.1's defaulted registry throws ("this.defaultValue is null"); the integrated server stopped at start | `ForgeRegistry.getValue`/`getID`/`getKey(int)`/`getRaw`: the entry, else the default entry, else null |
| A mod's own placed feature looked up by object once a world exists (`BuiltinRegistries.PLACED_FEATURE.getResourceKey(feature)`, Artifacts' campsite): the world's registry holds the copy decoded from the data the layer wrote | `BuiltinRegistries1192` stand-in: an empty key answer falls back to the key the mod registered the object under |
| One of the game's own world generation entries read from `BuiltinRegistries` before a world (Immersive Engineering copies vanilla's village pools to add its houses): built in code until 1.19.2, data now, so the read was null | template pool stand-in answers the game's bootstrap pool (`vanillaValue`; template pools only: other values would be written inline into mods' data); `Pools1192.getName` names it; `registerOrOverride` treats it as the world's pool and adds only the elements beyond its own; a null fallback name is the empty pool |
| Forge 1.18.2's static `RecipeBookRegistry` (Farmer's Delight's cooking pot tabs; Forge 41: `RegisterRecipeBookCategoriesEvent`) | 1.18.2 call rows to `RecipeBooks1182`: added to NeoForge's `RecipeBookManager` maps |
| The game's data version as a 1.18.2 mod sees it (Structurize refuses a newest DataFixer schema beyond its list): stage C answered 1.19.2's | 1.18.2 rows `getWorldVersion`/`getDataVersion`/`DataFixers.getDataFixer` to `LegacyDataVersion` with 2975 |
| Loot function and condition types a mod registers in common setup through the layer's `LootCompat` (Elementalcraft): "Registry is already frozen" | `LootCompat` registers through `MiscCompat.registerLate`, as the mod's own `Registry.register` goes |
| Forge 1.16 to 1.18's model loader `forge:separate-perspective` (Create) | read as `neoforge:separate_transforms` (asset converter and runtime alias) |
| `TextureAtlas.getSprite` in `TextureStitchEvent.Pre` (Blood Magic): answered null until 1.19.2, throws since | 1.19.2 call row to `ClientGaps1192.getSprite` (null while the atlas is not stitched) |
| A recipe framework that reads the recipe files itself (it tests `conditions` only when the file has that key, reads a mod's types with its own handlers) | the files it is handed (`RecipeJsonAliasMixin`, `RecipeCompat.addLegacyResultKeys`) also carry `neoforge:conditions` as Forge's `conditions` with Forge's type names, so recipes of absent mods are skipped as on 1.18.2; a recipe of a hosted mod's serializer has its kept original as the top level (`useHostedOriginals`); fluid stacks (`{id, amount}`) get no `item` alias. `CraftingHelper.processConditions` reads Forge's condition names and, without a context, the running reload's |
| `Item.toString()` (a path up to 1.20.1, the whole id in 1.21.1), called directly or by reflection (a script engine) | `RoundCompat.itemName`: the registry path, unless the item class has its own `toString` (stage D row, `Early1201.methodInvoke`). A script engine's own string conversion (`Object.toString()` on a receiver typed Object: Rhino's `"" + item`) and `String.valueOf(Object)` go to `ObjectNames1201.objectName`/`stringOf`, a class that names no game class (mixin config plugins run these calls before the mixin configs are prepared; a game class loaded there makes every mixin on it fail "loaded too early"), and reaches `RoundCompat` only for an item; a row on `java/lang/Object` for a method Object declares applies only to calls made on Object itself. `super.toString()` in an item class goes to `itemPath` (no virtual call back into the override). Java string concatenation (`invokedynamic` `makeConcatWithConstants`) with an argument that can hold an item gets the layer's bootstrap (`ObjectNames1201.concat`): the JDK's own concatenation, with only those arguments filtered through `stringOf` |
| `ModConfig.configData` (Forge's private config data, set by reflection by a library that loads its config files itself) | a stand-in field (`ForgeConfigInternals1201.configData`): a write stores the data as the config's loaded config, a read is `getConfigData()` |
| Members 1.19 moved or removed (`Motive`, `PoiType` members, `Cat.setCatType`, `CaveVines.use`, tree decorators, `getToolModifiedState`, renderer provider contexts, `FontSet.getGlyphInfo`, chunk status names, Forge 40 server config flags, ...) | `Members1182`, `ClientMembers1182` and table rows: the 1.21.1 member that does the same (`setCatType`: 1.18's numbering, a random cat for an unknown number as 1.18 did) |
| A `BlockRenderDispatcher` subclass a mod puts into `Minecraft` (CodeChicken Lib's, for multipart blocks; Forge 37 and 40 share the names) | its `renderBatched(..., Random, IModelData)`, `renderSingleBlock(..., IModelData)` and fluid draw overrides are called from 1.21.1's `renderBatched`, `renderSingleBlock` and `renderLiquid` (stage B bridges; the 1.17 fluid draw without the block state is a stage A2 row); `renderBreakingTexture` kept its shape. Sodium meshes sections without the dispatcher. Not checked in a client |
| Forge 37-40 `ServerLevel.removeEntity(entity)`, `removeEntity(entity, keepData)`, `removeEntityComplete`, `removePlayer` (Forge 43 removed them) | `ServerLevels1165`: the entity is removed with its removal reason, a player through `removePlayerImmediately`; Forge 37-40 refused the call while the level ticked its entities, which 1.21.1 does not need (stage B rows, so 1.16.5 and 1.17.1 mods pass them too). Not checked in a game |
| `MipmapGenerator.generateMipLevels(image, levels)` (1.19.3 takes the levels made so far) | `Sprites1165.generateMipLevels`: the image alone as the levels made so far (stage C row, 1.16.5-1.19.2). Not checked in a client |
| log4j 2.17 `ScriptManager.addScript` (no result; 2.19 answers whether the script was registered) | `Log4j1192.addScript` drops the answer (stage C row). Since 2.19 log4j adds only scripts of languages allowed by its configuration, and it reports a script it leaves out itself |
| Forge's `BufferBuilder.getVertexFormat()` | a method of the 1.20.1 builder stand-in (`CompatBufferBuilder`): the format of the last `begin` |

## Link numbers (ATM 7: 338 jars, offline survey `gap1182`)

"Links" = every Minecraft/Forge reference resolves (or only other mods' or libraries' references are missing).

| Run | Links | Unresolved rows |
|---|---|---|
| tables only | 22 (6.5%) | 24,406 |
| batch 1 (components, registry entries, `RandomSource`) | 92 (27.2%) | 19,059 |
| batch 2 (client model API, events, 1.19.2-shaped calls) | 107 (31.7%) | 18,740 |
| batch 3 (fluid attributes, biome hooks, loot modifiers) | 115 (34.0%) | 18,507 |
| 2026-12-18, batches 4 to 6 and later work merged, before the peer fix | 100 (30.8%) of 325 jars with code | |
| 2026-12-18, peer fix (a class renamed onto `java/lang/Object` made a self-looping peer) | 145 (44.6%) | |
| 2026-12-18, stage A1 rows in stage B, `Options` fields | 165 (50.8%) | |
| 2026-12-18, buffer codecs, `Level` subclasses, game events, small 1.19 renames | 175 (53.8%) | |

The most frequent symbols still unresolved (jars): the Forge 40 model loader API (`ModelLoaderRegistry`, `IModelLoader`, `IModelGeometry`,
`IModelConfiguration`; 35 to 38), 1.18.2 structures (`StructureFeature`, `ConfiguredStructureFeature`, `CONFIGURED_STRUCTURE_FEATURE_REGISTRY`; 20 to 28),
`LootTable.getRandomItems(LootContext)` (22), `RenderProperties` (19), `BlockRenderDispatcher.renderSingleBlock` (18), `BakedQuadBuilder` (16),
`ArgumentTypes` (16), `UnbakedModel.bake(ModelBakery, ...)` (15), `MissingMappingsEvent$Mapping.key` (15), `AbstractTickableSoundInstance(SoundEvent, SoundSource)` (13).
Batches 4 (HUD overlays, registry delegates) and 5 (model loader API, model bakery calls) are not in these numbers yet. `CraftingContainer.<init>` (19) is over-reported: the translated jars no longer
reference it.

## Known limits

- Structures: 1.18.2's `StructureFeature` (a codec and a piece generator, configured and registered in code) became the data-driven `Structure`
  and `StructureType` in 1.19. A 1.18.2 structure runs as a 1.21.1 `Structure` of a stand-in type (`v1_18_2/world/structure`:
  `StructureFeature1182`, `ConfiguredStructureFeature1182`) that calls the mod's piece generator; a start or piece that throws leaves the
  structure out of that chunk. Not covered: a chunk generator's structure overrides. A mod's structure data stays loadable: a structure tag of such a mod keeps only the structures that exist (its entries are made optional), and what it
  names but cannot get (in ATM 7: BYG's four rock arches) is a counted loss on the mod.
- A feature a mod configures in code is written into the world generation data. When it cannot be written (its trunk placer or another part has
  no registered type, or the encoder fails), it places nothing: a no-op feature keeps its id so that what names it still loads, and the loss is
  counted on the mod that registered it (`dropped_data`; found from the stack, so a feature a mod puts under `minecraft:` is still its loss). In ATM 7: Integrated Dynamics' menril tree. Files the layer writes for such code-registered objects are contained like a mod's own data: one that names a left-out entry (a structure set of a structure that could not be written) is left out with it. An optional tag entry of a legacy pack that names nothing is counted on the tag's mod.
- `RegistryManager.getRegistry(name)` answers null for a vanilla registry Forge 40 had no Forge registry for (trunk placer types, ...), as Forge did: Architectury then registers such entries into the vanilla registry during the block event, instead of waiting for a `RegistryEvent.Register` of that type that 1.18.2 never posted (ATM 7: a rubber-tree mod's trunk placer, so its tree could not be written as data).
- A mod's own subclass of `MultiNoiseBiomeSource` (1.18.2's `(ParameterList, Optional<PresetInstance>)` constructor and the `Preset` /
  `PresetInstance` classes): 1.21.1's constructor is private and the presets are data, so the class cannot link; a dimension that names such a
  source is left out of the data packs (in ATM 7: Mythic Botany's Alfheim).
- Textures a Forge 1.18.2 model listed in `getMaterials` no longer decide what is stitched: 1.19.3+ atlases list their own sources (all of
  `textures/block` and `textures/item` are in the block atlas).
- Mixins aimed at members 1.19 removed (`RegistryAccess$Writable`, `DimensionType.registerBuiltin`) fail to apply; the mod loads without them.
- Mods written for the `kotlinforforge` or `kotori_scala` language loaders load only when a NeoForge 1.21.1 build of that language provider is installed.
- Engine and performance mods (Embeddium, Oculus, ModernFix, FerriteCore, Observable, ...) are left out, as for every version
  (`engine-mods.tsv`); install their NeoForge builds.

## Testing

- Unit tests: `Stage1182ChainTest` (chain tables, Forge classes, bridges, fields, interfaces), `Random1182PassTest`, `Mc1182JarsTest`, `LegacyTagEntry1182Test` (mods' own tag entry kinds).
- Offline survey: `./gradlew gap1182 -PtargetJars=@<list> -PgapJars=<dir> -PgapReport=<abs path> -Pgap.translate=true`, then
  `tools/compat/link_rate_1192.py <report>.detail.tsv`.
- Jars in `mods/1.18.2/` (or anywhere in `mods/`, recognised by their `mods.toml`). Test jars are user-supplied and gitignored; never commit them.
- Server self test with the whole ATM 7 pack (2026-12-14 to 12-15). Since run 48 only the pack's original 1.18.2 jars are used (338 in
  `mods/1.18.2/`), no NeoForge 1.21.1 builds of its libraries. Each run stopped on one problem, fixed generically before the next:
  - run 1: FML's dependency check (a `[0,)` range rejected a library at `0.0.0-beta`; ranges are now `*`);
  - run 2: mixin apply (a profiler's `Level` mixin; profilers are engine mods);
  - run 3: a mod's own `IModelData` class (`ModelData1182Pass`);
  - runs 4 to 47: failed mod constructions, from 72 down; registry entries, `DeferredRegister`, `Random` lambdas, network channels, pack
    constructors and many table rows;
  - runs 48 to 51: reflective lookups of removed members, biome presets, `TheEndBiomeSource`, a biome source handing its biomes to
    `BiomeSource`'s old constructor (`BiomeSourceSuper1192Pass`), and a library's own posted mod bus event, where one failing listener is now
    contained per mod;
  - runs 52 to 54: a library's runtime data pack: `PackResources.getName()` became `packId()`, `Tag.Builder.serializeToJson()`
    (`TagBuilders1182`), and the old `getResource` / `getResources` / `getRootResource` forms (`PackResources1192Pass`).
- A mod whose original code loads a client class on a dedicated server (Legendary Tooltips) is left out of the server test, as it would fail on
  a Forge 1.18.2 server too; it must still load in a client.
- Nothing has been played in a game client.

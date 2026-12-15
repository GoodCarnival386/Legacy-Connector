package org.kylepitcock.legacyconnector.v1_18_2;

import java.util.List;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_20_1.net.minecraftforge.event.RegistryEvent;
import legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistryWrapper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Forge 1.18.2's {@code RegistryEvent.Register<T>} for the hosted mods: during NeoForge's {@code RegisterEvent} of a registry the event is posted on
 * the mod bus of every hosted Forge mod, typed with the registry's entry class (the generic guard delivers it only to handlers of that type). The
 * registry handle takes {@code register(entry)} with the name the entry carries (RegistryNames1182). Registries 1.18.2 had no Forge registry for (and
 * data driven ones) get no event, as on Forge.
 */
public final class Registry1182 {
    private static final Map<ResourceKey<?>, Class<?>> TYPES = new HashMap<>();

    static {
        TYPES.put(Registries.BLOCK, net.minecraft.world.level.block.Block.class);
        TYPES.put(Registries.ITEM, net.minecraft.world.item.Item.class);
        TYPES.put(Registries.FLUID, net.minecraft.world.level.material.Fluid.class);
        TYPES.put(Registries.MOB_EFFECT, net.minecraft.world.effect.MobEffect.class);
        TYPES.put(Registries.SOUND_EVENT, net.minecraft.sounds.SoundEvent.class);
        TYPES.put(Registries.POTION, net.minecraft.world.item.alchemy.Potion.class);
        TYPES.put(Registries.ENTITY_TYPE, net.minecraft.world.entity.EntityType.class);
        TYPES.put(Registries.BLOCK_ENTITY_TYPE, net.minecraft.world.level.block.entity.BlockEntityType.class);
        TYPES.put(Registries.PARTICLE_TYPE, net.minecraft.core.particles.ParticleType.class);
        TYPES.put(Registries.MENU, net.minecraft.world.inventory.MenuType.class);
        TYPES.put(Registries.RECIPE_SERIALIZER, net.minecraft.world.item.crafting.RecipeSerializer.class);
        TYPES.put(Registries.ATTRIBUTE, net.minecraft.world.entity.ai.attributes.Attribute.class);
        TYPES.put(Registries.STAT_TYPE, net.minecraft.stats.StatType.class);
        TYPES.put(Registries.VILLAGER_PROFESSION, net.minecraft.world.entity.npc.VillagerProfession.class);
        TYPES.put(Registries.POINT_OF_INTEREST_TYPE, net.minecraft.world.entity.ai.village.poi.PoiType.class);
        TYPES.put(Registries.MEMORY_MODULE_TYPE, net.minecraft.world.entity.ai.memory.MemoryModuleType.class);
        TYPES.put(Registries.SENSOR_TYPE, net.minecraft.world.entity.ai.sensing.SensorType.class);
        TYPES.put(Registries.SCHEDULE, net.minecraft.world.entity.schedule.Schedule.class);
        TYPES.put(Registries.ACTIVITY, net.minecraft.world.entity.schedule.Activity.class);
        TYPES.put(Registries.CARVER, net.minecraft.world.level.levelgen.carver.WorldCarver.class);
        TYPES.put(Registries.FEATURE, net.minecraft.world.level.levelgen.feature.Feature.class);
        TYPES.put(Registries.CHUNK_STATUS, net.minecraft.world.level.chunk.status.ChunkStatus.class);
        TYPES.put(Registries.BLOCK_STATE_PROVIDER_TYPE, net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType.class);
        TYPES.put(Registries.FOLIAGE_PLACER_TYPE, net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacerType.class);
        TYPES.put(Registries.TREE_DECORATOR_TYPE, net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType.class);
        TYPES.put(Registries.PAINTING_VARIANT, net.minecraft.world.entity.decoration.PaintingVariant.class);
        TYPES.put(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, org.kylepitcock.legacyconnector.v1_18_2.loot.GlobalLootModifierSerializer1182.class);
        TYPES.put(legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistries.Keys.ENCHANTMENTS,
                org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantment.class);
    }

    private Registry1182() {}

    /** Hooks the event into the layer's mod bus; {@code modIds} are the hosted Forge mods (1.18.2 jars among them). */
    public static void install(IEventBus layerBus, Collection<String> modIds) {
        layerBus.addListener((RegisterEvent e) -> post(e, modIds));
        // Forge 40 fluid attributes become fluid types, registered after the fluids
        layerBus.addListener(org.kylepitcock.legacyconnector.v1_18_2.fluids.Fluids1182::register);
        // BiomeLoadingEvent through a biome modifier of the layer
        org.kylepitcock.legacyconnector.v1_18_2.world.Biomes1182.install(layerBus);
        // ArgumentTypes.register: command argument types into their 1.19 registry
        org.kylepitcock.legacyconnector.v1_18_2.migrate.Arguments1182.install(layerBus);
        org.kylepitcock.legacyconnector.v1_19_2.migrate.DataRegisters1192.install(layerBus);
        // 1.19.2 command arguments that need the build context of the command registration (Commands1192)
        org.kylepitcock.legacyconnector.v1_19_2.migrate.Commands1192.install();
        // names block items without a block (a registry walk in a mod fails on them without an id)
        org.kylepitcock.legacyconnector.v1_20_1.migrate.BlockItemCheck1201.install(layerBus);
        org.kylepitcock.legacyconnector.v1_18_2.world.structure.Structures1182.install(layerBus);
    }

    /** The entry class the 1.18.2 event of {@code key} was typed with, or null (no Forge registry in 1.18.2). */
    public static Class<?> typeOf(ResourceKey<?> key) {
        return TYPES.get(key);
    }

    /** The entry classes of the registries 1.18.2 had a Forge registry for. */
    public static Collection<Class<?>> registryTypes() {
        return java.util.Collections.unmodifiableCollection(TYPES.values());
    }

    /** The registry whose 1.18.2 entry class is exactly {@code type}, or null. */
    public static ResourceKey<? extends Registry<?>> keyOf(Class<?> type) {
        for (Map.Entry<ResourceKey<?>, Class<?>> e : TYPES.entrySet()) {
            if (e.getValue() == type) return (ResourceKey) e.getKey();
        }
        return null;
    }

    /**
     * Registries NeoForge fires before blocks whose 1.18.2 event comes after the block event, in Forge 40's order (blocks, items, then the rest by name).
     * 1.18.2 code cannot rely on these entries at block construction, since Forge 40 had none then. Only the legacy event moves: deferred registers and
     * native mods keep NeoForge's order, and the registries stay open until every event has been posted. Fluids are not among them: NeoForge's
     * {@code LiquidBlock} takes the fluid itself, so mods whose fluid blocks take a supplier (Create's Registrate, Cyclops Core) need their fluids
     * registered first; see {@link #LATE_FLUIDS} for the other kind.
     */
    static final List<ResourceKey<? extends Registry<?>>> AFTER_BLOCKS_IN_FORGE_40 =
            List.of(Registries.ATTRIBUTE, Registries.MOB_EFFECT, Registries.SOUND_EVENT);

    private static final List<ResourceKey<? extends Registry<?>>> HELD = new ArrayList<>();
    /**
     * Mods whose fluid event registered nothing. A 1.18.2 mod may build its fluids at the block event and register them at the fluid event, which
     * Forge 40 fired later (Phosphophyllite's annotation registry); these mods get the fluid event once more after the block event. A mod that
     * registered fluids at the first event is not asked again, so no handler builds its fluids twice.
     */
    private static final List<String> LATE_FLUIDS = new ArrayList<>();
    private static boolean blocksPosted;

    private static void post(RegisterEvent e, Collection<String> modIds) {
        // stairs whose base block was a supplier (Forge's stateSupplier): the blocks exist once the block registry had its event
        if (!e.getRegistryKey().equals(Registries.BLOCK)) org.kylepitcock.legacyconnector.v1_20_1.migrate.StairBases1201.resolvePending();
        ResourceKey<? extends Registry<?>> key = e.getRegistryKey();
        if (typeOf(key) == null) return;
        List<ResourceKey<? extends Registry<?>>> release = null;
        synchronized (HELD) {
            if (!blocksPosted && AFTER_BLOCKS_IN_FORGE_40.contains(key)) {
                HELD.add(key);
                return;
            }
        }
        if (key.equals(Registries.FLUID) && !blocksPosted) {
            postFluidsNoting(modIds);
        } else {
            postLegacy(key, modIds);
        }
        List<String> lateFluids = null;
        synchronized (HELD) {
            if (key.equals(Registries.BLOCK) && !blocksPosted) {
                blocksPosted = true;
                release = new ArrayList<>(HELD);
                HELD.clear();
                lateFluids = new ArrayList<>(LATE_FLUIDS);
                LATE_FLUIDS.clear();
            }
        }
        if (release == null) return;
        if (!lateFluids.isEmpty()) {
            int before = net.minecraft.core.registries.BuiltInRegistries.FLUID.size();
            postLegacy(Registries.FLUID, lateFluids);
            int added = net.minecraft.core.registries.BuiltInRegistries.FLUID.size() - before;
            if (added > 0) org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.18.2")
                    .info("1.18.2 fluids built at the block event: {} registered at the fluid event posted after it (Forge 40's order)", added);
        }
        release.sort(Comparator.comparingInt(AFTER_BLOCKS_IN_FORGE_40::indexOf));
        for (ResourceKey<? extends Registry<?>> held : release) postLegacy(held, modIds);
    }

    /** The fluid event in NeoForge's place, mod by mod, noting the mods that registered no fluid ({@link #LATE_FLUIDS}). */
    private static void postFluidsNoting(Collection<String> modIds) {
        List<String> late = new ArrayList<>();
        for (String id : modIds) {
            int before = net.minecraft.core.registries.BuiltInRegistries.FLUID.size();
            postLegacy(Registries.FLUID, List.of(id));
            if (net.minecraft.core.registries.BuiltInRegistries.FLUID.size() == before) late.add(id);
        }
        synchronized (HELD) {
            LATE_FLUIDS.addAll(late);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void postLegacy(ResourceKey<? extends Registry<?>> key, Collection<String> modIds) {
        Class<?> type = typeOf(key);
        ForgeRegistryWrapper registry = new ForgeRegistryWrapper(key);
        Buses1182.postEach(modIds, () -> new RegistryEvent.Register(key.location(), type, registry), "RegistryEvent.Register<" + type.getSimpleName() + ">");
    }
}

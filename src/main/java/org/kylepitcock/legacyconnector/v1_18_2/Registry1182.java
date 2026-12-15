package org.kylepitcock.legacyconnector.v1_18_2;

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
        org.kylepitcock.legacyconnector.v1_18_2.world.structure.Structures1182.install(layerBus);
    }

    /** The entry class the 1.18.2 event of {@code key} was typed with, or null (no Forge registry in 1.18.2). */
    public static Class<?> typeOf(ResourceKey<?> key) {
        return TYPES.get(key);
    }

    /** The registry whose 1.18.2 entry class is exactly {@code type}, or null. */
    public static ResourceKey<? extends Registry<?>> keyOf(Class<?> type) {
        for (Map.Entry<ResourceKey<?>, Class<?>> e : TYPES.entrySet()) {
            if (e.getValue() == type) return (ResourceKey) e.getKey();
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void post(RegisterEvent e, Collection<String> modIds) {
        Class<?> type = typeOf(e.getRegistryKey());
        if (type == null) return;
        ResourceKey<? extends Registry<?>> key = e.getRegistryKey();
        ForgeRegistryWrapper registry = new ForgeRegistryWrapper(key);
        Buses1182.postEach(modIds, () -> new RegistryEvent.Register(key.location(), type, registry), "RegistryEvent.Register<" + type.getSimpleName() + ">");
    }

    /**
     * A 1.18.2-or-older mod's {@code instanceof IForgeRegistryEntry} (Forge 41 removed the interface): whether {@code value} is an entry of a registry.
     * Blocks and items always are (Forge 40's classes implemented it); any other value is one when a built-in registry holds it.
     */
    public static boolean isRegistryEntry(Object value) {
        if (value == null) return false;
        if (value instanceof net.minecraft.world.level.block.Block || value instanceof net.minecraft.world.item.Item) return true;
        if (value instanceof CharSequence || value instanceof Number || value instanceof net.minecraft.world.item.ItemStack
                || value instanceof net.minecraft.world.item.crafting.Ingredient || value.getClass().isArray()) return false;
        for (net.minecraft.core.Registry<?> registry : net.minecraft.core.registries.BuiltInRegistries.REGISTRY) {
            if (contains(registry, value)) return true;
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static <T> boolean contains(net.minecraft.core.Registry<T> registry, Object value) {
        try {
            return registry.getResourceKey((T) value).isPresent();
        } catch (ClassCastException e) {
            return false;
        }
    }
}

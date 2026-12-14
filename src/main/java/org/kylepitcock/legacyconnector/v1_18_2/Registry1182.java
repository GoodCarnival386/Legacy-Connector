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
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.18.2's {@code RegistryEvent.Register<T>} for the hosted mods: during NeoForge's {@code RegisterEvent} of a registry the event is posted on
 * the mod bus of every hosted Forge mod, typed with the registry's entry class (the generic guard delivers it only to handlers of that type). The
 * registry handle takes {@code register(entry)} with the name the entry carries (RegistryNames1182). Registries 1.18.2 had no Forge registry for (and
 * data driven ones) get no event, as on Forge.
 */
public final class Registry1182 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Registry1182");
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
        TYPES.put(legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistries.Keys.ENCHANTMENTS,
                org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyEnchantment.class);
    }

    private Registry1182() {}

    /** Hooks the event into the layer's mod bus; {@code modIds} are the hosted Forge mods (1.18.2 jars among them). */
    public static void install(IEventBus layerBus, Collection<String> modIds) {
        layerBus.addListener((RegisterEvent e) -> post(e, modIds));
    }

    /** The entry class the 1.18.2 event of {@code key} was typed with, or null (no Forge registry in 1.18.2). */
    static Class<?> typeOf(ResourceKey<?> key) {
        return TYPES.get(key);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void post(RegisterEvent e, Collection<String> modIds) {
        Class<?> type = typeOf(e.getRegistryKey());
        if (type == null) return;
        ResourceKey<? extends Registry<?>> key = e.getRegistryKey();
        ForgeRegistryWrapper registry = new ForgeRegistryWrapper(key);
        ModLoadingContext context = ModLoadingContext.get();
        ModContainer before = context.getActiveContainer();
        try {
            for (String id : modIds) {
                ModContainer c = ModList.get().getModContainerById(id).orElse(null);
                if (c == null || c.getEventBus() == null) continue;
                try {
                    context.setActiveContainer(c);
                    c.getEventBus().post(new RegistryEvent.Register(key.location(), type, registry));
                } catch (RuntimeException ex) {
                    LOG.warn("{} failed in its RegistryEvent.Register<{}> handler: {}", id, type.getSimpleName(), ex.toString());
                }
            }
        } finally {
            context.setActiveContainer(before);
        }
    }
}

package org.kylebeep.legacyconnector.fabric.v1_19_2;

import com.google.common.base.Suppliers;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.kylebeep.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192;

/**
 * Fabric API 1.19.2's biome modifications by object: world generation objects were in built-in registries, so a feature could be named by itself. Since
 * 1.19.3 they are data and only a key names one; the layer's stand-ins of the built-in registries know the key.
 */
public final class FabricBiomes1192 {
    private FabricBiomes1192() {}

    private static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, T value) {
        ResourceLocation id = BuiltinRegistries1192.keyBeforeWorld(registry, value);
        if (id == null) id = BuiltinRegistries1192.vanillaName(value);
        if (id == null) throw new IllegalArgumentException("Not in the built-in registry " + registry.location() + ": " + value); // Fabric API threw as well
        return ResourceKey.create(registry, id);
    }

    public static void addBuiltInFeature(BiomeModificationContext.GenerationSettingsContext context, GenerationStep.Decoration step, PlacedFeature feature) {
        context.addFeature(step, key(Registries.PLACED_FEATURE, feature));
    }

    public static boolean removeBuiltInFeature(BiomeModificationContext.GenerationSettingsContext context, GenerationStep.Decoration step, PlacedFeature feature) {
        return context.removeFeature(step, key(Registries.PLACED_FEATURE, feature));
    }

    public static boolean removeBuiltInFeature(BiomeModificationContext.GenerationSettingsContext context, PlacedFeature feature) {
        return context.removeFeature(key(Registries.PLACED_FEATURE, feature));
    }

    public static void addBuiltInCarver(BiomeModificationContext.GenerationSettingsContext context, GenerationStep.Carving step, ConfiguredWorldCarver<?> carver) {
        context.addCarver(step, key(Registries.CONFIGURED_CARVER, carver));
    }

    public static boolean removeBuiltInCarver(BiomeModificationContext.GenerationSettingsContext context, GenerationStep.Carving step, ConfiguredWorldCarver<?> carver) {
        return context.removeCarver(step, key(Registries.CONFIGURED_CARVER, carver));
    }

    public static boolean removeBuiltInCarver(BiomeModificationContext.GenerationSettingsContext context, ConfiguredWorldCarver<?> carver) {
        return context.removeCarver(key(Registries.CONFIGURED_CARVER, carver));
    }

    public static boolean hasBuiltInFeature(BiomeSelectionContext context, ConfiguredFeature<?, ?> feature) {
        return context.hasFeature(key(Registries.CONFIGURED_FEATURE, feature));
    }

    public static boolean hasBuiltInPlacedFeature(BiomeSelectionContext context, PlacedFeature feature) {
        return context.hasPlacedFeature(key(Registries.PLACED_FEATURE, feature));
    }

    public static boolean validForBuiltInStructure(BiomeSelectionContext context, Structure structure) {
        return context.validForStructure(key(Registries.STRUCTURE, structure));
    }

    public static void setAmbientSound(BiomeModificationContext.EffectsContext context, SoundEvent sound) {
        context.setAmbientSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound));
    }

    /** Rain and snow are one setting since 1.19.4; the temperature tells which falls. */
    public static void setPrecipitation(BiomeModificationContext.WeatherContext context, Biome.Precipitation precipitation) {
        context.setPrecipitation(precipitation != Biome.Precipitation.NONE);
    }

    /** {@code BiomeSelectors.builtIn()}: the biomes of the built-in registry, vanilla's and those mods registered in code. */
    public static Predicate<BiomeSelectionContext> builtIn() {
        Predicate<BiomeSelectionContext> vanilla = BiomeSelectors.vanilla();
        // asked for every biome of a world: the ids are read once, by then no mod registers any more
        Supplier<Set<ResourceLocation>> mods = Suppliers.memoize(() -> BuiltinRegistries1192.registeredIds(Registries.BIOME));
        return context -> vanilla.test(context) || mods.get().contains(context.getBiomeKey().location());
    }
}

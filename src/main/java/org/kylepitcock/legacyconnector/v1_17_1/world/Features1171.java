package org.kylepitcock.legacyconnector.v1_17_1.world;

import net.minecraft.core.Holder;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import org.kylepitcock.legacyconnector.v1_19_2.migrate.Worldgen1192;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Forward stage A2 (1.17.1 to 1.18.2), features: the calls of 1.17's configured-feature API ({@code forward/1.17.1/mc-calls.tsv}). 1.17 configured a
 * feature ({@code feature.configured(config)}) and decorated it in place ({@code .rangeUniform(...).squared().count(20)}); 1.18 keeps the configured
 * feature and puts the placement in a placed feature. Here a decorated feature is a {@link DecoratedFeature1171}, and a biome gets a placed feature
 * that runs its modifiers, then 1.18's biome check (1.17 decorated a chunk with the features of its own biome).
 */
public final class Features1171 {
    private Features1171() {
    }

    /** The layer's features and placement types of 1.17 (called by the mod class with the mod bus). */
    public static void register(IEventBus modBus) {
        DeferredRegister<Feature<?>> features = DeferredRegister.create(Registries.FEATURE, "legacyconnector");
        features.register("decorated_1171", () -> DecoratedFeature1171.INSTANCE);
        features.register("random_patch_1171", () -> RandomPatchFeature1171.INSTANCE);
        features.register(modBus);
        Placements1171.register(modBus);
    }

    /** {@code feature.configured(config)}; a 1.17 random patch configuration given to the game's patch features runs 1.17's patch (RandomPatchFeature1171). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ConfiguredFeature<?, ?> configured(Feature<?> feature, FeatureConfiguration config) {
        if (config instanceof RandomPatchConfiguration1171 patch && (feature == Feature.RANDOM_PATCH || feature == Feature.FLOWER || feature == Feature.NO_BONEMEAL_FLOWER)) {
            return new ConfiguredFeature<>(RandomPatchFeature1171.INSTANCE, patch);
        }
        return new ConfiguredFeature(feature, config);
    }

    /** {@code configuredFeature.decorated(decorator)}: the decorator's positions, then the feature's own decoration at each (one flat list). */
    public static ConfiguredFeature<?, ?> decorated(ConfiguredFeature<?, ?> feature, ConfiguredDecorator1171 decorator) {
        if (feature.feature() == DecoratedFeature1171.INSTANCE && feature.config() instanceof DecoratedFeature1171.Config inner) {
            List<PlacementModifier> all = new ArrayList<>(decorator.modifiers());
            all.addAll(inner.placement());
            return new ConfiguredFeature<>(DecoratedFeature1171.INSTANCE, new DecoratedFeature1171.Config(inner.feature(), List.copyOf(all)));
        }
        return new ConfiguredFeature<>(DecoratedFeature1171.INSTANCE, new DecoratedFeature1171.Config(Holder.direct(feature), decorator.modifiers()));
    }

    public static ConfiguredFeature<?, ?> squared(ConfiguredFeature<?, ?> feature) {
        return decorated(feature, ConfiguredDecorator1171.of(InSquarePlacement.spread()));
    }

    public static ConfiguredFeature<?, ?> count(ConfiguredFeature<?, ?> feature, int count) {
        return decorated(feature, ConfiguredDecorator1171.of(CountPlacement.of(count)));
    }

    public static ConfiguredFeature<?, ?> count(ConfiguredFeature<?, ?> feature, IntProvider count) {
        return decorated(feature, ConfiguredDecorator1171.of(CountPlacement.of(count)));
    }

    public static ConfiguredFeature<?, ?> rarity(ConfiguredFeature<?, ?> feature, int chance) {
        return decorated(feature, ConfiguredDecorator1171.of(RarityFilter.onAverageOnceEvery(chance)));
    }

    public static ConfiguredFeature<?, ?> range(ConfiguredFeature<?, ?> feature, RangeDecoratorConfiguration1171 range) {
        return decorated(feature, ConfiguredDecorator1171.of(HeightRangePlacement.of(range.height)));
    }

    public static ConfiguredFeature<?, ?> rangeUniform(ConfiguredFeature<?, ?> feature, VerticalAnchor bottom, VerticalAnchor top) {
        return decorated(feature, ConfiguredDecorator1171.of(HeightRangePlacement.uniform(bottom, top)));
    }

    public static ConfiguredFeature<?, ?> rangeTriangle(ConfiguredFeature<?, ?> feature, VerticalAnchor bottom, VerticalAnchor top) {
        return decorated(feature, ConfiguredDecorator1171.of(HeightRangePlacement.triangle(bottom, top)));
    }

    /** The placed feature a biome gets for a 1.17 configured feature: its decoration (if any), then the biome check. */
    public static Holder<PlacedFeature> placed(ConfiguredFeature<?, ?> feature) {
        List<PlacementModifier> modifiers = new ArrayList<>();
        Holder<ConfiguredFeature<?, ?>> inner;
        if (feature.feature() == DecoratedFeature1171.INSTANCE && feature.config() instanceof DecoratedFeature1171.Config decorated) {
            inner = decorated.feature();
            modifiers.addAll(decorated.placement());
        } else {
            inner = Holder.direct(feature);
        }
        modifiers.add(BiomeFilter.biome());
        return Holder.direct(new PlacedFeature(inner, List.copyOf(modifiers)));
    }

    /** {@code generation.addFeature(step, configuredFeature)} (a biome builder, Forge's or the game's). */
    public static BiomeGenerationSettings.Builder addFeature(BiomeGenerationSettings.PlainBuilder builder, GenerationStep.Decoration step, ConfiguredFeature<?, ?> feature) {
        return Worldgen1192.addFeature(builder, step, placed(feature));
    }

    /** {@code generation.addFeature(stepIndex, () -> configuredFeature)}. */
    public static BiomeGenerationSettings.Builder addFeature(BiomeGenerationSettings.PlainBuilder builder, int step, Supplier<?> feature) {
        return Worldgen1192.addFeature(builder, step, placed((ConfiguredFeature<?, ?>) feature.get()));
    }
}

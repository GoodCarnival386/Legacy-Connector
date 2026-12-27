package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.kylebeep.legacyconnector.v1_14_4.migrate.Worldgen1144;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;
import org.kylebeep.legacyconnector.v1_17_1.world.FeatureDecorator1171;

/**
 * 1.13's {@code CompositeFeature} (a feature, its configuration, where it goes and how often), which 1.14 made a configured feature. A mod makes one or
 * extends it: {@code super(feature, config, placement, placementConfig)} becomes the constructor of a decorated configured feature.
 */
public final class Features1132 {
    private Features1132() {}

    private static ConfiguredFeature<?, ?> composite(Feature<?> feature, FeatureConfiguration config, FeatureDecorator1171<?> placement, DecoratorConfiguration1171 placementConfig) {
        return Worldgen1144.makeComposite(feature, config, placement, placementConfig);
    }

    /** 1.13's {@code CompositeFlowerFeature}: a flower, which has no configuration, with its placement. */
    public static ConfiguredFeature<?, ?> flower(org.kylebeep.legacyconnector.v1_14_4.migrate.FlowerFeature1144 flower, FeatureDecorator1171<?> placement,
            DecoratorConfiguration1171 placementConfig) {
        return composite(flower, NoneFeatureConfiguration.INSTANCE, placement, placementConfig);
    }

    /** The feature of the configured feature the composite is now. */
    public static Feature<?> compositeFeature(Feature<?> feature, FeatureConfiguration config, FeatureDecorator1171<?> placement, DecoratorConfiguration1171 placementConfig) {
        return composite(feature, config, placement, placementConfig).feature();
    }

    /** Its configuration. */
    public static FeatureConfiguration compositeConfig(Feature<?> feature, FeatureConfiguration config, FeatureDecorator1171<?> placement,
            DecoratorConfiguration1171 placementConfig) {
        return composite(feature, config, placement, placementConfig).config();
    }

    /** The configuration a composite's own {@code place} was called with ({@code composite}: the receiver the table's form hands over). */
    public static NoneFeatureConfiguration none(Object composite) {
        return NoneFeatureConfiguration.INSTANCE;
    }

    /** What a tree of 1.13 is made with where 1.14 asked for the reader of its configuration: it had none. */
    public static java.util.function.Function<Object, NoneFeatureConfiguration> noConfiguration() {
        return dynamic -> NoneFeatureConfiguration.INSTANCE;
    }

    /** 1.13's tree set its blocks in the world it was handed; 1.14 only shows it as a thing to read and write. */
    public static net.minecraft.world.level.LevelAccessor level(net.minecraft.world.level.LevelSimulatedRW level) {
        return (net.minecraft.world.level.LevelAccessor) level;
    }

    /** {@code tree.setLogBlock(logs, level, pos, state)}: a log is remembered for the leaves. */
    public static void setLog(org.kylebeep.legacyconnector.v1_14_4.migrate.TreeFeature1144<?> tree, java.util.Set<net.minecraft.core.BlockPos> logs,
            net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        tree.setBlock(logs, level, pos, state, new net.minecraft.world.level.levelgen.structure.BoundingBox(pos));
    }
}

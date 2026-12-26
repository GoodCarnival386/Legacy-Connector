package org.kylebeep.legacyconnector.v1_19_2.migrate;

import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * Forward stage C (1.19.2 -> 1.20.1): {@code FungusBlock(Properties, Supplier<Holder<ConfiguredFeature<HugeFungusConfiguration, ?>>>)}. 1.19.3 gave the
 * fungus the key of its feature and the block it grows on instead; 1.19.2 took both from the supplied feature (its key, and its configuration's
 * {@code validBaseState}). The supplier is asked once, at construction: a feature not there yet (a mod registering it later) leaves a key nothing is
 * registered under (bone meal then grows nothing) and no ground block. A subclass that overrides growth (the usual case for a mod fungus) is not affected.
 * Row: forward/1.19.2/mc-calls.tsv (stage 1, blocks).
 */
public final class Fungus1192 {
    private Fungus1192() {}

    /** A placeholder for the supplied feature's key: the supplier is asked when a server starts ({@link LateFeatures1192}). */
    public static ResourceKey<ConfiguredFeature<?, ?>> featureKey(Supplier<?> feature) {
        return LateFeatures1192.placeholder(feature);
    }

    /** The block the huge fungus grows on: air until {@link LateFeatures1192} knows the feature. */
    public static Block groundBlock(Supplier<?> feature) {
        return Blocks.AIR;
    }
}

package org.kylebeep.legacyconnector.core.worldgen;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Legacy world generators in superflat worlds. FML ran every {@code IWorldGenerator} for every chunk of every world: {@code GameRegistry.generateWorld} came
 * after the chunk generator's {@code populate}, whatever that did (a mod that wants none in a flat world asks for the world type). Here the generators are
 * biome features, and a superflat world without the "decoration" setting drops all features of its biome: it gets the legacy ones back.
 */
public final class FlatWorldGenerators {
    /** Settings whose biome features are the legacy ones only. */
    private static final Map<FlatLevelGeneratorSettings, Boolean> BARE = Collections.synchronizedMap(new WeakHashMap<>());

    private FlatWorldGenerators() {}

    /**
     * The generation settings a superflat world made of its biome, with the biome's legacy generators.
     *
     * @param biome the biome's own features by step
     * @param made  what the superflat settings kept
     * @param add   adds a feature to a step of the settings being built
     * @param build builds them again
     */
    public static BiomeGenerationSettings complete(FlatLevelGeneratorSettings settings, List<HolderSet<PlacedFeature>> biome, BiomeGenerationSettings made,
            BiConsumer<Integer, Holder<PlacedFeature>> add, Supplier<BiomeGenerationSettings> build) {
        for (HolderSet<PlacedFeature> step : made.features()) for (Holder<PlacedFeature> f : step) if (legacy(f)) return made;
        boolean added = false;
        for (int step = 0; step < biome.size(); step++) {
            for (Holder<PlacedFeature> f : biome.get(step)) {
                if (!legacy(f)) continue;
                add.accept(step, f);
                added = true;
            }
        }
        if (!added) return made;
        BARE.put(settings, Boolean.TRUE);
        return build.get();
    }

    private static boolean legacy(Holder<PlacedFeature> placed) {
        if (!placed.isBound() || !placed.value().feature().isBound()) return false;
        Feature<?> feature = placed.value().feature().value().feature();
        return feature instanceof LegacyWorldGenFeature || feature instanceof LegacyGeneratorFeature || feature instanceof LegacyGeneratorDeepFeature;
    }

    /** Whether the level is a superflat one that does not decorate: only the mods' generators run there, the biome's decorator does not. */
    public static boolean undecorated(WorldGenLevel level) {
        return level.getLevel().getChunkSource().getGenerator() instanceof FlatLevelSource flat && BARE.containsKey(flat.settings());
    }
}

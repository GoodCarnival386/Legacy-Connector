package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.biome.BiomeGenerationSettings;

/**
 * 1.16's {@code ConfiguredSurfaceBuilder} (the blocks a biome laid on top of its terrain). 1.18 replaced per-biome surface builders by the
 * dimension's surface rules, which give every biome of a modern overworld the grass/dirt surface of 1.16's default builder. A 1.16 biome's
 * surface builder is kept as a named value and does not change the biome; {@code ConfiguredSurfaceBuilders} constants read through
 * {@link #named} ({@code forward/1.16.5/mc-fields.tsv}).
 */
public final class ConfiguredSurfaceBuilder1165 {
    private static final Map<String, ConfiguredSurfaceBuilder1165> NAMED = new ConcurrentHashMap<>();

    private final String name;

    private ConfiguredSurfaceBuilder1165(String name) {
        this.name = name;
    }

    /** {@code ConfiguredSurfaceBuilders.<name>} of 1.16. */
    public static ConfiguredSurfaceBuilder1165 named(String name) {
        return NAMED.computeIfAbsent(name, ConfiguredSurfaceBuilder1165::new);
    }

    /** 1.16 {@code BiomeGenerationSettings.Builder.surfaceBuilder(...)}: the dimension's surface rules give the surface now. */
    public static BiomeGenerationSettings.Builder surfaceBuilder(BiomeGenerationSettings.Builder builder, ConfiguredSurfaceBuilder1165 surface) {
        return builder;
    }

    @Override
    public String toString() {
        return "ConfiguredSurfaceBuilder[" + name + "]";
    }
}

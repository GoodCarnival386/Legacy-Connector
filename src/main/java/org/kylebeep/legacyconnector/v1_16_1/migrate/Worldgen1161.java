package org.kylebeep.legacyconnector.v1_16_1.migrate;

import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.kylebeep.legacyconnector.v1_15_2.migrate.BiomeConfigs1152;

/** What 1.16.2 changed around biomes, features and worlds for a 1.16.1 jar, where forward stage A0's helpers have other signatures. */
public final class Worldgen1161 {
    private Worldgen1161() {}

    /** {@code BiomeDefaultFeatures.NORMAL_TREE_CONFIG} and its siblings: 1.16's tree configuration (1.15: {@code SmallTreeConfiguration}). */
    public static TreeConfiguration tree(String name) {
        return name.startsWith("MEGA_") || name.startsWith("DARK_OAK") ? BiomeConfigs1152.megaTree(name) : BiomeConfigs1152.smallTree(name);
    }

    /**
     * {@code Biome.BiomeBuilder.optimalParameters(list)}: the climate points at which the biome is chosen in the Nether. 1.16.2 moved them into the
     * Nether's biome source, which this does not feed: the biome is registered, and appears where the mod places it by other means.
     */
    public static Biome.BiomeBuilder optimalParameters(Biome.BiomeBuilder builder, List<?> parameters) {
        return builder;
    }

    public static Level level(Level level) {
        return level;
    }

    public static ResourceKey<DimensionType> dimensionTypeKey(Level level) {
        return level.dimensionTypeRegistration().unwrapKey().orElse(net.minecraft.world.level.dimension.BuiltinDimensionTypes.OVERWORLD);
    }
}

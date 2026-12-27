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

    /** 1.16.1's {@code configuredFeature.place(world, structures, generator, random, pos)}: 1.16.2 dropped the structure manager. */
    public static boolean place(net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> feature, net.minecraft.world.level.WorldGenLevel level,
                                net.minecraft.world.level.StructureManager structures, net.minecraft.world.level.chunk.ChunkGenerator generator,
                                java.util.Random random, net.minecraft.core.BlockPos pos) {
        return org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152.placeConfigured(feature, level, generator, random, pos);
    }

    /** The same call on a feature, with its configuration. */
    public static boolean placeFeature(net.minecraft.world.level.levelgen.feature.Feature<?> feature, net.minecraft.world.level.WorldGenLevel level,
                                       net.minecraft.world.level.StructureManager structures, net.minecraft.world.level.chunk.ChunkGenerator generator,
                                       java.util.Random random, net.minecraft.core.BlockPos pos,
                                       net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration config) {
        return org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152.placeFeature(feature, level, generator, random, pos, config);
    }

    /** The structure manager of the world being generated, for a mod's 1.16.1 {@code Feature.place}. */
    public static net.minecraft.world.level.StructureManager structures(net.minecraft.world.level.WorldGenLevel level) {
        net.minecraft.server.level.ServerLevel server = level.getLevel();
        return level instanceof net.minecraft.server.level.WorldGenRegion region ? server.structureManager().forWorldGenRegion(region) : server.structureManager();
    }

    /** The same for the bridge onto a mod's 1.16.1 override ({@code forward/1.16.1/mc-bridges.tsv}). */
    public static net.minecraft.world.level.StructureManager structures(net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<?> context) {
        return structures(context.level());
    }

    /** 1.16.1's {@code BaseFireBlock.canBePlacedAt(level, pos)}: 1.16.2 added the face the fire is placed from. */
    public static boolean canPlaceFire(net.minecraft.world.level.LevelAccessor level, net.minecraft.core.BlockPos pos) {
        return level instanceof net.minecraft.world.level.Level l && net.minecraft.world.level.block.BaseFireBlock.canBePlacedAt(l, pos, net.minecraft.core.Direction.UP);
    }
}

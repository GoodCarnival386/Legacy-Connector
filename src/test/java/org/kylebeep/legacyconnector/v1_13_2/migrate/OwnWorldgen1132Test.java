package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilder1165;
import org.kylebeep.legacyconnector.v1_16_5.migrate.SurfaceBuilderConfiguration1165;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratorConfiguration1171;

/** What a 1.13.2 mod's own surface builder, feature and placement stand on. */
class OwnWorldgen1132Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void anOwnSurfaceBuilderIsAskedForItsColumn() {
        int[] asked = new int[3];
        SurfaceBuilder1165 own = new SurfaceBuilder1132() {
            @Override
            public void apply(Random random, ChunkAccess chunk, Biome biome, int x, int z, int height, double noise, BlockState defaultBlock,
                    BlockState defaultFluid, int seaLevel, long seed, SurfaceBuilderConfiguration1165 config) {
                asked[0] = x;
                asked[1] = z;
                asked[2] = height;
            }
        };
        own.initNoise(5);
        own.apply(new Random(), null, null, 3, 4, 70, 0.0, null, null, 63, 5, (SurfaceBuilderConfiguration1165) null);
        assertEquals(List.of(3, 4, 70), List.of(asked[0], asked[1], asked[2]));
    }

    /** Places twice, beside and above the place it was given, as a mod's {@code BasePlacement} does with the feature it is handed. */
    private static final class Twice implements Features1132.Placer {
        @Override
        @SuppressWarnings({"unchecked", "rawtypes"})
        public boolean func_201491_a_(LevelAccessor level, ChunkGenerator generator, Random random, BlockPos pos, DecoratorConfiguration1171 config,
                Feature<?> feature, FeatureConfiguration featureConfig) {
            assertSame(NoneFeatureConfiguration.INSTANCE, featureConfig);
            BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
            at.setWithOffset(pos, 1, 0, 0);
            ((Feature) feature).place(new FeaturePlaceContext(java.util.Optional.empty(), null, null, null, at, featureConfig));
            at.setWithOffset(pos, 0, 2, 0);
            return ((Feature) feature).place(new FeaturePlaceContext(java.util.Optional.empty(), null, null, null, at, featureConfig));
        }
    }

    @Test
    void anOwnPlacementAnswersWhereItWouldHavePlaced() {
        assertEquals(List.of(new BlockPos(11, 0, 20), new BlockPos(10, 2, 20)),
                Features1132.positions(new Twice(), null, null, new Random(), null, new BlockPos(10, 0, 20)).toList());
        assertEquals(List.of(BlockPos.ZERO), Features1132.positions("no placer", null, null, new Random(), null, BlockPos.ZERO).toList());
    }

    @Test
    void configurationsOfBlocksAreThoseOfTheirStates() {
        assertNotNull(Features1132.noConfigurationCodec());
        assertSame(Blocks.STONE.defaultBlockState(), Features1132.state(Blocks.STONE));
        assertEquals(List.of(Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState()), Features1132.states(List.of(Blocks.DIRT, Blocks.GRASS_BLOCK)));
        assertSame(Fluids.LAVA.defaultFluidState(), Features1132.fluid(Fluids.LAVA));
    }
}

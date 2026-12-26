package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.invoke.MethodType;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.junit.jupiter.api.Test;

/** Which super calls are the old {@code Feature.place} that {@link SuperCalls} answers with the game's {@code place(FeaturePlaceContext)}. */
class SuperCallsFeaturePlaceTest {
    private static MethodType place(Class<?> level, Class<?> config) {
        return MethodType.methodType(boolean.class, level, ChunkGenerator.class, Random.class, BlockPos.class, config);
    }

    @Test
    void theOldPlaceOfAnyVanillaFeature() {
        assertTrue(SuperCalls.oldFeaturePlace(OreFeature.class, "place", place(LevelAccessor.class, OreConfiguration.class)));
        assertTrue(SuperCalls.oldFeaturePlace(TreeFeature.class, "place", place(WorldGenLevel.class, TreeConfiguration.class)));
        assertFalse(SuperCalls.oldFeaturePlace(Object.class, "place", place(LevelAccessor.class, OreConfiguration.class)));
        assertFalse(SuperCalls.oldFeaturePlace(Feature.class, "generate", place(LevelAccessor.class, OreConfiguration.class)));
        assertFalse(SuperCalls.oldFeaturePlace(OreFeature.class, "place", place(LevelAccessor.class, Object.class)));
    }
}

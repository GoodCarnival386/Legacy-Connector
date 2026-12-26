package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyMegaTreeGrower;

/** {@link VanillaTreeGrower1165} for the growers of 2x2 patches, which were {@code AbstractMegaTreeGrower}s: dark oak, spruce and jungle. */
public class VanillaMegaTreeGrower1165 extends LegacyMegaTreeGrower {
    private final TreeGrower grower;

    public VanillaMegaTreeGrower1165(TreeGrower grower) {
        this.grower = grower;
    }

    @Override
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return grower.getConfiguredFeature(random, hasFlowers);
    }

    @Override
    @SuppressWarnings("unchecked")
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredMegaFeature(RandomSource random) {
        try {
            Method mega = TreeGrower.class.getDeclaredMethod("getConfiguredMegaFeature", RandomSource.class);
            mega.setAccessible(true);
            return (ResourceKey<ConfiguredFeature<?, ?>>) mega.invoke(grower, random);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public boolean growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random) {
        return VanillaGrowers1165.changed(getClass()) ? super.growTree(level, generator, pos, state, random)
                : grower.growTree(level, generator, pos, state, random);
    }

    @Override
    public TreeGrower legacyconnector$hostGrower() {
        return grower;
    }
}

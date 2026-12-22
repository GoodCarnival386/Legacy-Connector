package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/**
 * Stands in for {@code net.minecraft.world.level.block.grower.AbstractTreeGrower} (1.20.1); {@code TreeGrower} is a final class of keys in 1.21.1. A sapling built
 * from a subclass gets a {@code TreeGrower} for the keys this object answers (see {@link ApiCompat#saplingGrower}).
 */
public abstract class LegacyTreeGrower {
    /** Null: no tree. Not abstract, since a 1.14 grower answers a tree feature instead (forward stage Z0, {@code Trees1144}). */
    @Nullable
    protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
        return null;
    }

    public boolean growTree(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random) {
        ResourceKey<ConfiguredFeature<?, ?>> key = getConfiguredFeature(random, hasFlowers(level, pos));
        if (key == null) return false;
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(key);
        if (feature.isEmpty()) return false;
        // as Forge's grower and the game's: another mod may change or stop the tree
        var event = net.neoforged.neoforge.event.EventHooks.fireBlockGrowFeature(level, random, pos, feature.get());
        if (event.isCanceled() || event.getFeature() == null) return false;
        BlockState air = Blocks.AIR.defaultBlockState();
        level.setBlock(pos, air, 4);
        if (event.getFeature().value().place(level, generator, random, pos)) {
            if (level.getBlockState(pos) == air) level.sendBlockUpdated(pos, state, air, 2);
            return true;
        }
        level.setBlock(pos, state, 4);
        return false;
    }

    /**
     * The game's grower this one stands for (a stand-in of a vanilla grower class, as 1.16's {@code OakTree}), or null: a sapling built from it uses
     * that grower itself ({@link ApiCompat#saplingGrower}).
     */
    @Nullable
    public net.minecraft.world.level.block.grower.TreeGrower legacyconnector$hostGrower() {
        return null;
    }

    private static final ClassValue<Boolean> GROWS_ITSELF = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            for (Class<?> c = type; c != null && c != LegacyTreeGrower.class; c = c.getSuperclass()) {
                try {
                    c.getDeclaredMethod("growTree", ServerLevel.class, ChunkGenerator.class, BlockPos.class, BlockState.class, RandomSource.class);
                    return true;
                } catch (NoSuchMethodException | LinkageError ignored) {
                    // not on this class
                }
            }
            return false;
        }
    };

    /**
     * Whether this grower's own {@code growTree} has to run: a mod overrides it, or it is a grower of 2x2 patches ({@link LegacyMegaTreeGrower}), whose mega
     * tree the game's grower, made without keys, knows nothing of. The others grow through the game's, which asks {@link #getConfiguredFeature}.
     */
    public final boolean legacyconnector$growsItself() {
        return GROWS_ITSELF.get(getClass());
    }

    private static boolean hasFlowers(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.MutableBlockPos.betweenClosed(pos.below().north(2).west(2), pos.above().south(2).east(2))) {
            if (level.getBlockState(p).is(BlockTags.FLOWERS)) return true;
        }
        return false;
    }
}

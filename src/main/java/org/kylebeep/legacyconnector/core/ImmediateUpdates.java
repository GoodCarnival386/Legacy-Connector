package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import org.kylebeep.legacyconnector.core.worldgen.RegionChunks;

/**
 * The old worlds' {@code scheduledUpdatesAreImmediate}: while a generator has it on, a scheduled update runs at once, so that a liquid flows to its end
 * before the generator goes on. Here is what the versions share.
 */
public final class ImmediateUpdates {
    private ImmediateUpdates() {}

    /**
     * Whether a generation step can reach everything within {@code range} blocks. The old worlds asked whether those chunks are loaded; here it is the chunks
     * the step may write, whichever others are there: the same seed must give the same land.
     */
    public static boolean reaches(WorldGenRegion region, int x, int z, int range) {
        for (int cx = x - range >> 4; cx <= x + range >> 4; cx++) {
            for (int cz = z - range >> 4; cz <= z + range >> 4; cz++) if (!RegionChunks.writable(region, cx, cz)) return false;
        }
        return true;
    }

    /** Whether the game's own liquid stands there: its still and its flowing block are one now, and the old name of the one written may not be the one read. */
    public static boolean liquid(LevelAccessor level, BlockPos pos, Block block) {
        return block instanceof LiquidBlock && level.getBlockState(pos).is(block);
    }

    /** The game's own water or lava at the place flows one step, as it is a fluid now and its block has no update. False: another block. */
    public static boolean flow(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LiquidBlock)) return false;
        state.getFluidState().tick(level, pos);
        return true;
    }

    /** A block of the game in a generation step: its update needs the running level, so it is due as soon as the chunk is there. */
    public static void whenThere(LevelAccessor region, BlockPos pos, Block block) {
        var state = region.getBlockState(pos);
        if (state.getBlock() instanceof LiquidBlock) region.scheduleTick(pos, state.getFluidState().getType(), 0);
        else region.scheduleTick(pos, block, 0);
    }
}

package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The state a block's callback was given is the state the world answers at that place while it runs. In 1.12.2 both were the one object of the chunk
 * (World.neighborChanged and WorldServer.updateBlocks read it with getBlockState and pass it on), and the game's own code counts on it: redstone
 * dust writes its new power only when {@code world.getBlockState(pos) == state} and tells its neighbours either way. Where the two differ (a state
 * that carries what the tile entity holds) the dust stayed dark and the updates went round until the game cut them off.
 *
 * <p>Only the server's callbacks are noted, so there is one at a time; null nearly always, which is all a read asks then.
 */
public final class HandedState1122 {
    private record Handed(Thread thread, BlockGetter level, BlockPos pos, BlockState modern, IBlockState legacy) {}

    private static volatile Handed current;

    private HandedState1122() {}

    /** Runs a callback that was given {@code legacy} for the block {@code modern} at that place. */
    public static void during(BlockGetter level, BlockPos pos, BlockState modern, IBlockState legacy, Runnable callback) {
        Handed before = current;
        current = new Handed(Thread.currentThread(), level, pos.immutable(), modern, legacy);
        try {
            callback.run();
        } finally {
            current = before;
        }
    }

    /** Whether a callback with such a state is running at all. */
    public static boolean any() {
        return current != null;
    }

    /** The state handed to the callback running for the block at that place, or null. */
    public static IBlockState at(BlockGetter level, BlockPos pos, BlockState modern) {
        Handed h = current;
        return h != null && h.modern == modern && h.level == level && h.pos.equals(pos) && h.thread == Thread.currentThread() ? h.legacy : null;
    }
}

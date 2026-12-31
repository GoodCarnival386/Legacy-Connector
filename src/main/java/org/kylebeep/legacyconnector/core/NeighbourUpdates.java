package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_7_10.bridge.DeferredGenWrites;

/**
 * Neighbour updates of a legacy block write at the edge of the loaded area. The write tells the blocks around it, and telling one reads it: 1.7.10 and
 * 1.12.2 loaded (or generated) the chunk of that neighbour on the spot, which took one chunk's time. The modern game waits on the server thread until its
 * generation threads have finished that chunk, behind everything else they have to do: a structure's tile entity that grows a block two blocks from a
 * border stood the server still for more than a minute. The block itself is placed at once, where the mod wants it; a neighbour in a chunk that is not
 * loaded yet is told when it is ({@link DeferredGenWrites#updateWhenLoaded}, kept over a save), which nothing in a loaded chunk can tell from before.
 *
 * <p>Only while a legacy mod writes (or notifies) from the server thread: updates of the game and of modern mods are left as they are.
 */
public final class NeighbourUpdates {
    private NeighbourUpdates() {}

    /** Legacy writes with an unloaded chunk beside them that are running. Only the server thread changes it. */
    private static int atEdge;

    /** {@code level.setBlock}, with the updates of neighbours in chunks that are not loaded put off. */
    public static boolean setBlock(LevelAccessor level, BlockPos pos, BlockState state, int flags) {
        return setBlock(level, pos, state, flags, 4);
    }

    /** {@code lampOff}: the ticks after which a lit lamp written where there is no power goes out (up to 1.7.10 four, in 1.12.2 at once: 0). */
    public static boolean setBlock(LevelAccessor level, BlockPos pos, BlockState state, int flags, int lampOff) {
        if (!state.is(Blocks.REDSTONE_LAMP) || !(level instanceof ServerLevel server)) return write(level, pos, state, flags);
        BlockState before = level.getBlockState(pos);
        if (!write(level, pos, state, flags)) return false;
        if (before != state) lampAdded(server, pos, state, lampOff);
        return true;
    }

    /**
     * {@code BlockRedstoneLight.onBlockAdded}: a lamp looked at its power when it was written. Today's does so only when a player places it
     * ({@code getStateForPlacement}), so one that a mod set beside power stayed dark until something changed there. Beside a chunk that is not loaded
     * it stays as written: asking for the power would wait for that chunk.
     */
    private static void lampAdded(ServerLevel level, BlockPos pos, BlockState state, int lampOff) {
        if (level.captureBlockSnapshots || !level.getServer().isSameThread() || level.getBlockState(pos) != state || besideMissing(pos, (cx, cz) -> ReadyChunks.ready(level, cx, cz))) return;
        boolean lit = state.getValue(RedstoneLampBlock.LIT);
        if (level.hasNeighborSignal(pos) == lit) return;
        if (lit && lampOff > 0) level.scheduleTick(pos, state.getBlock(), lampOff);
        else level.setBlock(pos, state.cycle(RedstoneLampBlock.LIT), Block.UPDATE_CLIENTS);
    }

    private static boolean write(LevelAccessor level, BlockPos pos, BlockState state, int flags) {
        if (UnloadingChunk.writing()) UnloadingChunk.wrote(level, pos);
        if (!enter(level, pos)) return level.setBlock(pos, state, flags);
        try {
            return level.setBlock(pos, state, flags);
        } finally {
            atEdge--;
        }
    }

    /** Runs a legacy mod's own notification of the blocks around {@code pos} the same way. */
    public static void notifying(LevelAccessor level, BlockPos pos, Runnable notify) {
        if (!enter(level, pos)) {
            notify.run();
            return;
        }
        try {
            notify.run();
        } finally {
            atEdge--;
        }
    }

    /**
     * Tells one block of the game that something beside it changed, for a legacy mod that called the block's own hook ({@code onNeighborBlockChange},
     * {@code neighborChanged}) instead of the world's notification: redstone mods run through the blocks around a wire themselves. As there, the block
     * answers before the call returns.
     */
    public static void tell(ServerLevel level, BlockPos pos, BlockState state, Block neighbor, BlockPos from) {
        notifying(level, pos, () -> state.handleNeighborChanged(level, pos, neighbor, from, false));
    }

    private static boolean enter(LevelAccessor access, BlockPos pos) {
        if (!(access instanceof ServerLevel level) || !level.getServer().isSameThread() || !besideMissing(pos, (cx, cz) -> ReadyChunks.ready(level, cx, cz))) return false;
        atEdge++;
        return true;
    }

    interface Loaded {
        boolean chunk(int cx, int cz);
    }

    /** Whether a chunk within two blocks (an update passes through a neighbour, as redstone and comparators do) is not loaded. */
    static boolean besideMissing(BlockPos pos, Loaded loaded) {
        int cx = pos.getX() >> 4, cz = pos.getZ() >> 4, x = pos.getX() & 15, z = pos.getZ() & 15;
        if (x > 1 && x < 14 && z > 1 && z < 14) return false;
        int x0 = x <= 1 ? -1 : 0, x1 = x >= 14 ? 1 : 0, z0 = z <= 1 ? -1 : 0, z1 = z >= 14 ? 1 : 0;
        for (int dx = x0; dx <= x1; dx++) {
            for (int dz = z0; dz <= z1; dz++) if ((dx | dz) != 0 && !loaded.chunk(cx + dx, cz + dz)) return true;
        }
        return false;
    }

    /** Asked before the game updates the block at {@code pos}: true when its chunk is not loaded and a legacy write is the cause. It is updated on arrival. */
    public static boolean putOff(LevelAccessor access, BlockPos pos, BlockState source) {
        if (atEdge == 0 || !(access instanceof ServerLevel level) || !level.getServer().isSameThread() || level.isOutsideBuildHeight(pos)
                || ReadyChunks.ready(level, pos.getX() >> 4, pos.getZ() >> 4)) return false;
        DeferredGenWrites.updateWhenLoaded(level, pos, source);
        return true;
    }

    private static final Direction[] SHAPE_ORDER = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH, Direction.DOWN, Direction.UP};

    /**
     * {@code Block.updateFromNeighbourShapes} (its order), without the sides whose chunk is not loaded: the block connects to those when they arrive, as
     * the neighbour's update refreshes the shapes around it.
     */
    public static BlockState connected(BlockState state, LevelAccessor access, BlockPos pos) {
        if (!(access instanceof ServerLevel level) || !level.getServer().isSameThread()) return Block.updateFromNeighbourShapes(state, access, pos);
        for (Direction side : SHAPE_ORDER) {
            BlockPos at = pos.relative(side);
            if (ReadyChunks.ready(level, at.getX() >> 4, at.getZ() >> 4)) state = state.updateShape(side, level.getBlockState(at), level, pos, at);
        }
        return state;
    }

    /** Whether {@code from} is two blocks away in a straight line: a comparator update that went through a solid block (every other update comes from beside). */
    public static boolean throughABlock(net.minecraft.core.BlockPos pos, net.minecraft.core.BlockPos from) {
        int x = Math.abs(pos.getX() - from.getX()), y = Math.abs(pos.getY() - from.getY()), z = Math.abs(pos.getZ() - from.getZ());
        return x + y + z == 2 && (x == 2 || y == 2 || z == 2);
    }
}

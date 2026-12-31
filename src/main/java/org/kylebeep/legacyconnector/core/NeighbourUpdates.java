package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ObserverBlock;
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

    private static final Direction[] AROUND = {Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH};

    /**
     * {@link #notifying} for the blocks around {@code pos} (but {@code skip}, which may be null). Up to 1.12.2 a torch, a plant or a door looked at its
     * support when it was notified; today that is the shape update, which a notification does not make. So the game's blocks look around after it.
     */
    public static void notifyingAround(LevelAccessor level, BlockPos pos, Direction skip, Runnable notify) {
        notifying(level, pos, notify);
        if (!(level instanceof ServerLevel server) || !server.getServer().isSameThread()) return;
        for (Direction side : AROUND) if (side != skip) lookAround(server, pos.relative(side), side.getOpposite());
    }

    /** {@link #notifying} for the one block at {@code told}, which looks around as in {@link #notifyingAround}; {@code source} is the block that changed. */
    public static void notifyingOne(LevelAccessor level, BlockPos told, BlockPos source, Runnable notify) {
        notifying(level, source, notify);
        if (level instanceof ServerLevel server && server.getServer().isSameThread()) lookAround(server, told, null);
    }

    /**
     * The shape update of a block of the game (or of a modern mod) from the side {@code from}, and from the others when its support is gone. Nothing is
     * written unless the block changes, so two blocks that notify each other come to rest. The hosted legacy blocks have been asked by the notification
     * itself; an observer would take it for a change of the block it watches. Beside a chunk that is not loaded nothing is read: the server never waits here.
     */
    private static void lookAround(ServerLevel level, BlockPos pos, Direction from) {
        if (level.isOutsideBuildHeight(pos) || !ReadyChunks.ready(level, pos.getX() >> 4, pos.getZ() >> 4)) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.getBlock() instanceof ObserverBlock || HOSTED.get(state.getBlock().getClass())
                || besideMissing(pos, (cx, cz) -> ReadyChunks.ready(level, cx, cz))) return;
        BlockState now = state;
        if (from != null) {
            BlockPos beside = pos.relative(from);
            now = state.updateShape(from, level.getBlockState(beside), level, pos, beside);
        }
        if (now == state && !state.canSurvive(level, pos)) now = connected(state, level, pos);
        if (now != state) Block.updateOrDestroy(state, now, level, pos, Block.UPDATE_ALL);
    }

    /** Whether a block class runs a legacy mod's block, whose own neighbour callback decides. */
    private static final ClassValue<Boolean> HOSTED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyBlockHostBase.class.isAssignableFrom(type)
                    || org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockHostBase.class.isAssignableFrom(type)
                    || org.kylebeep.legacyconnector.vb1_7_3.LegacyB173Block.class.isAssignableFrom(type);
        }
    };

    /** {@link #tell} up to 1.12.2, where the block also looked at its support ({@link #notifyingAround}). */
    public static void tellAndLook(ServerLevel level, BlockPos pos, BlockState state, Block neighbor, BlockPos from) {
        tell(level, pos, state, neighbor, from);
        lookAround(level, pos, null);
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
}

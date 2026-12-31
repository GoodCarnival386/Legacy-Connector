package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The note and the last redstone state of the game's note block, for the tile entity legacy mods get for it. They were fields of one tile entity that
 * stayed with the block; today they are the block's state, so each read and write of the fields goes there, whichever view it is made through. As with the
 * field, a write tells no neighbour. A block in a chunk that is not loaded is left alone: the view keeps what it last saw.
 */
public final class NoteState {
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private NoteState() {}

    private static BlockState at(LevelAccessor level, BlockPos pos) {
        if (level == null || pos == null || level instanceof ServerLevel s && !ReadyChunks.ready(s, pos.getX() >> 4, pos.getZ() >> 4)) return null;
        BlockState state = level.getBlockState(pos);
        return state.hasProperty(NoteBlock.NOTE) && state.hasProperty(NoteBlock.POWERED) ? state : null;
    }

    public static byte note(LevelAccessor level, BlockPos pos, byte seen) {
        BlockState state = at(level, pos);
        return state == null ? seen : state.getValue(NoteBlock.NOTE).byteValue();
    }

    public static void setNote(LevelAccessor level, BlockPos pos, byte note) {
        BlockState state = at(level, pos);
        int value = Math.max(0, Math.min(24, note));
        if (state != null && state.getValue(NoteBlock.NOTE) != value) level.setBlock(pos, state.setValue(NoteBlock.NOTE, value), QUIET);
    }

    public static boolean powered(LevelAccessor level, BlockPos pos, boolean seen) {
        BlockState state = at(level, pos);
        return state == null ? seen : state.getValue(NoteBlock.POWERED);
    }

    public static void setPowered(LevelAccessor level, BlockPos pos, boolean powered) {
        BlockState state = at(level, pos);
        if (state != null && state.getValue(NoteBlock.POWERED) != powered) level.setBlock(pos, state.setValue(NoteBlock.POWERED, powered), QUIET);
    }
}

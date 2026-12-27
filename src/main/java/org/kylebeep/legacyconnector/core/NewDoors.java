package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.kylebeep.legacyconnector.core.flatten.VanillaFlattening;

/**
 * Doors an old version did not have (1.7.10 knew one wooden door, 1.12.2 no cherry or crimson one; modern mods' doors): old code sees a plain block there,
 * without a door's metadata. The paths its mobs walk are the modern game's and lead through every door a hand opens, so the old door tasks have to
 * take these as well.
 */
public final class NewDoors {
    private NewDoors() {}

    /** The state if it is such a door, one that a hand opens; else null. {@code lastId}: the version's last block id. */
    public static BlockState of(BlockState state, int lastId) {
        if (state == null || !(state.getBlock() instanceof DoorBlock) || !DoorBlock.isWoodenDoor(state)) return null;
        int key = VanillaFlattening.legacyKey(state.getBlock().defaultBlockState());
        return key >= 0 && key >> 4 <= lastId ? null : state;
    }

    /** The door at a place of a loaded chunk. */
    public static BlockState at(Level level, BlockPos pos, int lastId) {
        return level == null || !level.hasChunkAt(pos) ? null : of(level.getBlockState(pos), lastId);
    }

    /** The metadata a wooden door in this state had: the lower half's facing and open bit, the upper half's hinge and power. */
    public static int metadata(BlockState door) {
        if (door.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            return 8 | (door.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT ? 1 : 0) | (door.getValue(DoorBlock.POWERED) ? 2 : 0);
        }
        return door.getValue(DoorBlock.FACING).getClockWise().get2DDataValue() | (door.getValue(DoorBlock.OPEN) ? 4 : 0);
    }

    /** Opens or shuts it, both halves, with its own sound. */
    public static void setOpen(Level level, BlockPos pos, BlockState door, boolean open) {
        ((DoorBlock) door.getBlock()).setOpen(null, level, door, pos, open);
    }
}

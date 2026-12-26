package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge 25's {@code block.canBeConnectedTo(state, level, pos, side)}: its fences, walls and panes asked the neighbour, and themselves, before their own
 * rules. Only a 1.13.2 block that wrote the method gets this mark ({@code forward/1.13.2/mc-bridges.tsv}); Forge 26 and later declared it and never
 * called it, so no other block is asked.
 */
public interface OldConnect1132 {
    default boolean canBeConnectedTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return false;
    }

    /**
     * Whether a fence, wall or pane {@code self} connects to {@code neighbour} because one of the two says so. {@code face} is the neighbour's side
     * that looks at {@code self}, as the game asks whether that face is sturdy.
     */
    static boolean connects(Block self, BlockState neighbour, BlockGetter level, BlockPos neighbourPos, Direction face) {
        if (neighbour.getBlock() instanceof OldConnect1132 other && other.canBeConnectedTo(neighbour, level, neighbourPos, face)) return true;
        return self instanceof OldConnect1132 own
                && own.canBeConnectedTo(self.defaultBlockState(), level, neighbourPos.relative(face), face.getOpposite());
    }
}

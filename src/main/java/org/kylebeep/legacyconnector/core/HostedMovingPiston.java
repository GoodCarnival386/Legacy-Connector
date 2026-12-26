package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A moving block of a piston whose tile entity is an old mod's own: it ticks and is drawn with the mod's code, the game's move leaves it alone. */
public abstract class HostedMovingPiston extends PistonMovingBlockEntity {
    protected HostedMovingPiston(BlockPos pos, BlockState state, BlockState moved, Direction direction, boolean extending, boolean source) {
        super(pos, state, moved, direction, extending, source);
    }

    /** One tick of the mod's tile entity, on both sides. */
    public abstract void legacyTick(Level level);
}

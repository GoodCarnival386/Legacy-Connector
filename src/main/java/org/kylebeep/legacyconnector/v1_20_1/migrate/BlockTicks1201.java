package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** {@code BlockBehaviour.randomTick} of 1.14.4 to 1.20.1: a block that asks for random ticks and writes only {@code tick} is ticked by them. */
public final class BlockTicks1201 {
    private BlockTicks1201() {}

    public static void randomTick(Object block, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getBlock() == block) state.tick(level, pos, random);
        // the base of a stair, asked with the stair's state
        else if (block instanceof Block own) StairCalls1201.tick(own, state, level, pos, random);
    }
}

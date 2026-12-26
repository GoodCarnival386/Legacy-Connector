package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The experience of a block the old versions had no class for (sculk, nether gold ore, another mod's ore), for legacy code that asks Forge's
 * {@code getExpDrop} before it breaks the block itself. The old versions' own ores answer in their classes.
 */
public final class NewerExp {
    private NewerExp() {}

    /** What the block gives without silk touch, which the old callers checked themselves; 0 where there is no level to draw from. */
    public static int of(Block block, BlockState state, BlockGetter level, BlockPos pos) {
        if (!(level instanceof LevelAccessor accessor)) return 0;
        return Math.max(0, block.getExpDrop(state == null || state.getBlock() != block ? block.defaultBlockState() : state, accessor, pos, null, null, ItemStack.EMPTY));
    }
}

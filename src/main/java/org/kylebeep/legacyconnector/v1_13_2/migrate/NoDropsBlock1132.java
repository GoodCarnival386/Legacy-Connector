package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 1.13's {@code BlockEmptyDrops}, a class mods extend: a block that drops nothing, whatever breaks it. 1.14 gave such blocks an empty loot table. */
public class NoDropsBlock1132 extends Block implements Blocks1132.DropItem {
    public NoDropsBlock1132(Properties properties) {
        super(properties);
    }

    /** {@code getItemDropped(state, world, pos, fortune)}. */
    @Override
    public ItemLike func_199769_a(BlockState state, Level level, BlockPos pos, int fortune) {
        return Items.AIR;
    }
}

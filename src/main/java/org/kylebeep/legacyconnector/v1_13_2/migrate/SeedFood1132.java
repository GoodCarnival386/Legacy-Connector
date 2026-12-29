package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 1.13's {@code ItemSeedFood}, a class mods extend: food that plants a crop when it is used on top of a block. 1.14 made such items ordinary block items. */
public class SeedFood1132 extends Food1132 {
    private final BlockState crop;

    public SeedFood1132(int healAmount, float saturation, Block crop, Item.Properties properties) {
        super(healAmount, saturation, false, properties);
        this.crop = crop.defaultBlockState();
    }

    @Override
    public InteractionResult useOn(UseOnContext use) {
        Level level = use.getLevel();
        BlockPos above = use.getClickedPos().above();
        if (use.getClickedFace() != Direction.UP || !level.isEmptyBlock(above) || !crop.canSurvive(level, above)) return InteractionResult.PASS;
        level.setBlock(above, crop, 11);
        if (use.getPlayer() instanceof ServerPlayer player) CriteriaTriggers.PLACED_BLOCK.trigger(player, above, use.getItemInHand());
        use.getItemInHand().shrink(1);
        return InteractionResult.SUCCESS;
    }
}

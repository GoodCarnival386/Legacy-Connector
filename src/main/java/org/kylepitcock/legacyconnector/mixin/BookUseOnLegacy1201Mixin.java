package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's book items declared {@code useOn}: it read the clicked block and put the book on a lectern. 1.21.1's lectern block does that before the item is
 * asked, and the items no longer declare the method. Put back ({@code E} rows of {@code forward/1.20.1/mixin-targets.tsv}) with 1.20.1's locals and its
 * lectern test, so mods' injections there (at the test, capturing level, position and state) apply; without one it answers what 1.21.1 answers.
 */
@Mixin(value = {WritableBookItem.class, WrittenBookItem.class}, priority = 100)
public abstract class BookUseOnLegacy1201Mixin extends Item {
    protected BookUseOnLegacy1201Mixin(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.LECTERN)) return InteractionResult.PASS; // the lectern block placed the book already
        return super.useOn(context);
    }
}

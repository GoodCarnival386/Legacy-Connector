package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.block.state.BlockState;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MixinTargetCompat;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code DiggerItem.isCorrectToolForDrops(stack, state)} asked {@code getTier()} whether the tier may drop the block; 1.21.1 reads the tool
 * component in {@code Item}. Put back ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}) with that call, so a mod's change of the tier there still
 * decides: the item's own tier answers what 1.21.1 answers, another tier is tested against its blocks that tier cannot drop
 * ({@link MixinTargetCompat#correctForTier}). Hot path: two tier reads besides the inherited call.
 */
@Mixin(value = DiggerItem.class, priority = 100)
public abstract class DiggerItemTierLegacy1201Mixin extends TieredItem {
    protected DiggerItemTierLegacy1201Mixin(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        boolean own = super.isCorrectToolForDrops(stack, state);
        // the call mods' injections hook (owner DiggerItem); super.getTier() is the item's own tier
        Tier tier = ((DiggerItem) (Object) this).getTier();
        return tier == super.getTier() ? own : MixinTargetCompat.correctForTier(tier, stack, state);
    }
}

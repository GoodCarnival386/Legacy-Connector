package org.kylebeep.legacyconnector.v1_12_2.adapter;

import net.minecraft.world.item.ItemStack;

/**
 * A hosted item whose class may answer {@code getDamage} or {@code setDamage} itself. 1.12.2's {@code attemptDamageItem} set the damage, read it again and
 * broke the tool when that was past its maximum: one that stops there, or pays with energy, stays. The modern game breaks it by the sum it worked out before.
 */
public interface OwnWear1122 {
    /** Whether the stack is worn out by the damage it has now; null when the class leaves its damage to the game. */
    Boolean mcc$wornOut(ItemStack stack);

    /** The damage {@code ItemStack.hurtAndBreak} compares with the maximum after it set it: past every maximum, or short of it, for such an item. */
    static int reached(ItemStack stack, int reached) {
        Boolean worn = stack.getItem() instanceof OwnWear1122 item ? item.mcc$wornOut(stack) : null;
        return worn == null ? reached : worn ? Integer.MAX_VALUE : Integer.MIN_VALUE;
    }
}

package org.kylebeep.legacyconnector.core;

import java.lang.reflect.Field;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.util.ObfuscationReflectionHelper;

/** An item use a mod starts with a length of its own ({@code setItemInUse(stack, ticks)}): the game only knows the item's length. */
public final class ItemUse {
    /** Found on first use: the helper itself loads no class of the game. */
    private static final class Left {
        static final Field TICKS = ObfuscationReflectionHelper.findField(LivingEntity.class, "useItemRemaining");
    }

    private ItemUse() {}

    /** As the old method: nothing for the stack already in use, another stack takes its place, and handlers of the start change the mod's length. */
    public static void start(LivingEntity who, InteractionHand hand, int ticks) {
        ItemStack stack = who.getItemInHand(hand);
        if (ticks <= 0 || stack.isEmpty()) return;
        if (who.isUsingItem()) {
            if (who.getUseItem() == stack) return;
            who.stopUsingItem();
        }
        int own = stack.getUseDuration(who);
        who.startUsingItem(hand);
        if (own == ticks || !who.isUsingItem()) return;
        try {
            Left.TICKS.setInt(who, who.getUseItemRemainingTicks() + ticks - own);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}

package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import org.kylebeep.legacyconnector.core.OldTradeCosts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The price of an old mod's trade takes what the mod's own version took ({@link OldTradeCosts}). */
@Mixin(ItemCost.class)
public abstract class ItemCostOldTradeMixin {
    @ModifyReturnValue(method = "test", at = @At("RETURN"))
    private boolean legacyconnector$oldRule(boolean own, @Local(argsOnly = true) ItemStack given) {
        return OldTradeCosts.takes((ItemCost) (Object) this, given, own);
    }

    @ModifyReturnValue(method = "createStack", at = @At("RETURN"))
    private static ItemStack legacyconnector$withoutTheRule(ItemStack shown) {
        return OldTradeCosts.shown(shown);
    }
}

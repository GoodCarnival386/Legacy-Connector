package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_12_2.adapter.OwnWear1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A hosted 1.12.2 item that keeps its damage itself breaks by the damage it has after the hit ({@link OwnWear1122}). NeoForge's {@code damageItem} is no place
 * for it: it is asked before unbreaking, creative players and the setting of the damage. Every other stack is untouched.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackOwnWear1122Mixin {
    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V",
            index = 5, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;setDamageValue(I)V", shift = At.Shift.AFTER))
    private int legacyconnector$damageAfterTheHit(int reached) {
        return OwnWear1122.reached((ItemStack) (Object) this, reached);
    }
}

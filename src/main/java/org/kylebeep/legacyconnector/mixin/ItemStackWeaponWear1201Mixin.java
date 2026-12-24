package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.WeaponWear1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The wear 1.21.1 adds after a hit does not come on top of what a legacy item's own {@code hurtEnemy} took ({@link WeaponWear1201}). */
@Mixin(ItemStack.class)
public abstract class ItemStackWeaponWear1201Mixin {
    @Inject(method = "postHurtEnemy", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ownWear(LivingEntity target, Player attacker, CallbackInfo ci) {
        if (WeaponWear1201.decidesWear(((ItemStack) (Object) this).getItem())) ci.cancel();
    }
}

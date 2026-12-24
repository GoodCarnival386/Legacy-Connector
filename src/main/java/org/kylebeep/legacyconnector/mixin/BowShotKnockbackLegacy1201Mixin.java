package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ArrowKnockback1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Up to 1.20.1 {@code BowItem.releaseUsing} told the arrow its Punch level; a crossbow never did ({@link ArrowKnockback1201}). */
@Mixin(ProjectileWeaponItem.class)
public abstract class BowShotKnockbackLegacy1201Mixin {
    @Inject(method = "createProjectile", at = @At("RETURN"), require = 0)
    private void legacyconnector$punch(Level level, LivingEntity shooter, ItemStack weapon, ItemStack ammo, boolean crit, CallbackInfoReturnable<Projectile> cir) {
        if ((Object) this instanceof BowItem && cir.getReturnValue() instanceof AbstractArrow arrow) ArrowKnockback1201.shot(arrow, weapon);
    }
}

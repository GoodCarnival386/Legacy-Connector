package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyCrossbowShots;
import org.spongepowered.asm.mixin.Mixin;

/** A mob's shot goes through its 1.20.1 {@code shootCrossbowProjectile} when it has one ({@link LegacyCrossbowShots}). */
@Mixin(CrossbowItem.class)
public abstract class CrossbowShotLegacy1201Mixin {
    @WrapMethod(method = "shootProjectile")
    private void legacyconnector$askShooter(LivingEntity shooter, Projectile projectile, int index, float velocity, float inaccuracy, float angle,
            LivingEntity target, Operation<Void> original) {
        if (!LegacyCrossbowShots.shoot(shooter, target, projectile, angle, () -> original.call(shooter, projectile, index, velocity, inaccuracy, angle, target)))
            original.call(shooter, projectile, index, velocity, inaccuracy, angle, target);
    }
}

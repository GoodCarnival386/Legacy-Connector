package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_20_1.migrate.DamageHooks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/** Forge 1.20.1's hurt and damage events at the places Forge's patch of {@code Player.actuallyHurt}, which does not call its parent posted them ({@link DamageHooks1201}). */
@Mixin(Player.class)
public abstract class PlayerHurtEvents1201Mixin extends LivingEntity {
    private PlayerHurtEvents1201Mixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;isInvulnerableTo(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean legacyconnector$hurtEvent(boolean invulnerable, @Local(argsOnly = true) DamageSource source) {
        return invulnerable || !DamageHooks1201.hurt(this, source, damageContainers.peek());
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;getNewDamage()F"),
            slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setAbsorptionAmount(F)V")))
    private float legacyconnector$damageEvent(float damage, @Local(argsOnly = true) DamageSource source) {
        return DamageHooks1201.damage(this, source, damageContainers.peek());
    }
}

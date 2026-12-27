package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import org.spongepowered.asm.mixin.Mixin;

/** {@link DamageContainerOutsideHurtMixin} for {@code Player.actuallyHurt}, which does not call its parent. */
@Mixin(Player.class)
public abstract class PlayerDamageContainerOutsideHurtMixin extends LivingEntity {
    private PlayerDamageContainerOutsideHurtMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @WrapMethod(method = "actuallyHurt")
    private void legacyconnector$hurtOutsideHurt(DamageSource source, float amount, Operation<Void> original) {
        if (!damageContainers.isEmpty()) {
            original.call(source, amount);
            return;
        }
        damageContainers.push(new DamageContainer(source, amount));
        try {
            original.call(source, amount);
        } finally {
            damageContainers.pop();
        }
    }
}

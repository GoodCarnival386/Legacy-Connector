package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CollisionBoxes1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.12.2's {@code EntityLivingBase.attemptTeleport} asked {@code World.getCollisionBoxes} whether the entity fits where it lands. */
@Mixin(LivingEntity.class)
public abstract class TeleportCollisions1122Mixin {
    @WrapOperation(method = "randomTeleport", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;)Z"), require = 0)
    private boolean legacyconnector$landing1122(Level level, Entity entity, Operation<Boolean> original) {
        return CollisionBoxes1122.noCollision(entity, entity.getBoundingBox(), () -> original.call(level, entity));
    }
}

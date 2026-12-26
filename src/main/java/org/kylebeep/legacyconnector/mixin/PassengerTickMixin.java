package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.core.PassengerTicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A rider's tick ({@link PassengerTicks}). */
@Mixin(ServerLevel.class)
public abstract class PassengerTickMixin {
    @WrapOperation(method = "tickPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;rideTick()V"), require = 0)
    private void legacyconnector$rider(Entity rider, Operation<Void> original) {
        if (!PassengerTicks.canceled(rider)) original.call(rider);
    }
}

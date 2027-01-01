package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.core.ToldPlaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A packet that only turns an old entity leaves it on its way to the server's place (see {@link ToldPlaces}). */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerToldPlacesMixin {
    @WrapOperation(method = "handleMoveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpTargetX()D"), require = 0)
    private double legacyconnector$toldX(Entity entity, Operation<Double> original) {
        return ToldPlaces.told(entity, Direction.Axis.X, original.call(entity));
    }

    @WrapOperation(method = "handleMoveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpTargetY()D"), require = 0)
    private double legacyconnector$toldY(Entity entity, Operation<Double> original) {
        return ToldPlaces.told(entity, Direction.Axis.Y, original.call(entity));
    }

    @WrapOperation(method = "handleMoveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpTargetZ()D"), require = 0)
    private double legacyconnector$toldZ(Entity entity, Operation<Double> original) {
        return ToldPlaces.told(entity, Direction.Axis.Z, original.call(entity));
    }
}

package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import org.kylebeep.legacyconnector.v1_12_2.client.PushOut1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge 1.12.2 asked mods once a tick before pushing the local player out of blocks, and took their answer. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerPushOut1122Mixin {
    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$push1122(double x, double z, CallbackInfo ci) {
        if (PushOut1122.stops((LocalPlayer) (Object) this)) ci.cancel();
    }

    @ModifyExpressionValue(method = "suffocatesAt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private AABB legacyconnector$box1122(AABB own) {
        return PushOut1122.box((LocalPlayer) (Object) this, own);
    }
}

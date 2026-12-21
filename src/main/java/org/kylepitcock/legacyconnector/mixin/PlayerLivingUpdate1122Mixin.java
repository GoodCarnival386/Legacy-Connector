package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.PlayerLivingUpdate1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A player's 1.12.2 {@code LivingUpdateEvent}, posted where 1.12.2 posted it: after the player's own start of tick (noPhysics =
 * isSpectator()) and before the living tick. A cancelled event skips only the living tick, as in 1.12.2. See {@link PlayerLivingUpdate1122}.
 */
@Mixin(Player.class)
public abstract class PlayerLivingUpdate1122Mixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;tick()V"))
    private void legacyconnector$livingUpdate1122(Player self, Operation<Void> original) {
        var hook = PlayerLivingUpdate1122.hook;
        if (hook != null && hook.test(self)) return;
        original.call(self);
    }
}

package org.kylebeep.legacyconnector.mixin;

import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import org.kylebeep.legacyconnector.v1_12_2.entity.Host1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@code EntityPlayerSP.updateRidden}: a 1.12.2 mod's boat is told the keys of the player aboard, whose hands are busy while he rows. */
@Mixin(LocalPlayer.class)
public abstract class OwnBoatKeys1122Mixin {
    @Shadow public Input input;
    @Shadow private boolean handsBusy;

    @Inject(method = "rideTick", at = @At("TAIL"), require = 0)
    private void legacyconnector$ownBoat(CallbackInfo ci) {
        if (!(((LocalPlayer) (Object) this).getVehicle() instanceof Host1122 host) || !(host.mcc$legacy() instanceof EntityBoat boat)) return;
        boat.updateInputs(input.left, input.right, input.up, input.down);
        handsBusy |= input.left || input.right || input.up || input.down;
    }
}

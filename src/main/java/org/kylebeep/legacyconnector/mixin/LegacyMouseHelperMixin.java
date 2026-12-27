package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/**
 * Suppresses vanilla {@code LocalPlayer.turn(double, double)} when a legacy mod is actively consuming raw mouse
 * deltas via {@link legacyconnector.v1_7_10.net.minecraft.util.MouseHelper#mouseXYChange()} (or 1.12.2's). Running at the
 * {@code LocalPlayer.turn} call site lets {@link MouseHandler#turnPlayer} still drain {@code accumulatedDX/DY}
 * so the camera does not snap when the mod stops polling. A helper a mod put in the game's place is asked here, as the old game did every frame.
 */
@Mixin(MouseHandler.class)
public abstract class LegacyMouseHelperMixin {
    @ModifyArgs(method = "turnPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void legacyconnector$suppressTurnWhenMouseHelperConsumed(Args args) {
        double[] own = org.kylebeep.legacyconnector.core.client.ReplacedInput.motion();
        if (own != null) {
            args.set(0, own[0]);
            args.set(1, own[1]);
            return;
        }
        if (legacyconnector.v1_7_10.net.minecraft.util.MouseHelper.mcc$isConsumed()) {
            args.set(0, 0.0D);
            args.set(1, 0.0D);
        }
    }
}

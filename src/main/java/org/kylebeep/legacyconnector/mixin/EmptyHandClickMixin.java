package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.kylebeep.legacyconnector.core.EmptyHandClicks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The end of a click on a block with an empty hand ({@link EmptyHandClicks}). */
@Mixin(MultiPlayerGameMode.class)
public abstract class EmptyHandClickMixin {
    @Inject(method = "useItemOn", at = @At("RETURN"), require = 0)
    private void legacyconnector$afterBlock(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> info) {
        EmptyHandClicks.afterBlock(player, hand, info.getReturnValue());
    }
}

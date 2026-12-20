package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook site (generic, {@code CoremodSites.Client.SNEAK_BODY_DROP}): 1.7.10 coremods hook how far RenderPlayer drew a sneaking body lower (0.125);
 * 1.21 draws a crouching player lower through {@code PlayerRenderer.getRenderOffset}. No-op without such hooks.
 */
@CoremodHook
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererSneakCoremodHookMixin {
    @Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"),
            cancellable = true, require = 0)
    private void legacyconnector$coremodSneakBodyDrop(AbstractClientPlayer player, float partialTicks, CallbackInfoReturnable<Vec3> cir) {
        if (CoremodSites.Client.SNEAK_BODY_DROP.listed()) cir.setReturnValue(CoremodSites.Client.sneakBodyOffset(player, cir.getReturnValue()));
    }
}

package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.platform.GlStateManager;
import org.kylebeep.legacyconnector.client.DepthBlits;
import org.lwjgl.opengl.GL30C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The game's depth copies once a legacy mod has given the main target a stencil ({@code MinecraftForgeClient.reserveStencilBit}): targets made before that ("Fabulous!"
 * graphics, modern mods) keep a depth of another format, and the driver refuses a blit between the two. See {@link DepthBlits#copiedForGame}.
 */
@Mixin(value = GlStateManager.class, remap = false)
public abstract class GlStateManagerDepthBlitMixin {
    @Inject(method = "_glBlitFrameBuffer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$otherDepthFormat(int sx0, int sy0, int sx1, int sy1, int dx0, int dy0, int dx1, int dy1, int mask, int filter, CallbackInfo ci) {
        int done = DepthBlits.copiedForGame(sx0, sy0, sx1, sy1, dx0, dy0, dx1, dy1, mask, filter);
        if (done == 0) return;
        int left = mask & ~done;
        if (left != 0) GL30C.glBlitFramebuffer(sx0, sy0, sx1, sy1, dx0, dy0, dx1, dy1, left, filter);
        ci.cancel();
    }
}

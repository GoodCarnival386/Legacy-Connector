package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.IrisState;
import org.kylebeep.legacyconnector.mixinplugin.OnlyWithMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MOD COMPAT (The Betweenlands 1.12.2 with an Iris shader pack): the renderers of the Sludge Menace and of the Decay Pit's target draw an entity once
 * per frame, by a number that goes up when the world has been drawn. Iris draws the entities for its shadow map first, in the same frame: that
 * used the number up, and the mob itself was missing. While the shadow map is drawn the number is another one (its complement), so both draws
 * happen, each once. There is no hook of the game this could be done with: the world-last event, posted for the shadow map too, would draw
 * every mod's overlays into it.
 */
@OnlyWithMod("thebetweenlands")
@Pseudo
@Mixin(targets = "thebetweenlands.util.RenderUtils", remap = false)
public abstract class BetweenlandsShadowFrameMixin {
    @Inject(method = "getFrameCounter()I", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void legacyconnector$ownFrameForTheShadowMap(CallbackInfoReturnable<Integer> cir) {
        if (IrisState.shadowPass()) cir.setReturnValue(~cir.getReturnValueI());
    }
}

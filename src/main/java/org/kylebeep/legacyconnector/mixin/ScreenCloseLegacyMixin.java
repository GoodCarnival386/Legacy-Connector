package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mods of 1.18.2 and older hear of a closing screen and may keep it (ScreenCloses1201). */
@Mixin(Minecraft.class)
public abstract class ScreenCloseLegacyMixin {
    @Shadow
    public Screen screen;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$closing(Screen next, CallbackInfo ci) {
        if (next == null && screen != null && org.kylebeep.legacyconnector.v1_20_1.client.ScreenCloses1201.closing((Minecraft) (Object) this, screen)) ci.cancel();
    }
}

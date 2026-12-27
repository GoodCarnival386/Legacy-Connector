package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.audio.Library;
import org.kylebeep.legacyconnector.compat.jdk.OpenAlCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The OpenAL context a legacy mod used while mods loaded ({@link OpenAlCompat}) ends before the game opens its own. */
@Mixin(Library.class)
public abstract class SoundLibraryStartMixin {
    @Inject(method = "init", at = @At("HEAD"), require = 0)
    private void legacyconnector$engineStarts(CallbackInfo ci) {
        OpenAlCompat.engineStarts();
    }
}

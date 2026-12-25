package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.kylebeep.legacyconnector.v1_7_10.client.LegacyAttenuation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A legacy-namespace sound is played as its {@link LegacyAttenuation} wrapper, but the code that played it stops and checks it by the
 * original instance (the level renderer stops a jukebox's song so when the disc is ejected). The engine keys its channels by instance,
 * so stop and isActive are pointed at the wrapper that actually plays. A stopped play is also no longer one that a repeat in the same tick
 * is merged into.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineWrappedSoundMixin {
    @ModifyVariable(method = "stop(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"), argsOnly = true)
    private SoundInstance legacyconnector$stopWrapped(SoundInstance sound) {
        return LegacyAttenuation.stopping(sound);
    }

    @Inject(method = "stopAll", at = @At("HEAD"), require = 0)
    private void legacyconnector$stopAll(CallbackInfo ci) {
        LegacyAttenuation.stoppingAll();
    }

    @ModifyVariable(method = "isActive(Lnet/minecraft/client/resources/sounds/SoundInstance;)Z", at = @At("HEAD"), argsOnly = true)
    private SoundInstance legacyconnector$isActiveWrapped(SoundInstance sound) {
        return LegacyAttenuation.playing(sound);
    }
}

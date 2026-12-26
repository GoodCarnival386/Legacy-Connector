package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opening a world waits, without drawing or looking anywhere else, for the server thread to begin its levels. A server that dies before that (an event
 * handler of the server's start throws, as NeoForge's {@code ServerAboutToStartEvent} ones run before any level) never ends the wait: the crash report is
 * written, and the window hangs until the player kills it (#768). The wait now looks for the server's crash as vanilla's second wait, right after it,
 * does, so the game closes with that report.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftServerStartCrashMixin {
    @Shadow
    private void handleDelayedCrash() {}

    @Inject(method = "doWorldLoad", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;yield()V", remap = false), require = 0)
    private void legacyconnector$serverDiedEarly(CallbackInfo ci) {
        handleDelayedCrash();
    }
}

package org.kylebeep.legacyconnector.mixin;

import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook sites (generic, {@code CoremodSitesServer.SERVER_RUN}, {@code SERVER_RUN_END} and {@code SERVER_LEVELS}): the first and last thing 1.7.10's
 * {@code MinecraftServer.run} did on the server thread, and the first thing of its {@code updateTimeLightAndEntities}. No-ops without such a hook.
 */
@CoremodHook
@Mixin(MinecraftServer.class)
public abstract class ServerRunHookMixin {
    @Inject(method = "runServer", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodRunStarts(CallbackInfo ci) {
        if (CoremodSitesServer.runStarts((MinecraftServer) (Object) this)) ci.cancel();
    }

    @Inject(method = "runServer", at = @At("RETURN"), require = 0)
    private void legacyconnector$coremodRunEnds(CallbackInfo ci) {
        CoremodSitesServer.runEnds();
    }

    @Inject(method = "tickChildren", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodLevelsTick(BooleanSupplier hasTime, CallbackInfo ci) {
        if (CoremodSitesServer.levelsTick((MinecraftServer) (Object) this)) ci.cancel();
    }
}

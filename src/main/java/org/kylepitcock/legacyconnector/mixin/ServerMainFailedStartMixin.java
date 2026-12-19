package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.Main;
import org.kylepitcock.legacyconnector.core.ServerStartGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dedicated server's {@code main} that returns without having started a server ends the process ({@link ServerStartGuard}). */
@Mixin(Main.class)
public abstract class ServerMainFailedStartMixin {
    @Inject(method = "main", at = @At("RETURN"))
    private static void legacyconnector$exitOnFailedStart(String[] args, CallbackInfo ci) {
        ServerStartGuard.mainReturned();
    }
}

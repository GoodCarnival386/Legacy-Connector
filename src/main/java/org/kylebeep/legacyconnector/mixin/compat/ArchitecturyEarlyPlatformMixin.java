package org.kylebeep.legacyconnector.mixin.compat;

import java.util.Collection;
import org.kylebeep.legacyconnector.compat.architectury.EarlyArchitectury;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PACK COMPAT (Architectury): {@code Platform.isModLoaded} and {@code getModIds} from a hosted Fabric mod's entrypoint, before there is a mod list. */
@Pseudo
@Mixin(targets = "dev.architectury.platform.forge.PlatformImpl", remap = false)
public abstract class ArchitecturyEarlyPlatformMixin {
    @Inject(method = "isModLoaded", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$earlyIsLoaded(String id, CallbackInfoReturnable<Boolean> info) {
        if (EarlyArchitectury.tooEarly()) info.setReturnValue(EarlyArchitectury.isLoaded(id));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "getModIds", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$earlyModIds(CallbackInfoReturnable<Collection> info) {
        if (EarlyArchitectury.tooEarly()) info.setReturnValue(EarlyArchitectury.modIds());
    }
}

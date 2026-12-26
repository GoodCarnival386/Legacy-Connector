package org.kylebeep.legacyconnector.mixin.compat;

import java.util.Optional;
import org.kylebeep.legacyconnector.compat.architectury.EarlyArchitectury;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PACK COMPAT (Architectury): a hosted Fabric mod's entrypoint asks for its event bus before there is a mod list ({@link EarlyArchitectury}). */
@Pseudo
@Mixin(targets = "dev.architectury.platform.hooks.EventBusesHooks", remap = false)
public abstract class ArchitecturyEarlyBusMixin {
    @SuppressWarnings({"rawtypes", "unchecked"})
    @Inject(method = "getModEventBus", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$keptBus(String modId, CallbackInfoReturnable<Optional> info) {
        if (EarlyArchitectury.tooEarly()) info.setReturnValue(Optional.of(EarlyArchitectury.bus(modId)));
    }
}

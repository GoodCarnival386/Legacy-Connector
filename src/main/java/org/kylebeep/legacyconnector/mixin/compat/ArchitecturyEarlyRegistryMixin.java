package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.architectury.EarlyArchitectury;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PACK COMPAT (Architectury): what a hosted Fabric mod registers from its entrypoint goes into the registry at once, as Architectury does on Fabric, so that
 * its {@code RegistrySupplier.get()} answers right after ({@code RenderTypeRegistry.register(type, MyBlocks.X.get())}). The registries are open then:
 * Sinytra Connector runs the entrypoints so that {@code Registry.register} works. Architectury has this path already, for what comes after the registry event.
 */
@Pseudo
@Mixin(targets = "dev.architectury.registry.registries.forge.RegistrarManagerImpl$Data", remap = false)
public abstract class ArchitecturyEarlyRegistryMixin {
    @Shadow(remap = false)
    private boolean registered;

    @Inject(method = "register", at = @At("HEAD"), require = 0)
    private void legacyconnector$atOnce(CallbackInfo info) {
        if (EarlyArchitectury.tooEarly()) registered = true;
    }

    @Inject(method = "register", at = @At("TAIL"), require = 0)
    private void legacyconnector$untilTheEvent(CallbackInfo info) {
        if (EarlyArchitectury.tooEarly()) registered = false;
    }
}

package org.kylebeep.legacyconnector.mixin;

import net.neoforged.neoforge.registries.RegistryManager;
import org.kylebeep.legacyconnector.v1_20_1.migrate.IdMappings1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game went back to its own numeric ids: Forge posted its id mapping event then, NeoForge posts nothing ({@link IdMappings1201}). */
@Mixin(value = RegistryManager.class, remap = false)
public abstract class RegistryManagerRevert1201Mixin {
    @Inject(method = "revertToFrozen", at = @At("TAIL"))
    private static void legacyconnector$idsReverted(CallbackInfo ci) {
        IdMappings1201.onReverted();
    }
}

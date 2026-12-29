package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.RegistryManager;
import net.neoforged.neoforge.registries.RegistrySnapshot;
import org.kylebeep.legacyconnector.core.LateRegistryIds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A client that leaves a world keeps the ids of entries registered late ({@link LateRegistryIds}). */
@Mixin(value = RegistryManager.class, remap = false)
public abstract class RegistryManagerLateIdsMixin {
    @Shadow private static Map<ResourceLocation, RegistrySnapshot> frozenSnapshot;

    @Inject(method = "revertToFrozen", at = @At("HEAD"), require = 0)
    private static void legacyconnector$lateIds(CallbackInfo ci) {
        if (frozenSnapshot == null) return;
        frozenSnapshot.forEach((name, snapshot) -> {
            Registry<?> registry = BuiltInRegistries.REGISTRY.get(name);
            if (registry != null) LateRegistryIds.complete(((RegistrySnapshotIdsAccessor) snapshot).legacyconnector$ids(), registry);
        });
    }
}

package org.kylepitcock.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla's freeze fails with "Some intrusive holders were not registered: [Reference{null=[unregistered]}]", naming neither the registry nor the object.
 * A block, item or entity type a mod built and never registered (a 1.20.1 mod's static field outside its deferred register, an entry of a skipped
 * register) is named here first, with its class, so the report says which mod it is. Objects of a side-by-side library copy's relocated classes are
 * dropped (see the inject), and so are those of a hosted mod whose loading failed and was contained (its register handler stopped before it registered
 * what it had built; the mod is quarantined), and so are those of jars written for 1.16 or 1.17: those versions had no intrusive holders, so a mod could
 * build blocks it never registered (ones its config turned off); everything else keeps vanilla's failure.
 */
@Mixin(MappedRegistry.class)
public abstract class MappedRegistryUnregisteredReportMixin {
    @Shadow private Map<Object, Holder.Reference<Object>> unregisteredIntrusiveHolders;
    @Shadow @Final private ResourceKey<?> key;

    @Inject(method = "freeze", at = @At("HEAD"), require = 0)
    private void legacyconnector$nameUnregistered(CallbackInfoReturnable<?> ci) {
        Map<Object, Holder.Reference<Object>> pending = unregisteredIntrusiveHolders;
        if (pending == null || pending.isEmpty()) return;
        // objects a side-by-side library copy built for its own registration path, left out because the native build owns those ids: no one can reach them
        // through the registry, so they are dropped instead of failing the freeze
        java.util.List<String> dropped = new java.util.ArrayList<>();
        pending.keySet().removeIf(value -> {
            if (value != null && preHolderVersion(value)) {
                if (dropped.size() < 20) dropped.add(value.getClass().getName() + " (" + org.kylepitcock.legacyconnector.util.LegacyCallers.builtBy(value) + " mod)");
                return true;
            }
            if (value != null && org.kylepitcock.legacyconnector.v1_20_1.LoadGuard1201.ofFailedMod(value.getClass())) {
                if (dropped.size() < 20) dropped.add(value.getClass().getName() + " (of a mod whose loading failed)");
                return true;
            }
            if (value == null || !value.getClass().getName().startsWith("legacyconnector_relocated.")) return false;
            if (dropped.size() < 20) dropped.add(value.getClass().getName());
            return true;
        });
        if (!dropped.isEmpty())
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/SideBySide").warn("Registry {}: {} object(s) a side-by-side library copy, a failed mod or a 1.16/1.17 mod built and never registered are dropped: {}",
                    key.location(), dropped.size(), dropped);
        // objects a failed supplier was building when a plain stand-in took its id (ForgeApi1201.standIn): the failure is already reported
        int orphans = pending.size();
        // and objects of mods that failed and were contained: their later registration never ran
        java.util.Set<String> failedMods = org.kylepitcock.legacyconnector.v1_20_1.LoadGuard1201.failed().keySet();
        pending.keySet().removeIf(v -> org.kylepitcock.legacyconnector.v1_20_1.StandInOrphans1201.orphan(v)
                || org.kylepitcock.legacyconnector.v1_20_1.StandInOrphans1201.ofFailedMod(v, failedMods));
        orphans -= pending.size();
        if (orphans > 0)
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/Registry").warn(
                    "Registry {}: {} object(s) of entries replaced by a stand-in or of mods that failed to load are dropped", key.location(), orphans);
        if (pending.isEmpty()) return;
        java.util.List<String> names = new java.util.ArrayList<>();
        for (Object value : pending.keySet()) {
            if (names.size() >= 20) break;
            names.add(value == null ? "null" : value.getClass().getName() + " (" + value + ", built by "
                    + org.kylepitcock.legacyconnector.v1_20_1.StandInOrphans1201.describe(value) + ")");
        }
        org.slf4j.LoggerFactory.getLogger("LegacyConnector/Registry").error("Registry {} freezes with {} object(s) built and never registered: {}", key.location(), pending.size(), names);
    }

    private static boolean preHolderVersion(Object value) {
        String v = org.kylepitcock.legacyconnector.util.LegacyCallers.builtBy(value);
        return v.startsWith("1.16") || v.startsWith("1.17");
    }
}

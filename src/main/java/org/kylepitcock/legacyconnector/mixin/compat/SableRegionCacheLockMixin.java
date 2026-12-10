package org.kylepitcock.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/**
 * MOD-SPECIFIC (pack fix, Sable with fuck-sable): fuck-sable saves Sable's sub-levels on its own thread and locks the region cache
 * (synchronized on the map) only around its get/put/remove-last calls. Sable's {@code pruneCache} and {@code flush} walk that same
 * linked map on the server thread, pruneCache removing entries, without the lock: during a save both ran at once, the map's links broke
 * and pruneCache looped forever (the game hung on exit, the server stuck in SubLevelStorage.pruneCache). Both now hold the map's lock,
 * the one fuck-sable uses; without fuck-sable nothing else takes it and this costs nothing.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.storage.serialization.SubLevelStorage", remap = false)
public abstract class SableRegionCacheLockMixin {
    @Shadow(remap = false)
    @Final
    private Long2ObjectLinkedOpenHashMap<?> regionCache;

    @WrapMethod(method = {"pruneCache()V", "flush()V"}, require = 0)
    private void legacyconnector$lockRegionCache(Operation<Void> original) {
        Object lock = regionCache;
        if (lock == null) {
            original.call();
            return;
        }
        synchronized (lock) {
            original.call();
        }
    }
}

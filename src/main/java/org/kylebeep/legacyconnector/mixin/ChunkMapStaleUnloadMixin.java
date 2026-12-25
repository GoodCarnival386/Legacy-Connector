package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import org.kylebeep.legacyconnector.core.LevelUnloads;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Closing a world, {@code /save-all flush} and unloading a dimension ({@code LevelUnloads}) never wait for an unload order that has nothing left to do. A chunk that is wanted again before it was unloaded leaves
 * {@code pendingUnloads}, but its order stays in the queue and, while world generation holds the chunk, queues itself again each time it runs. Both
 * empty that queue without a time limit, so the task that would let go of the chunk never got its turn: "Saving world" stayed for good, the command never
 * came back.
 *
 * <p>No chunk stays unsaved for it (read in {@code ChunkMap}'s bytecode, held by {@code ChunkMapUnloadOrdersTest}): a holder leaves {@code updatingChunkMap} only
 * into {@code pendingUnloads} ({@code processUnloads}, which gives it an order in the same step), and leaves {@code pendingUnloads} only back into
 * {@code updatingChunkMap} or through the order that saves it. An order asks {@code pendingUnloads.remove(pos, holder)} before anything else, so one whose
 * holder is not there does nothing, whenever it runs, and one whose holder is there is never dropped here. Orders are only dropped in those three cases;
 * the queue of a running game stays as it is.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapStaleUnloadMixin {
    @Shadow
    @Final
    ServerLevel level;

    @Shadow
    @Final
    private Long2ObjectLinkedOpenHashMap<ChunkHolder> pendingUnloads;

    /** Whether the queue is being emptied for a flush, by the server thread. */
    @Unique
    private boolean legacyconnector$flushing;

    @WrapOperation(method = "saveAllChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;processUnloads(Ljava/util/function/BooleanSupplier;)V"))
    private void legacyconnector$flush(ChunkMap map, BooleanSupplier hasMoreTime, Operation<Void> original) {
        this.legacyconnector$flushing = true;
        try {
            original.call(map, hasMoreTime);
        } finally {
            this.legacyconnector$flushing = false;
        }
    }

    @Inject(method = "scheduleUnload", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$dropStaleOrder(long chunkPos, ChunkHolder holder, CallbackInfo ci) {
        if (this.pendingUnloads.get(chunkPos) != holder && (this.legacyconnector$flushing || this.level.getServer().isStopped()
                || LevelUnloads.settling(this.level))) ci.cancel();
    }
}

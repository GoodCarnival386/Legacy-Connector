package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ChunkResult;
import net.minecraft.server.level.GeneratingChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStep;
import org.kylebeep.legacyconnector.core.worldgen.GenerationStallLog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Counts the chunk steps that are started and ended, for {@link GenerationStallLog}, and lets none vanish: the game ends with a crash report when a step throws
 * an exception, but an error (a missing class, memory run out) leaves no trace and the server waits for the chunk for ever.
 */
@Mixin(GenerationChunkHolder.class)
public abstract class GenerationChunkHolderStallMixin {
    @Inject(method = "applyStep", at = @At("RETURN"), require = 0)
    private void legacyconnector$countStep(ChunkStep step, GeneratingChunkMap chunkMap, StaticCache2D<GenerationChunkHolder> cache,
            CallbackInfoReturnable<CompletableFuture<ChunkResult<ChunkAccess>>> cir) {
        GenerationStallLog.step(cir.getReturnValue());
    }

    @WrapOperation(method = "applyStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/GeneratingChunkMap;applyStep(Lnet/minecraft/server/level/GenerationChunkHolder;Lnet/minecraft/world/level/chunk/status/ChunkStep;Lnet/minecraft/util/StaticCache2D;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<ChunkAccess> legacyconnector$errorEndsStep(GeneratingChunkMap chunkMap, GenerationChunkHolder holder, ChunkStep step,
            StaticCache2D<GenerationChunkHolder> cache, Operation<CompletableFuture<ChunkAccess>> original) {
        return GenerationStallLog.errorAsResult(() -> original.call(chunkMap, holder, step, cache));
    }
}

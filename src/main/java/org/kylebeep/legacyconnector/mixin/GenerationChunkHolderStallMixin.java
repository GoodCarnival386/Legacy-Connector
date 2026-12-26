package org.kylebeep.legacyconnector.mixin;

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

/** Counts the chunk steps that are started and ended, for {@link GenerationStallLog}. */
@Mixin(GenerationChunkHolder.class)
public abstract class GenerationChunkHolderStallMixin {
    @Inject(method = "applyStep", at = @At("RETURN"), require = 0)
    private void legacyconnector$countStep(ChunkStep step, GeneratingChunkMap chunkMap, StaticCache2D<GenerationChunkHolder> cache,
            CallbackInfoReturnable<CompletableFuture<ChunkResult<ChunkAccess>>> cir) {
        GenerationStallLog.step(cir.getReturnValue());
    }
}

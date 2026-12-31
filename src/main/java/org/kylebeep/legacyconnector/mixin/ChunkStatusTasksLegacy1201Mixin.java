package org.kylebeep.legacyconnector.mixin;

import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatusTasks;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyChunkStatus1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Each generation stage asks its status's put-back {@code generate(...)} first, where 1.20.1's {@code ChunkStatus.generate} ran, and runs through the
 * put-back of its old lambda when a mod hooks that ({@link LegacyChunkStatus1201}). Injected at the head and not wrapped around the methods: a mod that
 * hands the stage to another thread answers at the head too and calls the method again there, and a wrapper would run the old hooks both times.
 * Surface and carvers run their lambda around the generator's call ({@code ChunkStatusTasksLegacyGuardMixin}), which is all of them that moves to
 * another thread.
 */
@Mixin(ChunkStatusTasks.class)
public abstract class ChunkStatusTasksLegacy1201Mixin {
    @Inject(method = {"generateStructureStarts", "generateStructureReferences", "generateBiomes", "generateNoise", "generateFeatures", "initializeLight",
            "light", "generateSpawn"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$stage(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk,
                                              CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        CompletableFuture<ChunkAccess> done = LegacyChunkStatus1201.begin(step, context, cache, chunk);
        if (done != null) cir.setReturnValue(done);
    }

    @Inject(method = {"generateSurface", "generateCarvers"}, at = @At("HEAD"), require = 0)
    private static void legacyconnector$enterStage(WorldGenContext context, ChunkStep step, StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk,
                                                   CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
        LegacyChunkStatus1201.enter(step, context, cache, chunk);
    }
}

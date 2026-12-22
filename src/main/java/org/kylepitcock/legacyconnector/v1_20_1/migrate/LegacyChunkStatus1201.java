package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.util.StaticCache2D;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import net.minecraft.world.level.chunk.status.WorldGenContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * 1.20.1's {@code ChunkStatus.generate(Executor, ServerLevel, ChunkGenerator, StructureTemplateManager, ThreadedLevelLightEngine, Function, List)}: the entry
 * every generation stage went through, which mods hooked at its head (libraries handing the seed and dimension to a biome source before it is sampled).
 * 1.21.1 has no such method; each stage is a static task of {@code ChunkStatusTasks} that gets a {@code WorldGenContext}. The layer puts the method back on
 * {@code ChunkStatus} ({@code ChunkStatusGenerateLegacy1201Mixin}, an {@code E} row, applied before the mods' mixins) and the tasks ask it first
 * ({@code ChunkStatusTasksLegacy1201Mixin}). The put-back does nothing of its own: the stage then runs as 1.21.1 runs it.
 */
public final class LegacyChunkStatus1201 {
    private LegacyChunkStatus1201() {
    }

    /** The put-back method, implemented on {@code ChunkStatus} by the layer's mixin. */
    public interface Generates {
        CompletableFuture<?> generate(Executor executor, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                                      ThreadedLevelLightEngine light, Function<?, ?> function, List<?> chunks);
    }

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/ChunkStatus1201");
    /** The one completed future the put-back answers with (no allocation per call). */
    public static final CompletableFuture<Object> DONE = CompletableFuture.completedFuture(null);

    /**
     * What a generation task asks first: the put-back of its stage, with the context's level, generator, templates and light engine and the chunks around. Does nothing (one
     * volatile read) unless a legacy 1.20.1 mod is loaded, and never throws into chunk generation (each failing hook is logged once with its mod, then counted).
     */
    public static void enter(ChunkStep step, WorldGenContext context, StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk) {
        if (!org.kylepitcock.legacyconnector.v1_20_1.Forge1201Runtime.active()) return;
        ChunkStatus status = step.targetStatus();
        try {
            if (status instanceof Generates g && context != null) {
                g.generate(Runnable::run, context.level(), context.generator(), context.structureManager(), context.lightEngine(), null, chunks(step, cache, chunk, chunk.getPos()));
            }
        } catch (Throwable t) {
            org.kylepitcock.legacyconnector.core.worldgen.GenerationFailures.report(LOG, "ChunkStatus.generate hook", null, String.valueOf(status), t);
        }
    }

    /**
     * The list {@code generate} got: the square of chunks the stage may read, row by row (z, then x), the chunk itself in the middle, where mods take it from
     * ({@code chunks.get(chunks.size() / 2)}). Looked up when asked.
     */
    static List<ChunkAccess> chunks(ChunkStep step, StaticCache2D<GenerationChunkHolder> cache, ChunkAccess chunk, ChunkPos pos) {
        int radius = step.directDependencies().getRadius(), width = 2 * radius + 1;
        return new java.util.AbstractList<>() {
            @Override
            public ChunkAccess get(int index) {
                java.util.Objects.checkIndex(index, size());
                int dx = index % width - radius, dz = index / width - radius;
                if (dx == 0 && dz == 0) return chunk;
                return cache.get(pos.x + dx, pos.z + dz).getChunkIfPresentUnchecked(step.directDependencies().get(Math.max(Math.abs(dx), Math.abs(dz))));
            }

            @Override
            public int size() {
                return width * width;
            }
        };
    }
}

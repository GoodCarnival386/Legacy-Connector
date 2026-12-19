package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forward stage A1: chunk statuses 1.16 mods build themselves. 1.16 let a mod create a status ({@code new ChunkStatus(name, parent, range, heightmaps,
 * type, generationTask, loadingTask)}, {@code ChunkStatus.register}/{@code registerSimple}) and, with an access transformer, put it in a vanilla status
 * field (a replacement {@code FULL} with a loading task of its own). 1.21.1 has no extension point for either: the status list, the chunk levels and
 * both pyramids ({@code ChunkPyramid.GENERATION_PYRAMID}/{@code LOADING_PYRAMID}, each status's step and task) are fixed when the classes load, and
 * NeoForge adds no hook. Running a mod's tasks at a place in the pipeline would mean patching vanilla's pyramid, so a mod status is INERT here: an
 * object that keeps its name, parent, heightmaps and type (and the mod's tasks, never called) and takes no part in generation or loading; a write to a
 * vanilla status field keeps vanilla's status. Each status and each vanilla field is warned about once. {@code HEIGHTMAPS} and
 * {@code LIQUID_CARVERS} (statuses 1.18 removed) read as the status at their place in 1.21.1's list (rows in forward/1.16.5/mc-fields.tsv).
 */
public final class ChunkStatuses1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private ChunkStatuses1165() {
    }

    /** 1.16's {@code ChunkStatus.GenerationTask} (the mod's lambdas implement it; never called here). */
    @FunctionalInterface
    public interface GenerationTask {
        CompletableFuture<?> doWork(ChunkStatus status, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                ThreadedLevelLightEngine light, Function<ChunkAccess, CompletableFuture<?>> toFull, List<ChunkAccess> neighbours, ChunkAccess chunk);
    }

    /** 1.16's {@code ChunkStatus.SimpleGenerationTask}: a generation task without the futures. */
    @FunctionalInterface
    public interface SimpleGenerationTask extends GenerationTask {
        void doWork(ServerLevel level, ChunkGenerator generator, List<ChunkAccess> neighbours, ChunkAccess chunk);

        @Override
        default CompletableFuture<?> doWork(ChunkStatus status, ServerLevel level, ChunkGenerator generator, StructureTemplateManager templates,
                ThreadedLevelLightEngine light, Function<ChunkAccess, CompletableFuture<?>> toFull, List<ChunkAccess> neighbours, ChunkAccess chunk) {
            doWork(level, generator, neighbours, chunk);
            return CompletableFuture.completedFuture(com.mojang.datafixers.util.Either.left(chunk));
        }
    }

    /** 1.16's {@code ChunkStatus.LoadingTask} (never called here). */
    @FunctionalInterface
    public interface LoadingTask {
        CompletableFuture<?> doWork(ChunkStatus status, ServerLevel level, StructureTemplateManager templates, ThreadedLevelLightEngine light,
                Function<ChunkAccess, CompletableFuture<?>> toFull, ChunkAccess chunk);
    }

    /** A 1.16 mod's chunk status: vanilla's status fields, list and pyramids never see it. */
    public static final class LegacyChunkStatus extends ChunkStatus {
        private final String name;
        private final int range;
        private final GenerationTask generationTask;
        private final LoadingTask loadingTask;

        LegacyChunkStatus(String name, ChunkStatus parent, int range, EnumSet<Heightmap.Types> heightmaps, ChunkType type, GenerationTask generation,
                LoadingTask loading) {
            super(parent, heightmaps == null ? EnumSet.noneOf(Heightmap.Types.class) : heightmaps, type == null ? ChunkType.PROTOCHUNK : type);
            this.name = name;
            this.range = range;
            this.generationTask = generation;
            this.loadingTask = loading;
        }

        @Override
        public String getName() {
            return name;
        }

        /** 1.16's {@code getRange()}: the neighbour radius the mod gave. */
        public int legacyRange() {
            return range;
        }

        public GenerationTask generationTask() {
            return generationTask;
        }

        public LoadingTask loadingTask() {
            return loadingTask;
        }
    }

    /** 1.16's {@code new ChunkStatus(name, parent, range, heightmaps, type, generationTask, loadingTask)}. */
    @SuppressWarnings("unchecked")
    public static ChunkStatus create(String name, ChunkStatus parent, int range, EnumSet<?> heightmaps, ChunkType type, GenerationTask generation,
            LoadingTask loading) {
        LegacyChunkStatus status = new LegacyChunkStatus(name, parent, range, (EnumSet<Heightmap.Types>) heightmaps, type, generation, loading);
        if (WARNED.add("status:" + name)) {
            LOG.warn("A 1.16 mod builds chunk status '{}' (after '{}'): 1.21.1 has no extension point for chunk statuses, so it is inert and its "
                    + "generation and loading tasks never run", name, parent == null ? "-" : parent.getName());
        }
        return status;
    }

    /** 1.16's private {@code ChunkStatus.register(name, parent, range, heightmaps, type, generationTask)} (reached through an access transformer). */
    public static ChunkStatus register(String name, ChunkStatus parent, int range, EnumSet<?> heightmaps, ChunkType type, GenerationTask generation) {
        return create(name, parent, range, heightmaps, type, generation, null);
    }

    /** 1.16's private {@code ChunkStatus.register(name, parent, range, heightmaps, type, generationTask, loadingTask)}. */
    public static ChunkStatus register(String name, ChunkStatus parent, int range, EnumSet<?> heightmaps, ChunkType type, GenerationTask generation,
            LoadingTask loading) {
        return create(name, parent, range, heightmaps, type, generation, loading);
    }

    /** 1.16's private {@code ChunkStatus.registerSimple(name, parent, range, heightmaps, type, simpleGenerationTask)}. */
    public static ChunkStatus registerSimple(String name, ChunkStatus parent, int range, EnumSet<?> heightmaps, ChunkType type,
            SimpleGenerationTask generation) {
        return create(name, parent, range, heightmaps, type, generation, null);
    }

    /** A write to a vanilla status field (1.21.1: final, read by the pipeline by identity): vanilla's status stays. */
    static void ignoreWrite(String field, ChunkStatus value) {
        if (WARNED.add("field:" + field)) {
            LOG.warn("A 1.16 mod replaces ChunkStatus.{} with {}: 1.21.1 has no extension point for chunk statuses, vanilla's status stays and the "
                    + "replacement's tasks never run", field, value == null ? "null" : "'" + value.getName() + "'");
        }
    }

    /** Whether a warning was logged for this key ({@code status:<name>} or {@code field:<FIELD>}); for tests. */
    static boolean warned(String key) {
        return WARNED.contains(key);
    }

    public static void putEmpty(ChunkStatus value) { ignoreWrite("EMPTY", value); }
    public static void putStructureStarts(ChunkStatus value) { ignoreWrite("STRUCTURE_STARTS", value); }
    public static void putStructureReferences(ChunkStatus value) { ignoreWrite("STRUCTURE_REFERENCES", value); }
    public static void putBiomes(ChunkStatus value) { ignoreWrite("BIOMES", value); }
    public static void putNoise(ChunkStatus value) { ignoreWrite("NOISE", value); }
    public static void putSurface(ChunkStatus value) { ignoreWrite("SURFACE", value); }
    public static void putCarvers(ChunkStatus value) { ignoreWrite("CARVERS", value); }
    public static void putLiquidCarvers(ChunkStatus value) { ignoreWrite("LIQUID_CARVERS", value); }
    public static void putFeatures(ChunkStatus value) { ignoreWrite("FEATURES", value); }
    public static void putLight(ChunkStatus value) { ignoreWrite("LIGHT", value); }
    public static void putSpawn(ChunkStatus value) { ignoreWrite("SPAWN", value); }
    public static void putHeightmaps(ChunkStatus value) { ignoreWrite("HEIGHTMAPS", value); }
    public static void putFull(ChunkStatus value) { ignoreWrite("FULL", value); }
}

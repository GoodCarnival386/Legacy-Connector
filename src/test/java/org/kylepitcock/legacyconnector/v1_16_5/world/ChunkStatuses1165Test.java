package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkType;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16 chunk statuses mods build are inert stand-ins; writes to vanilla status fields keep vanilla's statuses (ChunkStatuses1165). */
class ChunkStatuses1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aModStatusKeepsItsNameAndParentAndStaysOutOfThePipeline() {
        AtomicInteger ran = new AtomicInteger();
        int vanillaStatuses = ChunkStatus.getStatusList().size();
        // a replacement FULL as a 1.16 mod built it: parent HEIGHTMAPS (read as SPAWN), level chunk, its own generation and loading tasks
        ChunkStatus status = ChunkStatuses1165.create("full", ChunkStatus.SPAWN, 0,
                EnumSet.of(Heightmap.Types.OCEAN_FLOOR, Heightmap.Types.WORLD_SURFACE, Heightmap.Types.MOTION_BLOCKING, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES),
                ChunkType.LEVELCHUNK,
                (s, level, generator, templates, light, toFull, neighbours, chunk) -> { ran.incrementAndGet(); return null; },
                (s, level, templates, light, toFull, chunk) -> { ran.incrementAndGet(); return null; });
        assertInstanceOf(ChunkStatuses1165.LegacyChunkStatus.class, status);
        assertEquals("full", status.getName());
        assertEquals("full", status.toString());
        assertSame(ChunkStatus.SPAWN, status.getParent());
        assertEquals(ChunkStatus.SPAWN.getIndex() + 1, status.getIndex());
        assertEquals(ChunkType.LEVELCHUNK, status.getChunkType());
        assertTrue(status.heightmapsAfter().contains(Heightmap.Types.MOTION_BLOCKING));
        assertTrue(status.isOrAfter(ChunkStatus.FEATURES));

        // inert: vanilla's list, names and pyramids still have vanilla's FULL, and the mod's tasks are kept but never called
        assertEquals(vanillaStatuses, ChunkStatus.getStatusList().size());
        assertSame(ChunkStatus.FULL, ChunkStatus.byName("full"));
        assertSame(ChunkStatus.FULL, ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FULL).targetStatus());
        assertFalse(ChunkPyramid.GENERATION_PYRAMID.steps().stream().anyMatch(step -> step.targetStatus() == status));
        assertFalse(ChunkPyramid.LOADING_PYRAMID.steps().stream().anyMatch(step -> step.targetStatus() == status));
        assertEquals(0, ran.get());
        assertTrue(ChunkStatuses1165.warned("status:full"));
    }

    @Test
    void aWriteToAVanillaStatusFieldKeepsVanillasStatusAndWarnsOnce() {
        ChunkStatus vanillaFull = ChunkStatus.FULL;
        ChunkStatus replacement = ChunkStatuses1165.register("replacement_full", ChunkStatus.SPAWN, 0, EnumSet.noneOf(Heightmap.Types.class),
                ChunkType.LEVELCHUNK, (s, level, generator, templates, light, toFull, neighbours, chunk) -> null);
        ChunkStatuses1165.putFull(replacement);
        ChunkStatuses1165.putFull(replacement);
        assertSame(vanillaFull, ChunkStatus.FULL);
        assertTrue(ChunkStatuses1165.warned("field:FULL"));
        assertFalse(ChunkStatuses1165.warned("field:SPAWN"));
    }

    @Test
    void aSimpleGenerationTaskRunsItsWorkThroughTheFullSignature() {
        AtomicInteger ran = new AtomicInteger();
        ChunkStatuses1165.SimpleGenerationTask simple = (level, generator, neighbours, chunk) -> ran.incrementAndGet();
        ChunkStatus status = ChunkStatuses1165.registerSimple("mod_simple", ChunkStatus.EMPTY, 0, EnumSet.noneOf(Heightmap.Types.class),
                ChunkType.PROTOCHUNK, simple);
        assertEquals("mod_simple", status.getName());
        assertSame(simple, ((ChunkStatuses1165.LegacyChunkStatus) status).generationTask());
        assertTrue(simple.doWork(status, null, null, null, null, null, List.of(), null).isDone());
        assertEquals(1, ran.get());
    }
}

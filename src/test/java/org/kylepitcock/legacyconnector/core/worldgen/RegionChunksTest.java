package org.kylepitcock.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which generation statuses count as a loaded chunk for a legacy generator ({@link RegionChunks#hasTerrain}). */
class RegionChunksTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test void aChunkIsLoadedOnceItsTerrainStands() {
        for (ChunkStatus s : List.of(ChunkStatus.EMPTY, ChunkStatus.STRUCTURE_STARTS, ChunkStatus.STRUCTURE_REFERENCES, ChunkStatus.BIOMES, ChunkStatus.NOISE, ChunkStatus.SURFACE)) {
            assertFalse(RegionChunks.terrainDone(s), s.toString());
        }
        for (ChunkStatus s : List.of(ChunkStatus.CARVERS, ChunkStatus.FEATURES, ChunkStatus.SPAWN, ChunkStatus.FULL)) assertTrue(RegionChunks.terrainDone(s), s.toString());
        assertFalse(RegionChunks.terrainDone(null));
    }

    /** 1.12 guaranteed a populating generator the 2x2 chunks at and beside its own; the features step guarantees the 3x3 around it, nothing further. */
    @Test void theFeaturesStepGuaranteesOnlyTheDirectNeighbours() {
        var dependencies = ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES).directDependencies();
        assertTrue(RegionChunks.terrainDone(dependencies.get(1)));
        for (int distance = 2; distance < dependencies.size(); distance++) assertFalse(RegionChunks.terrainDone(dependencies.get(distance)), "distance " + distance);
    }

    @Test void noLevelHasNoTerrain() {
        assertFalse(RegionChunks.hasTerrain(null, 0, 0));
    }
}

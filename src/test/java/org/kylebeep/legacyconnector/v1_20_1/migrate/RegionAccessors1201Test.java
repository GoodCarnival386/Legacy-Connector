package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.common.collect.ImmutableList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.status.ChunkDependencies;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.status.ChunkStep;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GenRegionForTests;

/** What accessor mixins read from a generation region up to 1.20.1 (1.19.2: YUNG's Better Nether Fortresses keeps basalt out of its fortresses with them). */
class RegionAccessors1201Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theStructureManagerIsTheRegionsOwn() throws Exception {
        var region = GenRegionForTests.empty();
        Allocated.set(region.getLevel(), ServerLevel.class, "structureManager", new StructureManager(region.getLevel(), null, null));
        var level = StructureManager.class.getDeclaredField("level");
        level.setAccessible(true);
        assertSame(region, level.get(Round6Compat.worldGenRegionStructureManager(region)));
    }

    @Test
    void aChunkKeepsItsPlaceBesideOnesThatAreNotReady() throws Exception {
        var region = GenRegionForTests.empty();
        for (int dependencies = 2; dependencies > 0; dependencies--) { // all nine chunks can be read, then the middle one only
            var step = new ChunkDependencies(ImmutableList.copyOf(java.util.Collections.nCopies(dependencies, ChunkStatus.CARVERS)));
            Allocated.set(region, WorldGenRegion.class, "generatingStep", new ChunkStep(ChunkStatus.FEATURES, step, step, 1, (context, s, cache, chunk) -> null));
            var chunks = Round6Compat.worldGenRegionCache(region);
            var first = RemovedCalls1201.worldGenFirstPos(region);
            int size = RemovedCalls1201.worldGenSize(region);
            assertEquals(size * size, chunks.size());
            assertSame(region.getChunk(0, 0), chunks.get(-first.x + -first.z * size));
            if (dependencies == 2) assertSame(region.getChunk(1, 0), chunks.get(1 - first.x + -first.z * size));
        }
    }
}

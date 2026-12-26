package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenStructure;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.StructureStart;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyGeneration;
import testmod1710.Broken1710;

/**
 * A 1.7.10 structure generator is one call's at a time, and the chunk manager's monitor comes before it on every way there: terrain holds that monitor when
 * it reaches the generator, and laying a structure out asks for biomes under it.
 */
class StructureLockOrder1710Test {
    private final Broken1710.Yard yard = new Broken1710.Yard() {
        @Override
        public long getSeed() {
            return 42L;
        }
    };
    private WorldChunkManager manager;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void ownBiomes() {
        manager = new WorldChunkManager() {};
        var provider = World.mcc$get$provider(yard);
        assertNotNull(provider);
        provider.worldChunkMgr = manager;
    }

    /** Lays nothing out and notes which monitors its caller holds when it asks. */
    private class Watched extends MapGenStructure {
        final List<String> held = Collections.synchronizedList(new ArrayList<>());

        @Override
        public String getStructureName() {
            return "LockOrder";
        }

        @Override
        public boolean canSpawnStructureAtCoords(int x, int z) {
            held.add(Thread.holdsLock(LegacyGeneration.monitor(manager)) + " " + Thread.holdsLock(manager) + " " + Thread.holdsLock(this));
            return false;
        }

        @Override
        public StructureStart getStructureStart(int x, int z) {
            throw new AssertionError("nothing starts here");
        }
    }

    @Test
    void everyWayToALayoutHoldsTheManagerFirst() {
        var generator = new Watched();
        assertNull(generator.getNearestInstance(yard, 8, 64, 8));
        assertEquals(List.of("true true true"), generator.held);
        generator.held.clear();
        assertNull(generator.mcc$startAt(yard, 3, 4));
        assertEquals(List.of("true true true"), generator.held);
        generator.held.clear();
        generator.generate(null, yard, 0, 0, (legacyconnector.v1_7_10.net.minecraft.block.Block[]) null);
        assertEquals(17 * 17, generator.held.size());
        assertEquals(List.of("true true true"), generator.held.stream().distinct().toList());
    }

    @Test
    void aSearchBesideTerrainEnds() throws InterruptedException {
        var inTerrain = new CountDownLatch(1);
        var searching = new CountDownLatch(1);
        var generator = new Watched() {
            @Override
            public boolean canSpawnStructureAtCoords(int x, int z) {
                synchronized (LegacyGeneration.monitor(manager)) { // World.getBiomeGenForCoords
                    return false;
                }
            }
        };
        var terrain = new Thread(() -> {
            synchronized (LegacyGeneration.monitor(manager)) {
                synchronized (manager) {
                    inTerrain.countDown();
                    try {
                        searching.await(5, TimeUnit.SECONDS);
                        Thread.sleep(200); // the search is at its first monitor by now
                    } catch (InterruptedException e) {
                        return;
                    }
                    generator.generate(null, yard, 0, 0, (legacyconnector.v1_7_10.net.minecraft.block.Block[]) null);
                }
            }
        }, "terrain");
        var search = new Thread(() -> {
            try {
                inTerrain.await(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                return;
            }
            searching.countDown();
            generator.getNearestInstance(yard, 8, 64, 8);
        }, "search");
        for (var thread : List.of(terrain, search)) {
            thread.setDaemon(true); // a dead lock fails the test, not the run
            thread.start();
        }
        terrain.join(20_000);
        search.join(20_000);
        assertFalse(terrain.isAlive(), "terrain waits for the search");
        assertFalse(search.isAlive(), "the search waits for terrain");
    }
}

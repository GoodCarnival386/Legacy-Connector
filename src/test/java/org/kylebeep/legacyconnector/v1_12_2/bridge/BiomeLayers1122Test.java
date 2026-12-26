package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.GenLayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12.2's biome layers: the same map as before, whichever threads read it. */
class BiomeLayers1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static int read(GenLayer layer) {
        int hash = 0;
        for (int x = -16; x < 16; x++) {
            for (int z = -16; z < 16; z++) for (int id : Arrays.copyOf(layer.getInts(x * 1031, z * 1031, 4, 4), 16)) hash = hash * 31 + id;
        }
        return hash;
    }

    private static GenLayer layers() {
        return GenLayer.initializeAllBiomeGenerators(1, WorldType.DEFAULT, null)[0];
    }

    /**
     * The number held since the layers looked their random up in a thread local, but for one change: the hills and edge layers compare biomes by their
     * classes, which the game's own biomes have since then (before, all of them counted as one kind).
     */
    @Test
    void theMapIsTheOneOfBefore() {
        assertEquals(1398921047, read(layers()));
    }

    @Test
    void threadsThatShareLayersReadTheSameMap() throws Exception {
        GenLayer shared = layers();
        int alone = read(layers());
        try (var threads = Executors.newFixedThreadPool(4)) {
            List<Callable<Integer>> reads = new ArrayList<>();
            for (int i = 0; i < 8; i++) reads.add(() -> read(shared));
            for (var one : threads.invokeAll(reads)) assertEquals(alone, one.get());
        }
    }
}

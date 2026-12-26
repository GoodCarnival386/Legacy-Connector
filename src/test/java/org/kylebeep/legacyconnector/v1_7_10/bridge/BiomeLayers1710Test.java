package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.7.10's biome layers give the original's map. */
class BiomeLayers1710Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    /** The number is what the unchanged classes of 1.7.10 answer for the same seed and places. */
    @Test
    void theMapIsTheOriginals() {
        GenLayer layer = GenLayer.initializeAllBiomeGenerators(1, WorldType.DEFAULT)[0];
        int hash = 0;
        for (int x = -16; x < 16; x++) {
            for (int z = -16; z < 16; z++) for (int id : Arrays.copyOf(layer.getInts(x * 1031, z * 1031, 4, 4), 16)) hash = hash * 31 + id;
        }
        assertEquals(-2094995440, hash);
    }
}

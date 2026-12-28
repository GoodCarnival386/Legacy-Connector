package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The biomes of a search's area in one question to an old biome map. */
class BiomeSearchAreasTest {
    private static Integer biome(int x, int z) {
        return Integer.valueOf(Math.floorMod((x >> 3) * 31 + (z >> 3) * 17, 100)); // below 128: one instance per value
    }

    private static Integer[] area(int x, int z, int w, int h) {
        Integer[] out = new Integer[w * h];
        for (int i = 0; i < out.length; i++) out[i] = biome(x + i % w, z + i / w);
        return out;
    }

    @Test
    void theAreaIsTheMiddleOfEachQuart() {
        int side = 57;
        Integer[] expected = new Integer[side * side];
        for (int i = 0; i < expected.length; i++) expected[i] = biome((-300 + i % side) * 4 + 2, (75 + i / side) * 4 + 2);
        assertArrayEquals(expected, new BiomeSearchAreas().quarts(-300, 75, side, BiomeSearchAreasTest::area, BiomeSearchAreasTest::biome));
    }

    @Test
    void aMapWhoseAreasSaySomethingElseKeepsItsColumns() {
        var areas = new BiomeSearchAreas();
        assertTrue(areas.worth(28));
        assertNull(areas.<Integer>quarts(0, 0, 57, (x, z, w, h) -> area(x + 8, z, w, h), BiomeSearchAreasTest::biome));
        assertTrue(areas.differs());
        assertFalse(areas.worth(28));
        assertNull(new BiomeSearchAreas().<Integer>quarts(0, 0, 57, (x, z, w, h) -> null, BiomeSearchAreasTest::biome));
    }

    @Test
    void aMapThatWorksOutEachBlockKeepsItsColumns() {
        var areas = new BiomeSearchAreas();
        int asked = 0;
        while (areas.worth(28) && asked < 100) {
            asked++;
            areas.quarts(asked * 57, 0, 57, (x, z, w, h) -> {
                java.util.concurrent.locks.LockSupport.parkNanos(20_000_000L);
                return area(x, z, w, h);
            }, BiomeSearchAreasTest::biome);
        }
        assertEquals(4, asked);
        assertFalse(areas.differs());
        assertFalse(new BiomeSearchAreas().worth(4), "a small search");
    }
}

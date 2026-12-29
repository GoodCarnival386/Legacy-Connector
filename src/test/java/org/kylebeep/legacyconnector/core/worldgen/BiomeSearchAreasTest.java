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
        for (int way = 0; way < 2; way++) {
            assertTrue(areas.worth(28));
            assertNull(areas.<Integer>quarts(0, 0, 57, (x, z, w, h) -> area(x + 8, z, w, h), BiomeSearchAreasTest::biome));
        }
        assertFalse(areas.worth(28));
        assertNull(new BiomeSearchAreas().<Integer>quarts(0, 0, 57, (x, z, w, h) -> null, BiomeSearchAreasTest::biome));
        assertFalse(new BiomeSearchAreas().worth(4), "a small search");
    }

    /** ATG's biome layer writes into 32768 numbers, a stronghold's search is 225 x 225 blocks. */
    @Test
    void aMapThatCannotAnswerAnAreaIsAskedForItOnce() {
        var areas = new BiomeSearchAreas();
        int[] large = new int[1];
        BiomeSearchAreas.Map<Integer> map = (x, z, w, h) -> {
            if (w * h > 32768) {
                large[0]++;
                throw new ArrayIndexOutOfBoundsException(32768);
            }
            return area(x, z, w, h);
        };
        assertNull(areas.quarts(0, 0, 57, map, BiomeSearchAreasTest::biome));
        Integer[] got = areas.quarts(0, 0, 57, map, BiomeSearchAreasTest::biome);
        assertEquals(biome(30 * 4 + 2, 7 * 4 + 2), got[7 * 57 + 30]);
        assertEquals(1, large[0]);
    }

    /** Areas and points asked for in {@code searches} searches of a map that needs so long per question and per block; its cache asks for 256 blocks. */
    private static int[] asked(int searches, long perCall, long perBlock, long perColumn) {
        long[] now = new long[1];
        var areas = new BiomeSearchAreas(() -> now[0]);
        int[] asked = new int[3];
        for (int i = 1; i <= searches; i++) {
            int[] sizes = new int[1];
            if (!areas.worth(28)) {
                asked[2]++;
                continue;
            }
            Integer[] got = areas.quarts(i * 57, 0, 57, (x, z, w, h) -> {
                sizes[0] = w;
                now[0] += perCall + perBlock * w * h;
                return area(x, z, w, h);
            }, (x, z) -> {
                now[0] += perColumn;
                return biome(x, z);
            });
            assertEquals(biome((i * 57 + 30) * 4 + 2, 30), got[7 * 57 + 30]);
            asked[sizes[0] == 1 ? 1 : 0]++;
        }
        return asked;
    }

    @Test
    void eachMapIsAskedTheWayThatCostsItLeast() {
        assertArrayEquals(new int[] {12, 0, 0}, asked(12, 20_000, 20, 20_000), "layers: the area");
        assertArrayEquals(new int[] {4, 8, 0}, asked(12, 0, 1_000, 16_000), "noise: the single blocks");
        assertArrayEquals(new int[] {4, 4, 4}, asked(12, 20_000, 1_000, 1_000), "neither: the columns");
    }
}

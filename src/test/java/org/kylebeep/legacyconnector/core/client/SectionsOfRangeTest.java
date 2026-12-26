package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SectionsOfRangeTest {
    private static Set<String> sections(int x1, int y1, int z1, int x2, int y2, int z2) {
        Set<String> found = new HashSet<>();
        DirtySections.forEach(x1, y1, z1, x2, y2, z2, (x, y, z) -> assertTrue(found.add(x + " " + y + " " + z), "once each"));
        return found;
    }

    /** The sections of all blocks of the range, found block by block. */
    private static Set<String> blockByBlock(int x1, int y1, int z1, int x2, int y2, int z2) {
        Set<String> found = new HashSet<>();
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) found.add(Math.floorDiv(x, 16) + " " + Math.floorDiv(y, 16) + " " + Math.floorDiv(z, 16));
            }
        }
        return found;
    }

    @Test
    void theSectionsOfEveryBlockOfTheRange() {
        int[][] ranges = {{0, 0, 0, 0, 0, 0}, {15, 63, -17, 17, 65, -15}, {-1, -64, -1, 1, -62, 1}, {-33, 0, 14, 4, 40, 16}, {4, 0, 4, 6, 255, 6}};
        for (int[] r : ranges) {
            assertEquals(blockByBlock(r[0], r[1], r[2], r[3], r[4], r[5]), sections(r[0], r[1], r[2], r[3], r[4], r[5]));
        }
    }

    @Test
    void aColumnInsideAChunkIsOneStackOfSections() {
        assertEquals(16, sections(4, 0, 4, 6, 255, 6).size());
    }

    @Test
    void anEmptyRangeMarksNothing() {
        assertTrue(sections(20, 0, 0, 3, 5, 5).isEmpty());
    }
}

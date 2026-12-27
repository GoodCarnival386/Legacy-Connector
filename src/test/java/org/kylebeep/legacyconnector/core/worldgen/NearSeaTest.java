package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class NearSeaTest {
    @Test
    void theShoreIsSixteenBlocksWide() {
        var sea = new NearSea((x, z) -> x >= 100);
        assertTrue(sea.beside(99, 5));
        assertTrue(sea.beside(96, 5));
        assertFalse(sea.beside(95, 5));
    }

    @Test
    void everySideCountsAndCornersDoNot() {
        var sea = new NearSea((x, z) -> x == -7 && z == -9);
        for (int i = 1; i <= NearSea.WIDTH; i++) {
            assertTrue(sea.beside(-7 + i, -9));
            assertTrue(sea.beside(-7 - i, -9));
            assertTrue(sea.beside(-7, -9 + i));
            assertTrue(sea.beside(-7, -9 - i));
            assertFalse(sea.beside(-7 + i, -9 + i));
        }
    }

    /** Places that share a slot, the far lands of both signs among them, do not get each other's answer. */
    @Test
    void aKnownAnswerIsOnlyItsOwnPlaces() {
        AtomicInteger asked = new AtomicInteger();
        var sea = new NearSea((x, z) -> {
            asked.incrementAndGet();
            return x == 1280 && z == 0;
        });
        for (int turn = 0; turn < 2; turn++) {
            for (int far : new int[] {0, 1280 + 128, -7_500_000 + 32, 7_500_000}) assertFalse(sea.beside(far + 1, 0), far + "");
            assertTrue(sea.beside(1281, 0));
        }
        int before = asked.get();
        assertTrue(sea.beside(1281, 0));
        assertEquals(before, asked.get(), "asked once");
    }
}

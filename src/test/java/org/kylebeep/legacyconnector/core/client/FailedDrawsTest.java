package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FailedDrawsTest {
    private final List<Long> asked = new ArrayList<>();

    private void ticks(FailedDraws draws, int n) {
        for (int i = 0; i < n; i++) draws.tick();
    }

    @Test
    void aFailureThatPassesIsDrawnAgainOnce() {
        var draws = new FailedDraws(asked::add);
        assertFalse(draws.failed(7L), "a first failure may pass");
        assertTrue(draws.waiting(7L));
        ticks(draws, 5);
        assertEquals(List.of(7L), asked);
        draws.drawn(7L);
        assertFalse(draws.waiting(7L));
        ticks(draws, 1000);
        assertEquals(List.of(7L), asked, "a drawn place is left alone");
    }

    @Test
    void aRendererThatAlwaysThrowsIsNotCalledForEver() {
        var draws = new FailedDraws[1];
        draws[0] = new FailedDraws(place -> {
            asked.add(place);
            assertTrue(draws[0].failed(place), "the drawing asked for failed too");
        });
        draws[0].failed(7L);
        ticks(draws[0], 5000);
        assertEquals(4, asked.size());
        assertTrue(draws[0].failed(7L), "drawn again for another reason");
        ticks(draws[0], 5000);
        assertEquals(4, asked.size());
    }

    @Test
    void failuresWhileADrawingIsPlannedAreOne() {
        var draws = new FailedDraws(asked::add);
        for (int i = 0; i < 40; i++) assertFalse(draws.failed(7L));
        ticks(draws, 5);
        assertEquals(1, asked.size());
    }
}

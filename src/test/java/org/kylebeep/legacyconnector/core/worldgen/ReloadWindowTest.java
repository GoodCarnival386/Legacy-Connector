package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ReloadWindowTest {
    private static int open(ReloadWindow window, int from, int to) {
        int open = 0;
        for (int tick = from; tick <= to; tick++) if (window.open(tick)) open++;
        return open;
    }

    @Test
    void onlyTheStartAndTheTickAfterALoginRead() {
        ReloadWindow window = new ReloadWindow();
        assertEquals(20, open(window, 1, 100_000));
        window.mark(500);
        assertEquals(20 + 2, open(window, 1, 100_000));
        assertEquals(true, window.open(501));
        assertEquals(false, window.open(502));
        // a new server counts from 0 again
        assertEquals(false, window.open(30));
    }
}

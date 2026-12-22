package org.kylepitcock.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which cut out blocks are drawn in the mipped layer: those with a texel their own version discarded and the plain cutout layer now keeps. */
class FaintCutoutTest {
    @Test void whiteStainedGlassIsFaintAndClearGlassIsNot() {
        assertTrue(FaintCutout.faint(2, 2, (x, y) -> x == 1 ? 0x66FFFFFF : 0xA3FFFFFF), "the oven window of #705: alpha 102 and 163");
        assertFalse(FaintCutout.faint(2, 2, (x, y) -> x == 1 ? 0x00FFFFFF : 0xFFFFFFFF));
        assertFalse(FaintCutout.faint(1, 1, (x, y) -> 0x80FFFFFF), "half and more was drawn");
        assertFalse(FaintCutout.faint(1, 1, (x, y) -> 0x19FFFFFF), "discarded either way");
    }

    @Test void theVersionsThatDiscardedUpToHalf() {
        for (String v : new String[] {"1.7.2", "1.7.10", "1.8.9", "1.12.2", "1.13.2", "1.14.4", "1.15.2", "1.16.5"}) assertTrue(FaintCutout.halfAlpha(v), v);
        for (String v : new String[] {"", "1.2.5", "1.6.4", "1.17.1", "1.18.2", "1.20.1"}) assertFalse(FaintCutout.halfAlpha(v), v);
    }
}

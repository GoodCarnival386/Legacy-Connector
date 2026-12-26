package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A mob catches fire in a burning block at once, a player with a hit that lands, as it does not in its first second. */
class BurningBlocksTest {
    @Test
    void playersCatchFireLater() {
        assertTrue(BurningBlocks.ignites(false, false, 0));
        assertFalse(BurningBlocks.ignites(true, false, 100));
        assertFalse(BurningBlocks.ignites(true, true, 5));
        assertTrue(BurningBlocks.ignites(true, true, 100));
    }
}

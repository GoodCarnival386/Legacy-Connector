package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1710.GraphicsLeaves1710;

/**
 * Natura 1.5.2 passes the game's graphics flag to its leaves from a render tick handler. A block model baked before that keeps the solid icon,
 * so such leaves have to be asked for their icon when the chunk is drawn.
 */
class LeafGraphicsTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void leavesThatFollowTheGraphicsFlagAreDrawnPerPlace() {
        assertNotNull(VanillaBlockRenderers.forBlock(new GraphicsLeaves1710(true), 0));
    }

    @Test
    void leavesWithOneIconKeepTheirModel() {
        assertNull(VanillaBlockRenderers.forBlock(new GraphicsLeaves1710(false), 0));
    }
}

package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** Which light a 1.7.10 block renderer set stays on its faces (the stone rim of ChromatiCraft's geode ores was black). */
class IsbrhInsetLightTest {
    private static final int DAY = 15 << 20;
    private static final int TORCH = 14 << 4 | 3 << 20;

    @Test
    void aFaceInsideTheBlockKeepsTheWorldLightItsRendererSet() {
        assertEquals(DAY, IsbrhQuads.cornerLight(DAY, true, true));
        assertEquals(TORCH, IsbrhQuads.cornerLight(TORCH, true, true));
        assertEquals(5 << 4 | DAY, IsbrhQuads.cornerLight(5 << 4 | DAY, false, true), "a light the renderer worked out itself");
    }

    @Test
    void aFaceOnTheSideIsLitByTheGame() {
        assertEquals(0, IsbrhQuads.cornerLight(DAY, true, false));
        assertEquals(0, IsbrhQuads.cornerLight(TORCH, true, false));
        assertEquals(0, IsbrhQuads.cornerLight(5 << 4 | DAY, false, false));
    }

    @Test
    void aGlowStaysAGlow() {
        for (boolean inside : new boolean[] {false, true}) {
            assertEquals(240, IsbrhQuads.cornerLight(240, false, inside));
            assertEquals(160, IsbrhQuads.cornerLight(160 | DAY, false, inside), "its block light only");
        }
    }

    @Test
    void theSideOfTheBlock() {
        assertTrue(IsbrhQuads.onItsSide(new double[] {1, 1, 1, 1}, Direction.UP));
        assertTrue(IsbrhQuads.onItsSide(new double[] {0, 0, 0, 0}, Direction.WEST));
        assertTrue(IsbrhQuads.onItsSide(new double[] {1.002, 1.002, 1.002, 1.002}, Direction.SOUTH), "lifted over the side");
        assertFalse(IsbrhQuads.onItsSide(new double[] {1, 1, 0.8, 0.79}, Direction.UP), "a slope down from the edge");
        assertFalse(IsbrhQuads.onItsSide(new double[] {0.1, 0.1, 0.1, 0.1}, Direction.NORTH));
    }
}

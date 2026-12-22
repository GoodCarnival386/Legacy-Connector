package org.kylepitcock.legacyconnector.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The light weights of the upper half of a model two blocks tall. */
class FaceLightShapeTest {
    /** Bounds in the order down, up, north, south, west, east, then 1 - each. */
    private static float[] shape(float... bounds) {
        float[] s = new float[12];
        for (int i = 0; i < 6; i++) {
            s[i] = bounds[i];
            s[i + 6] = 1.0F - bounds[i];
        }
        return s;
    }

    /** The game's brightness of the vertex at the face's top: the upper corners' light by "up", the lower corners' by "1 - up". */
    private static float top(float[] s, float upper, float lower) {
        return upper * s[1] + lower * s[7];
    }

    @Test void theTopOfATallModelIsNoBrighterThanItsLight() {
        float[] s = shape(1, 2, 0, 0, 0, 1);
        assertEquals(1.4F, top(s, 1.0F, 0.6F), 1e-6F); // on the ground: this times 0.8 and 255 is over 255 and wrapped round to black
        assertTrue(FaceLightShape.leavesCell(s));
        FaceLightShape.clamp(s);
        assertEquals(1.0F, top(s, 1.0F, 0.6F), 1e-6F);
        assertArrayEquals(shape(1, 1, 0, 0, 0, 1), s);
    }

    @Test void aModelInsideItsCellIsLeftAlone() {
        assertFalse(FaceLightShape.leavesCell(shape(0.125F, 1, 0, 0, 0, 1)));
    }
}

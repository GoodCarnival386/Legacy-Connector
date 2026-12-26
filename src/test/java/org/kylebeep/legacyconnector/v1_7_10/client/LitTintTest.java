package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** RenderHelper's two lamps stand at (0.2, 1, -0.7) and (-0.2, 1, 0.7). */
class LitTintTest {
    private static final Vector3f[] LAMPS = {new Vector3f(0.2F, 1.0F, -0.7F).normalize(), new Vector3f(-0.2F, 1.0F, 0.7F).normalize()};

    @Test
    void aTintedFaceTurnedUpIsBrighterThanItsTint() {
        assertEquals(1.37F, LitTint.light(0, 1, 0, LAMPS), 0.005F);
        assertEquals(0xFF7F6E38, LitTint.apply(0xFF5D5029, 0, 1, 0, LAMPS), "each part times 1.37");
        assertEquals(0x80FFDB00, LitTint.apply(0x80FFA000, 0, 2, 0, LAMPS), "cut off at full, whatever the length of the normal; alpha stays");
    }

    @Test
    void whereTheLightsStayBelowFullTheColourIsLeftToThem() {
        assertEquals(0xFF5D5029, LitTint.apply(0xFF5D5029, 1, 0, 0, LAMPS));
        assertEquals(0xFF5D5029, LitTint.apply(0xFF5D5029, 0, -1, 0, LAMPS));
        assertEquals(0xFFFFFFFF, LitTint.apply(0xFFFFFFFF, 0, 1, 0, LAMPS));
    }
}

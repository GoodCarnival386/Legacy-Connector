package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

/** The V of 64x32 model boxes on the modern 64x64 skin (a mod's own hat part, #151). */
class ModernSkinUvTest {
    private static float[] pixel(float u, float v) {
        Vector4f uv = RenderContext.UPPER_HALF.transform(new Vector4f(u / 64F, v / 32F, 0F, 1F));
        return new float[] {uv.x * 64F, uv.y * 64F};
    }

    @Test
    void theHatKeepsItsPixels() {
        // the hat layer's front face: (40, 8) to (48, 16) on both layouts
        assertEquals(40F, pixel(40, 8)[0], 1e-4F);
        assertEquals(8F, pixel(40, 8)[1], 1e-4F);
        assertEquals(48F, pixel(48, 16)[0], 1e-4F);
        assertEquals(16F, pixel(48, 16)[1], 1e-4F);
    }
}

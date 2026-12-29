package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** The five factors 1.13's {@code ActiveRenderInfo.updateRenderInfo} worked out from a look: x, xz, z, yz, xy. */
class CameraFactors1132Test {
    @Test
    void fromALook() {
        assertArrayEquals(new float[] {1, 1, 0, 0, 0}, ClientGaps1132.factors(0, 0, false), 1.0E-3F);
        assertArrayEquals(new float[] {0, 0.866F, 1, -0.5F, 0}, ClientGaps1132.factors(90, 30, false), 1.0E-3F);
        assertArrayEquals(new float[] {1, 0.866F, 0, 0, 0.5F}, ClientGaps1132.factors(0, 30, false), 1.0E-3F);
    }

    @Test
    void seenFromTheFrontOnlyTheTurnFlips() {
        assertArrayEquals(new float[] {0, 0.866F, -1, -0.5F, 0}, ClientGaps1132.factors(90, 30, true), 1.0E-3F);
        assertArrayEquals(new float[] {-1, 0.866F, 0, 0, 0.5F}, ClientGaps1132.factors(0, 30, true), 1.0E-3F);
    }
}

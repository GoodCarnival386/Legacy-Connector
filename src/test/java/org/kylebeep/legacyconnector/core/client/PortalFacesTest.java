package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** The faces of a portal, each seen from outside the block, the upper one at the height the old renderer gave. */
class PortalFacesTest {
    @Test
    void everyFaceLooksOutwards() {
        for (Direction side : Direction.values()) {
            float[][] c = PortalFaces.corners(side, 0.75F);
            double[] a = new double[3], b = new double[3];
            for (int k = 0; k < 3; k++) {
                a[k] = c[1][k] - c[0][k];
                b[k] = c[2][k] - c[1][k];
            }
            assertEquals(side.getStepX(), Math.signum(a[1] * b[2] - a[2] * b[1]), 1e-9, side + " x");
            assertEquals(side.getStepY(), Math.signum(a[2] * b[0] - a[0] * b[2]), 1e-9, side + " y");
            assertEquals(side.getStepZ(), Math.signum(a[0] * b[1] - a[1] * b[0]), 1e-9, side + " z");
        }
        for (float[] corner : PortalFaces.corners(Direction.UP, 0.75F)) assertEquals(0.75F, corner[1]);
    }
}

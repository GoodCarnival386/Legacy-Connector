package org.kylebeep.legacyconnector.vb1_7_3.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import legacyconnector.vb1_7_3.net.minecraft.util.math.MathHelper;
import legacyconnector.vb1_7_3.net.minecraft.world.gen.carver.CaveCarver;
import org.junit.jupiter.api.Test;

/** Beta's caves lie where the original's arithmetic puts them. */
class CarverB173Test {
    private static final class Chamber extends CaveCarver {
        byte[] at(double y) {
            byte[] blocks = new byte[32768];
            Arrays.fill(blocks, (byte) 1);
            // one chamber: the first step moves it a block along x, to the middle of block 8, 8
            carveTunnels(0, 0, blocks, 7.5D, y, 8.5D, 3.0F, 0.0F, 0.0F, -1, 80, 0.5D);
            return blocks;
        }
    }

    /** The ellipsoid is 2.25 high around the centre and flat below; the original empties the block above each one it measures. */
    @Test
    void theBlockAboveEachMeasuredOneIsEmptied() {
        byte[] blocks = new Chamber().at(40.0D);
        int low = -1, high = -1;
        for (int y = 0; y < 128; y++) {
            if (blocks[(8 * 16 + 8) * 128 + y] != 0) continue;
            if (low < 0) low = y;
            high = y;
        }
        assertEquals(39, low);
        assertEquals(42, high);
    }

    @Test
    void theSineIsTheTables() {
        for (float v : new float[] {0.1F, 1.0F, 2.5F, -4.0F, 100.0F}) {
            assertEquals((float) Math.sin(((int) (v * 10430.378F) & 65535) * Math.PI * 2.0D / 65536.0D), MathHelper.sin(v));
            assertEquals((float) Math.sin(((int) (v * 10430.378F + 16384.0F) & 65535) * Math.PI * 2.0D / 65536.0D), MathHelper.cos(v));
        }
    }
}

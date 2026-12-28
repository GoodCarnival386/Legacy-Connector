package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.platform.NativeImage;
import org.junit.jupiter.api.Test;

/** The 64x64 vex of 1.12 from the 32x32 one of 1.21.1. */
class LegacyVexSheetTest {
    private static final int FACE = 0xFF0000FF, BACK = 0xFF00FF00, ROBE = 0xA0808080, ROOT = 0xFFFFFFFF, TIP = 0xFFFF0000;

    private static void fill(NativeImage image, int s, int x, int y, int w, int h, int color) {
        for (int j = y * s; j < (y + h) * s; j++) for (int i = x * s; i < (x + w) * s; i++) image.setPixelRGBA(i, j, color);
    }

    @Test
    void everyBoxTakesThePictureOfTheNewOne() {
        for (int s : new int[] {1, 2}) {
            try (NativeImage vex = new NativeImage(NativeImage.Format.RGBA, 32 * s, 32 * s, true)) {
                fill(vex, s, 5, 5, 5, 5, FACE);
                fill(vex, s, 15, 5, 5, 5, BACK);
                fill(vex, s, 0, 18, 10, 5, ROBE);
                fill(vex, s, 16, 22, 7, 5, TIP);
                fill(vex, s, 23, 22, 1, 5, ROOT);
                try (NativeImage old = LegacyEntityTextures.vexSheet(vex)) {
                    assertEquals(64 * s, old.getWidth());
                    assertEquals(FACE, old.getPixelRGBA(12 * s, 12 * s));
                    assertEquals(BACK, old.getPixelRGBA(28 * s, 12 * s));
                    assertEquals(ROBE, old.getPixelRGBA(38 * s, 8 * s), "front of the tail");
                    assertEquals(TIP, old.getPixelRGBA(s, 40 * s), "front of the wing");
                    assertEquals(ROOT, old.getPixelRGBA(21 * s - 1, 40 * s));
                    assertEquals(ROOT, old.getPixelRGBA(22 * s, 40 * s), "on its back the root is at the left");
                    assertEquals(TIP, old.getPixelRGBA(42 * s - 1, 40 * s));
                }
            }
        }
    }

    @Test
    void anOldSheetUnderTheGamesNameStays() {
        try (NativeImage old = new NativeImage(NativeImage.Format.RGBA, 64, 64, true)) {
            fill(old, 1, 1, 33, 20, 12, TIP);
            try (NativeImage same = LegacyEntityTextures.vexSheet(old)) {
                assertEquals(TIP, same.getPixelRGBA(5, 40));
                assertEquals(0, same.getPixelRGBA(38, 8));
            }
        }
    }
}

package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** A rock of a mod's own is painted over the old stone in another tint and keeps its look (HBM's gneiss); a copy of the old stone gets today's. */
class TintedRockTest {
    private static int[] rock(int red, int green, int blue) {
        int[] pixels = new int[256];
        for (int i = 0; i < pixels.length; i++) {
            int light = i % 4 * 6 - 9;
            pixels[i] = 0xFF000000 | red + light << 16 | green + light << 8 | blue + light;
            assertTrue(OreBackgrounds.isHost(pixels[i], OreBackgrounds.hostIndex("stone")), "still close enough to the old stone to be taken for it");
        }
        return pixels;
    }

    @Test
    void aBluishRockIsTheModsOwn() {
        assertFalse(OreBackgrounds.tinted(rock(125, 125, 125)));
        assertFalse(OreBackgrounds.tinted(rock(123, 125, 128)), "as far as a copy of the old stone goes");
        assertTrue(OreBackgrounds.tinted(rock(116, 125, 135)));
        assertTrue(OreBackgrounds.tinted(rock(134, 126, 117)), "to red as well");
    }

    @Test
    void theOreItselfDoesNotCount() {
        int[] pixels = rock(125, 125, 125);
        Arrays.fill(pixels, 0, 100, 0xFF2040F0);
        assertFalse(OreBackgrounds.tinted(pixels));
        Arrays.fill(pixels, 0xFF2040F0);
        assertFalse(OreBackgrounds.tinted(pixels), "no rock at all");
    }
}

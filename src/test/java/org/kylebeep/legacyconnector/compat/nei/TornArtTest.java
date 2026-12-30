package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.IntUnaryOperator;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Which recipe pages go over the edge of the window on purpose, and how far. */
class TornArtTest {
    private static final ResourceLocation ART = ResourceLocation.fromNamespaceAndPath("test", "page.png");

    /** A 256x256 sheet, solid from {@code from} to where {@code end} says for each row. */
    private static TornArt.Art art(int from, IntUnaryOperator end) {
        return new TornArt.Art() {
            @Override
            public int width() {
                return 256;
            }

            @Override
            public int height() {
                return 256;
            }

            @Override
            public boolean solid(int x, int y) {
                return x >= from && x < end.applyAsInt(y);
            }
        };
    }

    private static boolean torn(int x, int y, int u, int v, int w, int h, TornArt.Art art) {
        return TornArt.torn(List.of(new TornArt.Quad(ART, x, y, x + w, y + h, u / 256.0, v / 256.0, (u + w) / 256.0, (v + h) / 256.0)), t -> art);
    }

    /** Avaritia: drawn at (-9, -20), 256 by 208, its right edge different in every row. */
    @Test
    void splintersPastTheWindowAreMeant() {
        assertTrue(torn(-9, -20, 0, 0, 256, 208, art(0, y -> 225 + y * 7 % 29)));
    }

    /** ChromatiCraft's table is 214 wide with two cut corners, TerraFirmaCraft's anvil 208: panels, which need a window as wide. */
    @Test
    void aPanelIsNot() {
        assertFalse(torn(0, 0, 5, 3, 214, 154, art(5, y -> y < 8 ? 211 + y : 219)));
        assertFalse(torn(-21, 5, 0, 0, 208, 198, art(0, y -> 208)));
    }

    @Test
    void anUnevenEdgeInsideTheWindowSaysNothing() {
        assertFalse(torn(0, 0, 0, 0, 166, 120, art(0, y -> 140 + y * 7 % 26)));
        assertFalse(torn(0, 0, 0, 0, 200, 120, art(0, y -> 140 + y * 7 % 26))); // drawn wider, but nothing is there
    }

    @Test
    void aSmallPictureBesideTheWindowIsNoBackground() {
        assertFalse(torn(160, 10, 0, 0, 40, 40, art(0, y -> 20 + y * 7 % 20)));
    }

    @Test
    void whatGoesOverTheFrameIsCountedOnEachSide() {
        PageSpill spill = PageSpill.of(new int[][] {{-9, -20, 247, 188}, null}, 166, 163, PageFit.FULL);
        assertEquals(new PageSpill(9, 20, 81, 25), spill);
        assertEquals(PageSpill.NONE, PageSpill.of(new int[][] {{0, 0, 166, 100}, {-500, -500, 4000, 4000}}, 166, 163, PageFit.FULL));
        assertEquals(new PageSpill(5, 10, 41, 13), PageSpill.of(new int[][] {{-9, -20, 247, 188}}, 166, 163, new PageFit(0.5F, 0, 0)));
        Object recipe = new Object();
        assertNull(PageSpill.area(recipe, 100, 50, 166, 163));
        PageSpill.show(recipe, spill);
        assertArrayEquals(new int[] {91, 30, 256, 208}, PageSpill.area(recipe, 100, 50, 166, 163));
        PageSpill.show(recipe, PageSpill.NONE);
        assertNull(PageSpill.area(recipe, 100, 50, 166, 163));
    }
}

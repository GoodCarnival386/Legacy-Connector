package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A 3D preview an old page places on the screen itself stays on the page when the page is shown smaller. */
class PageWindowTest {
    @AfterEach
    void end() {
        PageWindow.end();
        assertFalse(PageWindow.active());
    }

    /** The page's top left is 300 pixels from the left and 900 from the bottom of a 1920x1080 window. */
    @Test
    void aBoxIsScaledAboutThePagesCorner() {
        PageWindow.begin(300, 900, 0.5, true);
        assertArrayEquals(new int[] {300, 700, 350, 200}, PageWindow.box(300, 500, 700, 400, 1920, 1080));
        assertArrayEquals(new int[] {400, 650, 50, 50}, PageWindow.box(500, 400, 100, 100, 1920, 1080));
    }

    @Test
    void theWholeWindowAndAFullPageStay() {
        PageWindow.begin(300, 900, 0.5, true);
        assertArrayEquals(new int[] {0, 0, 1920, 1080}, PageWindow.box(0, 0, 1920, 1080, 1920, 1080));
        PageWindow.end();
        assertArrayEquals(new int[] {300, 500, 700, 400}, PageWindow.box(300, 500, 700, 400, 1920, 1080));
    }
}

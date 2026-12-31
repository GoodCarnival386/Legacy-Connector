package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A page larger than its room is shown smaller, all of it, and the mouse is on what it points at. */
class PageFitTest {
    @Test
    void aPageThatFitsStaysAsItIs() {
        assertSame(PageFit.FULL, PageFit.in(166, 65, 200, 145));
        assertSame(PageFit.FULL, PageFit.in(166, 65, 0, 65));
        assertSame(PageFit.FULL, PageFit.in(166, 900, 0, 0)); // a viewer that does not say its room
        assertEquals(166, PageFit.FULL.size(166));
        assertEquals(-1, PageFit.FULL.x(-0.5));
    }

    /** Avaritia's table of 9 by 9 in EMI at 480 x 270. */
    @Test
    void aTallPageGoesIntoItsRoom() {
        PageFit fit = PageFit.in(256, 200, 0, 145);
        assertEquals(145, fit.size(200));
        assertEquals(186, fit.size(256));
        // the viewer then gives the page these sizes
        PageFit given = PageFit.in(256, 200, 186, 145);
        assertTrue(given.outX(256) <= 186.01F && given.outY(200) <= 145.01F);
        assertTrue(given.outX(0) >= 0);
    }

    @Test
    void theMouseIsOnWhatItPointsAt() {
        PageFit fit = PageFit.in(256, 200, 220, 145); // more room at the sides: the page is in the middle
        for (int place = 0; place < 200; place += 7) {
            assertEquals(place, fit.x(fit.outX(place) + 0.01F));
            assertEquals(place, fit.y(fit.outY(place) + 0.01F));
        }
    }

    /** By the recipe itself: two pages may be equal. A mod's own screen shows a recipe whole. */
    @Test
    void whatJeiShowsIsKeptByRecipe() {
        String one = new String("page"), other = new String("page");
        PageFit small = PageFit.in(100, 100, 0, 50);
        PageFit.show(one, small);
        assertSame(small, PageFit.shown(one));
        assertSame(PageFit.FULL, PageFit.shown(other));
        assertSame(PageFit.FULL, PageFit.whole(() -> PageFit.shown(one)));
        assertSame(small, PageFit.shown(one));
        PageFit.show(one, PageFit.FULL);
        assertSame(PageFit.FULL, PageFit.shown(one));
    }
}

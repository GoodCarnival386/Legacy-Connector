package legacyconnector.v1_7_10.codechicken.nei.scroll;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A recipe page's output list as GregTech builds it: two rows of 18 pixels show, six are there. */
class ScrollBarTest {
    private static final class Area extends ScrollContainer {
        Area(int rows) {
            x = 10;
            y = 20;
            w = 54;
            h = 36;
            actualHeight = rows * 18;
            setVerticalScroll(ScrollBar.defaultVerticalBar().setOverflowType(ScrollBar.OverflowType.AUTO));
        }
    }

    @Test
    void theBarIsThereOnlyWhenTheListIsLonger() {
        assertTrue(new Area(6).canScrollVertical());
        assertFalse(new Area(2).canScrollVertical());
    }

    @Test
    void aLongListWithoutABarStaysAtItsTop() {
        Area area = new Area(6);
        area.setVerticalScroll(null);
        assertFalse(area.setVerticalScrollOffset(30));
        assertEquals(0, area.getVerticalScrollOffset());
    }

    @Test
    void theThumbShowsHowMuchIsVisibleAndWhere() {
        Area area = new Area(6);
        ScrollBar bar = area.getVerticalScroll();
        var track = bar.trackBounds(area);
        assertArrayEquals(new int[] {64, 20, 8, 36}, new int[] {track.x, track.y, track.w, track.h});
        assertEquals(11, bar.thumbBounds(area).h); // 34 / 108 * 36
        assertEquals(21, bar.thumbBounds(area).y);
        assertTrue(area.setVerticalScrollOffset(500));
        assertEquals(72, area.getVerticalScrollOffset());
        assertEquals(44, bar.thumbBounds(area).y);
        assertFalse(area.setVerticalScrollOffset(72));
    }

    @Test
    void theThumbFollowsTheMouseUntilItIsLetGo() {
        Area area = new Area(6);
        ScrollBar bar = area.getVerticalScroll();
        assertFalse(bar.onClick(area, 30, 30, 0));
        assertTrue(bar.onClick(area, 66, 22, 0));
        assertEquals(0, area.getVerticalScrollOffset());
        assertTrue(bar.onMouseDragged(area, 66, 100, 0, 0));
        assertEquals(72, area.getVerticalScrollOffset());
        assertTrue(bar.onClickReleased(area, 66, 100, 0));
        assertFalse(bar.onMouseDragged(area, 66, 22, 0, 0));
        assertEquals(72, area.getVerticalScrollOffset());
    }

    @Test
    void boxesNest() {
        assertArrayEquals(new int[] {10, 10, 20, 20}, GuiHelper.clip(null, new int[] {10, 10, 20, 20}));
        assertArrayEquals(new int[] {15, 10, 15, 5}, GuiHelper.clip(new int[] {10, 10, 20, 20}, new int[] {15, 5, 100, 10}));
        assertArrayEquals(new int[] {50, 50, 0, 0}, GuiHelper.clip(new int[] {10, 10, 20, 20}, new int[] {50, 50, 5, 5}));
    }
}

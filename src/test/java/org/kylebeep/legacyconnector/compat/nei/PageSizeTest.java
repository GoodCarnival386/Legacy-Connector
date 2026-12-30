package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A recipe page is as large as what its handler draws. */
class PageSizeTest {
    private static NeiBridge.Recipe recipe(int... places) {
        List<NeiBridge.Slot> slots = new java.util.ArrayList<>();
        for (int i = 0; i < places.length; i += 2) slots.add(new NeiBridge.Slot(places[i], places[i + 1], List.of(), List.of(), -1));
        return new NeiBridge.Recipe(slots, List.of(), List.of(), null, 0, null);
    }

    /** ChromatiCraft's casting table: one recipe on a page, 214 wide, 122 or 154 high. */
    @Test
    void aWideBackgroundWidensThePage() {
        assertEquals(new PageSize.Size(214, 154), PageSize.needed(new int[][] {{0, 0, 214, 154}, null}, 1, 0));
    }

    /** Of several recipes on a page, one background may reach under the next; its text may not be cut. */
    @Test
    void aBackgroundUnderTheNextRecipeIsNotCounted() {
        assertEquals(new PageSize.Size(166, 0), PageSize.needed(new int[][] {{0, 0, 166, 130}, null}, 2, 0));
        assertEquals(new PageSize.Size(180, 75), PageSize.needed(new int[][] {{0, 0, 166, 130}, {10, 60, 180, 75}}, 2, 0));
    }

    /** A handler that moves its second recipe up on NEI's page: counted from where the viewer shows it. */
    @Test
    void thePlaceOnTheOldPageIsTakenOff() {
        assertEquals(new PageSize.Size(100, 60), PageSize.needed(new int[][] {null, {0, -24, 100, 36}}, 3, -24));
    }

    @Test
    void aShadeOverTheScreenIsNotThePage() {
        assertEquals(new PageSize.Size(256, 256), PageSize.needed(new int[][] {{-500, -500, 4000, 4000}, null}, 1, 0));
    }

    @Test
    void slotsAreInside() {
        assertEquals(203, PageSize.slots(recipe(10, 10, 186, 6)).width());
        assertEquals(27, PageSize.slots(recipe(10, 10, 10000, 10)).width()); // put away by its handler
        assertEquals(PageSize.WIDTH, PageSize.of(recipe(10, 10)).width());
        assertEquals(203, PageSize.exact(recipe(186, 6)).width());
    }

    @Test
    void recipesLaidOutAlikeAreOneLayout() {
        assertEquals(PageSize.layout(recipe(10, 10)), PageSize.layout(recipe(10, 10)));
        assertNotEquals(PageSize.layout(recipe(10, 10)), PageSize.layout(recipe(10, 28)));
    }

    /** Avaritia's table is drawn from 9 left of its recipe and 20 above it: the recipe stands that much further in, less the margin. */
    @Test
    void whatIsDrawnBeforeTheRecipeMovesItIn() {
        assertEquals(new PageSize.Inset(5, 16), PageSize.before(new int[][] {{-9, -20, 247, 188}, null}, 1, 0));
        assertEquals(new PageSize.Inset(0, 0), PageSize.before(new int[][] {{-4, -4, 160, 60}, null}, 1, 0));
        assertEquals(new PageSize.Inset(0, 0), PageSize.before(new int[][] {{-500, -500, 4000, 4000}, null}, 1, 0));
        // the background of the second of several on a page, moved up by its handler; its text counts
        assertEquals(new PageSize.Inset(0, 0), PageSize.before(new int[][] {{0, -40, 166, 36}, null}, 3, -24));
        assertEquals(new PageSize.Inset(0, 12), PageSize.before(new int[][] {null, {0, -40, 100, 36}}, 3, -24));
        assertEquals(new PageSize.Size(252, 204), new PageSize.Size(247, 188).with(new PageSize.Inset(5, 16)));
        assertEquals(0, PageSize.x(recipe(10, 10)));
        assertEquals(0, PageSize.y(recipe(10, 10)));
    }

    /** JEI has one size for a category: the largest, and it only grows. */
    @Test
    void aCategoryIsAsLargeAsItsLargestRecipe() {
        var frame = new PageSize.Frame(65, List.of());
        assertEquals(new PageSize.Size(166, 65), frame.size(false));
        assertEquals(new PageSize.Size(166, 65), frame.size(true));
    }

    /** GregTech's structure page is 176x166 and puts three rows of parts from y 137 on; a page whose slots are all on it stays as it is. */
    @Test
    void aPageReachesAsFarAsItsSlots() {
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {180, 191},
                PageSize.withSlots(176, 166, java.util.List.of(new int[] {1, 138, 16, 16}, new int[] {163, 174, 16, 16})));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[] {176, 166}, PageSize.withSlots(176, 166, java.util.List.of(new int[] {-4, 20, 16, 16})));
    }
}

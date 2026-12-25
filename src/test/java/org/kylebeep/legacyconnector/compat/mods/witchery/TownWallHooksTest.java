package org.kylebeep.legacyconnector.compat.mods.witchery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

/** The planned wall over ground of a given height; the surface block of a column is at that height. */
class TownWallHooksTest {
    /** A straight wall along the first index. */
    private static byte[][] line(int length) {
        byte[][] grid = new byte[length + 2][5];
        for (int i = 1; i <= length; i++) grid[i][2] = 2;
        return grid;
    }

    private static byte[][] plan(byte[][] grid, IntBinaryOperator height) {
        return plan(grid, height, (i, j) -> TownWallHooks.UNKNOWN);
    }

    private static byte[][] plan(byte[][] grid, IntBinaryOperator height, IntBinaryOperator land) {
        TownWallHooks.plan(grid, new TownWallHooks.Ground() {
            @Override
            public int from(int i, int j) {
                int h = height.applyAsInt(i, j);
                if (h == TownWallHooks.UNKNOWN) return h;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) h = Math.max(h, height.applyAsInt(i + a, j + b));
                return h + 1;
            }

            @Override
            public boolean solid(int i, int j, int y) {
                return y <= height.applyAsInt(i, j);
            }

            @Override
            public int land(int i, int j) {
                return land.applyAsInt(i, j);
            }
        });
        return grid;
    }

    private static int top(byte[][] grid, int i) {
        return TownWallHooks.top(grid, i, 2, 0, -99);
    }

    @Test
    void flatGroundKeepsTheModsNineBlocks() {
        byte[][] grid = plan(line(20), (i, j) -> 63);
        // the mod: the ground's search ends one below the surface block, the top is nine above that
        for (int i = 1; i <= 20; i++) {
            assertEquals(63, TownWallHooks.start(null, grid, i, 2, 0, 0, 70));
            assertEquals(62 + 9, top(grid, i));
        }
    }

    @Test
    void theWallGoesOverAHillHigherThanThePost() {
        IntBinaryOperator hill = (i, j) -> 63 + Math.max(0, 30 - Math.abs(i - 40));
        byte[][] grid = plan(line(80), hill);
        for (int i = 1; i <= 80; i++) {
            assertTrue(top(grid, i) >= hill.applyAsInt(i, 2) + 7, "column " + i);
            if (i > 1) assertTrue(Math.abs(top(grid, i) - top(grid, i - 1)) <= 1, "step at " + i);
        }
    }

    @Test
    void aSlopeOfTwoBlocksAStepLeavesNoGap() {
        IntBinaryOperator slope = (i, j) -> 63 + Math.min(20, Math.max(0, 2 * (i - 20)));
        byte[][] grid = plan(line(50), slope);
        for (int i = 1; i <= 50; i++) assertTrue(top(grid, i) >= slope.applyAsInt(i, 2) + 5, "column " + i);
        for (int i = 2; i <= 50; i++) assertTrue(Math.abs(top(grid, i) - top(grid, i - 1)) <= 1, "step at " + i);
    }

    @Test
    void atACliffTheWallGoesDownBlockByBlock() {
        byte[][] grid = plan(line(100), (i, j) -> i < 80 ? 63 : 110);
        assertEquals(62 + 9, top(grid, 1));
        for (int i = 2; i <= 100; i++) assertTrue(Math.abs(top(grid, i) - top(grid, i - 1)) <= 1, "step at " + i);
        assertEquals(109 + 9, top(grid, 90));
    }

    @Test
    void theMouthOfACaveIsCrossedFromRimToRim() {
        // rims of 63 and 73 with a hole down to 10 between them
        IntBinaryOperator land = (i, j) -> i <= 20 ? 63 : i >= 50 ? 73 : 66;
        byte[][] grid = plan(line(70), (i, j) -> i > 20 && i < 50 ? 10 : land.applyAsInt(i, j), land);
        for (int i = 2; i <= 70; i++) {
            int foot = TownWallHooks.floor(grid, i, 2);
            if (i > 21 && i < 49) {
                assertTrue(foot >= 62 && foot <= 72, "foot " + foot + " at " + i);
                assertEquals(foot + 1, TownWallHooks.start(null, grid, i, 2, 0, 0, 70));
                assertTrue(top(grid, i) >= foot + 9 && top(grid, i) <= foot + 11, "top at " + i);
            } else if (i < 20 || i > 50) {
                assertEquals(1, foot, "the ground is searched at " + i);
            }
            assertTrue(Math.abs(top(grid, i) - top(grid, i - 1)) <= 1, "step at " + i);
        }
        assertTrue(TownWallHooks.floor(grid, 25, 2) < TownWallHooks.floor(grid, 45, 2));
    }

    @Test
    void aValleyIsNoCave() {
        IntBinaryOperator valley = (i, j) -> 63 - Math.max(0, 20 - Math.abs(i - 40));
        byte[][] grid = plan(line(80), valley, (i, j) -> valley.applyAsInt(i, j) + 7);
        for (int i = 1; i <= 80; i++) assertEquals(1, TownWallHooks.floor(grid, i, 2));
        assertEquals(43 - 1 + 9, top(grid, 40), 1);
    }

    @Test
    void aVillageDownInACaveKeepsItsGround() {
        byte[][] grid = plan(line(20), (i, j) -> 10, (i, j) -> 63);
        for (int i = 1; i <= 20; i++) assertEquals(1, TownWallHooks.floor(grid, i, 2));
        assertEquals(9 + 9, top(grid, 10));
    }

    @Test
    void groundRisingBesideTheWallStaysBelowItsTop() {
        byte[][] grid = plan(line(20), (i, j) -> j > 2 ? 70 : 63);
        assertEquals(70 + 5, top(grid, 10));
    }

    @Test
    void aColumnOfUnknownGroundStaysTheModsAndDoesNotPullTheOthers() {
        byte[][] grid = plan(line(20), (i, j) -> i > 10 ? TownWallHooks.UNKNOWN : 63);
        assertEquals(62 + 9, top(grid, 9));
        assertEquals(10, TownWallHooks.top(grid, 15, 2, 1, 10));
        assertEquals(70, TownWallHooks.start(null, grid, 15, 2, 0, 0, 70));
    }

    @Test
    void anotherVillagesGridIsNotAnswered() {
        plan(line(5), (i, j) -> 63);
        assertEquals(77, TownWallHooks.top(line(5), 2, 2, 60, 77));
    }
}

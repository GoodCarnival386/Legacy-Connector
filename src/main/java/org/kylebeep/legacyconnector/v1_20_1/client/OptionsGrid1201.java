package org.kylebeep.legacyconnector.v1_20_1.client;

import java.util.List;

/**
 * Where a button stands that a 1.19.4 or 1.20.1 mod adds to the grid of the options screen. Up to 1.20.1 that grid ended with the row of the Done button (20
 * high, 6 below the row before), so a mod's row came 24 below Done's upper edge, and a negative padding pulled the button up beside Done. 1.21.1 has Done in
 * the footer: the same button is pulled onto the last row of the game's own buttons. Read in both versions' {@code OptionsScreen.init()}.
 */
public final class OptionsGrid1201 {
    /** Done's height and the grid's padding below each row. */
    private static final int AFTER_DONE = 20 + 4;
    /** The grid's padding below each row, in both versions. */
    private static final int PADDING_BOTTOM = 4;

    private OptionsGrid1201() {}

    /**
     * The upper edge of an added button.
     *
     * @param added the button as the grid placed it: x, y, width, height
     * @param own the game's own buttons of the grid
     * @param done the Done button
     * @return its place in the old grid, seen from Done, when it covers one of the game's buttons and that place is free and on the screen; else its y
     */
    public static int y(int[] added, List<int[]> own, int[] done, int screenHeight) {
        boolean covers = false;
        int end = Integer.MIN_VALUE;
        for (int[] b : own) {
            covers |= meet(added, b);
            end = Math.max(end, b[1] + b[3] + PADDING_BOTTOM);
        }
        if (!covers) return added[1];
        int[] moved = {added[0], done[1] + AFTER_DONE + added[1] - end, added[2], added[3]};
        if (moved[1] < 0 || moved[1] + moved[3] > screenHeight || meet(moved, done)) return added[1];
        for (int[] b : own) if (meet(moved, b)) return added[1];
        return moved[1];
    }

    private static boolean meet(int[] a, int[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }
}

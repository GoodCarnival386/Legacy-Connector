package org.kylebeep.legacyconnector.v1_7_10.client;

/**
 * A corner lit with exactly the light its renderer set. The game and Sodium light a corner with the larger of the light in the model and the world's, so a
 * renderer that sets a dimmer one of its own (the core of an energy cell, brighter the more it holds) was drawn in full daylight. Such a light has no part of the
 * sky's: that half holds {@link #MARK}, which the world's light never is there (its steps are of 16) and which nobody sees where the mark is not known.
 */
public final class OwnLight {
    private static final int MARK = 1;

    private OwnLight() {}

    /** The light of a model's corner that is to be drawn with block light {@code light} (0 to 240) alone. */
    public static int of(int light) {
        return light & 0xFFFF | MARK << 16;
    }

    public static boolean is(int baked) {
        return baked >>> 16 == MARK;
    }
}

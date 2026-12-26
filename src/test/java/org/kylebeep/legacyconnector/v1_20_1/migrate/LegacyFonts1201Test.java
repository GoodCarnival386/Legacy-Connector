package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** A mod's own TrueType font has 1.20.1's size and baseline with 1.21.1's FreeType provider (#776). */
class LegacyFonts1201Test {
    /** A font of 1000 units per em, 900 up and 300 down: 1.20.1's height 12 covered all 1200 units, so the em is 10. */
    @Test
    void theHeightIsMeasuredFromAscentToDescent() {
        float scale = 12.0F / 1200.0F;
        assertEquals(10.0F, LegacyFonts1201.emSize(scale, 1.0F / 1000.0F), 1.0E-4F);
        assertEquals(12.0F, LegacyFonts1201.emSize(12.0F / 1000.0F, 1.0F / 1000.0F), 1.0E-4F);
    }

    /** The baseline lay (ascent - 3) below y and lies 7 below it now; the difference stays on the pixels of the glyph texture. */
    @Test
    void theBaselineIsTheOldOne() {
        assertEquals(0.0F, LegacyFonts1201.baselineShift(10.0F, 8.0F), 1.0E-6F);
        assertEquals(-6.0F, LegacyFonts1201.baselineShift(4.0F, 8.0F), 1.0E-6F);
        assertEquals(-5.875F, LegacyFonts1201.baselineShift(4.1F, 8.0F), 1.0E-6F);
    }
}

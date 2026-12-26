package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** The threshold a mod's own shader program gets for the legacy alpha test: a fragment goes when its alpha is not above it, none below zero. */
class AlphaTest1710Test {
    private static boolean passes(float alpha, boolean test, int func, float ref) {
        float r = RenderContext.programAlphaRef(test, func, ref);
        return !(r >= 0.0F && !(alpha > r)); // as GlslTranslator.withAlphaTest writes it
    }

    @Test
    void theModsThresholdIsKept() {
        float faint = 5 / 255F;
        assertTrue(passes(faint, true, 516, 0.003921569F));
        assertTrue(passes(faint, true, 516, 0.01F));
        assertFalse(passes(faint, true, 516, 0.1F));
        assertFalse(passes(0.0F, true, 516, 0.0F));
    }

    @Test
    void greaterOrEqualKeepsTheReferenceItself() {
        assertTrue(passes(0.0F, true, 518, 0.0F));
        assertTrue(passes(128 / 255F, true, 518, 128 / 255F));
        assertFalse(passes(127 / 255F, true, 518, 128 / 255F));
    }

    @Test
    void offOrAlwaysDropsNothing() {
        assertTrue(passes(0.0F, false, 516, 0.5F));
        assertTrue(passes(0.0F, true, 519, 0.5F));
    }
}

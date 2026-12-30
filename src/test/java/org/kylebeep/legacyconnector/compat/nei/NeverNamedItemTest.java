package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NeverNamedItemTest {
    @Test
    void anUnnamedBlockWithoutATabIsTechnical() {
        assertTrue(TechnicalItems.neverNamed("tile.null", false));
        assertTrue(TechnicalItems.neverNamed("item.null", false));
    }

    @Test
    void aNamedItemIsNeverHiddenEvenWithoutALangEntryOrATab() {
        assertFalse(TechnicalItems.neverNamed("tile.rpbatbox", false));
        assertFalse(TechnicalItems.neverNamed("item.someThing", false));
        assertFalse(TechnicalItems.neverNamed(null, false));
        assertFalse(TechnicalItems.neverNamed("tile.null", true));
    }
}

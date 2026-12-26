package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection;
import org.junit.jupiter.api.Test;

class Unsided1710Test {
    /** A machine with one setting per side: only the fourth takes power. */
    private static final int[] SIDES = {0, 0, 0, 20, 0, 0};

    @Test
    void aTableOfSixIsAskedFromItsRealSides() {
        assertEquals(20, Unsided1710.amount(ForgeDirection.UNKNOWN, d -> SIDES[d.ordinal()]));
        assertEquals(0, Unsided1710.amount(ForgeDirection.UP, d -> SIDES[d.ordinal()]), "a named side stays that side");
        assertTrue(Unsided1710.may(ForgeDirection.UNKNOWN, d -> SIDES[d.ordinal()] > 0));
        assertFalse(Unsided1710.may(ForgeDirection.UNKNOWN, d -> SIDES[d.ordinal()] > 50));
    }

    @Test
    void aTileThatKnowsTheUnknownSideAnswersForItself() {
        assertEquals(7, Unsided1710.amount(ForgeDirection.UNKNOWN, d -> d == ForgeDirection.UNKNOWN ? 7 : 1));
        assertThrows(IndexOutOfBoundsException.class, () -> Unsided1710.amount(ForgeDirection.UP, d -> SIDES[d.ordinal() + 6]));
    }
}

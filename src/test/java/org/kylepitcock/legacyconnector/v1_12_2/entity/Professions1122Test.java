package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class Professions1122Test {
    @Test
    void aCareerWithoutATranslationIsNamedAfterItsId() {
        assertEquals("Jammer", Professions1122.readable("actuallyadditions.jammer"));
        assertEquals("Jam Seller", Professions1122.readable("jam_seller"));
        assertEquals("Stable Hand", Professions1122.readable("stableHand"));
        assertEquals("Villager", Professions1122.readable(""));
    }
}

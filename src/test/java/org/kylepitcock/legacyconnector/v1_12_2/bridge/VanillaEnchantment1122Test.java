package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 1.12.2's own numbers of vanilla enchantments, which mods read (#717: Sharpness answered a highest level of 1, so its upgrade recipe was missing). */
class VanillaEnchantment1122Test {
    @Test
    void levelsAndCosts() {
        var sharpness = new VanillaEnchantment1122("SHARPNESS");
        assertEquals(5, sharpness.getMaxLevel());
        assertEquals(12, sharpness.getMinEnchantability(2));
        assertEquals(32, sharpness.getMaxEnchantability(2));
        var fire = new VanillaEnchantment1122("FIRE_ASPECT");
        assertEquals(2, fire.getMaxLevel());
        assertEquals(30, fire.getMinEnchantability(2));
        assertEquals(71, fire.getMaxEnchantability(2));
        assertEquals(30, VanillaEnchantment1122.SPECS.size());
    }

    @Test
    void exclusions() {
        assertTrue(VanillaEnchantment1122.excludes("sharpness", "smite"));
        assertTrue(VanillaEnchantment1122.excludes("fortune", "silk_touch"));
        assertFalse(VanillaEnchantment1122.excludes("protection", "feather_falling"));
        assertFalse(VanillaEnchantment1122.excludes("fire_aspect", "sharpness"));
    }
}

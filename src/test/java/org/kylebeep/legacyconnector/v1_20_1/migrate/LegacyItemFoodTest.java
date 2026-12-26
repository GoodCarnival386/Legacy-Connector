package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** What a stack feeds once the item's put-back 1.20.1 methods were asked. */
class LegacyItemFoodTest {
    private final String bread = "bread", pie = "pie";

    @Test
    void unhookedItemsKeepTheStacksFood() {
        assertSame(bread, LegacyItemFood.answer(bread, new String("bread"), true, bread));
        assertNull(LegacyItemFood.answer(null, null, false, null));
    }

    @Test
    void aHookMakesAnItemEdibleOrNot() {
        assertSame(pie, LegacyItemFood.answer(null, null, true, pie));
        assertSame(pie, LegacyItemFood.answer(bread, bread, true, pie));
        assertNull(LegacyItemFood.answer(bread, bread, false, bread));
        // edible says yes and nobody gives a food: nothing to eat, as 1.20.1's eat did nothing without one
        assertNull(LegacyItemFood.answer(null, null, true, null));
    }
}

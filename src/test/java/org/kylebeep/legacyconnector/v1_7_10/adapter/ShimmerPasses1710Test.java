package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10 asked an item for its shimmer once per drawn pass of its icon ({@code hasEffect(stack, pass)}). */
class ShimmerPasses1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Item shimmersOn(int only) {
        return new Item() {
            @Override
            public boolean hasEffect(ItemStack stack, int pass) {
                return pass == only;
            }
        };
    }

    @Test
    void anyDrawnPassShimmers() {
        assertTrue(ItemCallbacks.laterPassShimmers(shimmersOn(1), null, 2));
        assertTrue(ItemCallbacks.laterPassShimmers(shimmersOn(2), null, 3));
        assertFalse(ItemCallbacks.laterPassShimmers(shimmersOn(2), null, 2)); // a pass that is not drawn
        assertFalse(ItemCallbacks.laterPassShimmers(shimmersOn(7), null, 1));
    }
}

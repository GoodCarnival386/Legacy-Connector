package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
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

    private static Item shimmersOn(int only, int passes) {
        return new Item() {
            @Override
            public boolean requiresMultipleRenderPasses() {
                return passes > 1;
            }

            @Override
            public int getRenderPasses(int metadata) {
                return passes;
            }

            @Override
            public int getDamage(ItemStack stack) {
                return 0;
            }

            @Override
            public boolean hasEffect(ItemStack stack, int pass) {
                return pass == only;
            }
        };
    }

    @Test
    void anyDrawnPassShimmers() {
        var stack = new ItemStack(Items.stick);
        assertTrue(ItemCallbacks.foil(shimmersOn(0, 1), stack));
        assertTrue(ItemCallbacks.foil(shimmersOn(0, 2), stack));
        assertTrue(ItemCallbacks.foil(shimmersOn(1, 2), stack));
        assertTrue(ItemCallbacks.foil(shimmersOn(2, 3), stack));
        assertFalse(ItemCallbacks.foil(shimmersOn(1, 1), stack)); // a pass that is not drawn
        assertFalse(ItemCallbacks.foil(shimmersOn(2, 2), stack));
    }
}

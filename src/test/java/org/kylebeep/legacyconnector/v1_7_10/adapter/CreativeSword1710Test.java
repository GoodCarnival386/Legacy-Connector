package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemSword;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;

/** A mod's sword leaves blocks alone in creative mode, its other items do not. */
class CreativeSword1710Test {
    static class Blade extends ItemSword {
        Blade() { super(Item.ToolMaterial.IRON); }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void onlySwordsAndOnlyInCreativeMode() throws Exception {
        var open = OpenItemRegistry.open();
        try {
            assertTrue(ItemCallbacks.sparesBlocks(new Blade(), true));
            assertFalse(ItemCallbacks.sparesBlocks(new Blade(), false));
            assertFalse(ItemCallbacks.sparesBlocks(new Item(), true));
        } finally {
            open.restore();
        }
    }
}

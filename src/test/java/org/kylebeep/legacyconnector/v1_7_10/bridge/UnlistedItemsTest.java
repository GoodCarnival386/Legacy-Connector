package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import org.junit.jupiter.api.Test;

/** An item with a name but no tab and no listing is findable, as NEI had it; a technical block's item is not (#721). */
class UnlistedItemsTest {
    static class Frame extends Item {}

    @Test
    void anItemWithoutATabIsListedAndABlocksItemOnlyFromBeforeTabs() {
        assertTrue(CreativeTabBridge.listedWithoutListing(Frame.class, false));
        assertFalse(CreativeTabBridge.listedWithoutListing(ItemBlock.class, false));
        assertTrue(CreativeTabBridge.listedWithoutListing(ItemBlock.class, true));
    }
}

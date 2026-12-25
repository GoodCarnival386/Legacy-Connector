package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Thaumcraft 3's nuggets (#721): iron (0) and quicksilver (5) have items, tin (2) is named in the ore dictionary only. */
class MissingSubtype1710Test {
    @Test
    void onlyAKindWithoutAnItemIsMissing() {
        GameForTests.boot();
        Item nugget = new Item().setHasSubtypes(true);
        assertFalse(ItemBridge.missingSubtype(nugget, 2), "not registered yet: nothing is known");
        nugget.mcc$variants.put(0, net.minecraft.world.item.Items.IRON_NUGGET);
        nugget.mcc$variants.put(5, net.minecraft.world.item.Items.GOLD_NUGGET);
        assertTrue(ItemBridge.missingSubtype(nugget, 2));
        assertFalse(ItemBridge.missingSubtype(nugget, 0));
        assertFalse(ItemBridge.missingSubtype(nugget, 5));
        assertFalse(ItemBridge.missingSubtype(nugget, Short.MAX_VALUE), "the wildcard");
        Item plain = new Item();
        plain.mcc$variants.put(0, net.minecraft.world.item.Items.STICK);
        assertFalse(ItemBridge.missingSubtype(plain, 3), "no subtypes: the same item");
        assertFalse(ItemBridge.missingSubtype(null, 0));
    }
}

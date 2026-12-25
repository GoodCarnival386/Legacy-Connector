package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An item whose own {@code addCreativeItems} adds nothing is kept out of the made-up tab; one that says nothing about it is not. */
class UnlistedItems147Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    static class Hidden extends Item {
        @Override
        public void addCreativeItems(ArrayList itemList) {}
    }

    static class Listed extends Item {
        @Override
        @SuppressWarnings("unchecked")
        public void addCreativeItems(ArrayList itemList) {
            itemList.add(this);
        }
    }

    static class Plain extends Item {}

    @Test
    void anEmptyListingHidesTheItem() {
        assertTrue(CreativeTabBridge.listsNothing(new Hidden()));
        assertFalse(CreativeTabBridge.listsNothing(new Listed()));
        assertFalse(CreativeTabBridge.listsNothing(new Plain()));
    }
}

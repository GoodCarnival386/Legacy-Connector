package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class LegacyTabLooksTest {
    @Test
    void aTabsOwnPictureIsUsedWhenAModShipsIt() {
        assertEquals(ResourceLocation.withDefaultNamespace("textures/gui/container/creative_inventory/tab_furniture.png"),
                LegacyTabLooks.picture("minecraft", LegacyTabLooks.path("Furniture.png"), id -> true));
    }

    @Test
    void aPictureNobodyShipsLeavesTheNormalOne() {
        assertNull(LegacyTabLooks.picture("minecraft", LegacyTabLooks.path("furniture.png"), id -> false));
        assertNull(LegacyTabLooks.picture("minecraft", null, id -> true));
    }

    @Test
    void theGamesOwnPicturesNeedNoMod() {
        assertNull(LegacyTabLooks.picture("minecraft", LegacyTabLooks.path("items.png"), id -> true));
        assertEquals("textures/gui/container/creative_inventory/tab_item_search.png",
                LegacyTabLooks.picture("minecraft", LegacyTabLooks.path("item_search.png"), id -> false).getPath());
    }
}

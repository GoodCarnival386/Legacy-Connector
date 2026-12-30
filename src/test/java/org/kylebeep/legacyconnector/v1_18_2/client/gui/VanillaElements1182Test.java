package org.kylebeep.legacyconnector.v1_18_2.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.junit.jupiter.api.Test;

/** The vanilla HUD elements are told apart: a mod asks the layer events for one of them and registers its overlays beside one. */
class VanillaElements1182Test {
    @Test
    void everyElementIsItsOwn() {
        assertNotEquals(ForgeIngameGui1182.POTION_ICONS_ELEMENT, ForgeIngameGui1182.HOTBAR_ELEMENT);
        assertEquals(VanillaGuiLayers.HOTBAR, ForgeIngameGui1182.layerOf(ForgeIngameGui1182.HOTBAR_ELEMENT));
        assertEquals(VanillaGuiLayers.EFFECTS, ForgeIngameGui1182.layerOf(ForgeIngameGui1182.POTION_ICONS_ELEMENT));
        assertEquals(ForgeIngameGui1182.HOTBAR_ELEMENT, ForgeIngameGui1182.elementOf(VanillaGuiLayers.HOTBAR));
    }

    /** Forge 40's ForgeIngameGui registered every element in the registry (its bytecode): a mod's own crosshair asks whether the game's is enabled. */
    @Test
    void theGamesElementsAreInTheRegistry() throws Exception {
        int elements = 0;
        for (var field : ForgeIngameGui1182.class.getFields()) {
            if (!field.getName().endsWith("_ELEMENT")) continue;
            var entry = OverlayRegistry1182.getEntry((IIngameOverlay1182) field.get(null));
            assertNotNull(entry, field.getName());
            assertTrue(entry.isEnabled(), field.getName());
            elements++;
        }
        assertEquals(26, elements);
        assertEquals("Crosshair", OverlayRegistry1182.getEntry(ForgeIngameGui1182.CROSSHAIR_ELEMENT).getDisplayName());
        assertNull(OverlayRegistry1182.getEntry((gui, pose, partial, width, height) -> {}), "an overlay nobody registered");
        assertEquals("Vignette", OverlayRegistry1182.orderedEntries().get(0).getDisplayName());
    }
}

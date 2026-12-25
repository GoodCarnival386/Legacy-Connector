package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.ReflectionHelper;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiIngame;
import org.junit.jupiter.api.Test;

/** Fields of the old HUD that mods reach by reflection exist and stand for the modern HUD's (#310: a tick handler failed in every frame). */
class HudFields1710Test {
    @Test
    void eachIsFoundAndHasItsAccessors() {
        for (String name : new String[] {"remainingHighlightTicks", "highlightingItemStack", "updateCounter", "recordPlaying", "recordPlayingUpFor", "recordIsPlaying"}) {
            var field = ReflectionHelper.findField(GuiIngame.class, "k", name);
            assertEquals(name, field.getName());
            assertDoesNotThrow(() -> GuiIngame.class.getDeclaredMethod("mcc$get$" + name, GuiIngame.class));
            assertDoesNotThrow(() -> GuiIngame.class.getDeclaredMethod("mcc$set$" + name, GuiIngame.class, field.getType()));
        }
    }

    /** The modern fields behind them, by name: a renamed one would read as nothing. */
    @Test
    void theModernFieldsExist() {
        for (String name : new String[] {"toolHighlightTimer", "lastToolHighlight", "tickCount", "overlayMessageString", "overlayMessageTime", "animateOverlayMessageColor"})
            assertDoesNotThrow(() -> net.minecraft.client.gui.Gui.class.getDeclaredField(name));
    }
}

package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiRepair;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import org.junit.jupiter.api.Test;

/** Which container screens get the keys: the game's own anvil screen has a name field, and a mod's anvil opens that very class. */
class ReadsKeys1710Test {
    private abstract static class Plain extends GuiContainer {
        Plain() {
            super(null);
        }
    }

    private abstract static class Named extends Plain {
        @Override
        public void keyTyped(char c, int keyCode) {}
    }

    private abstract static class Below extends Named {}

    @Test
    void theGamesOwnAnvilScreenReadsItsNameField() {
        assertTrue(ClientGui.readsKeys(GuiRepair.class));
    }

    @Test
    void aModsScreenIsAskedForItsOwnKeyMethod() {
        assertTrue(ClientGui.readsKeys(Named.class));
        assertTrue(ClientGui.readsKeys(Below.class));
        assertFalse(ClientGui.readsKeys(Plain.class));
        assertFalse(ClientGui.readsKeys(GuiContainer.class));
    }
}

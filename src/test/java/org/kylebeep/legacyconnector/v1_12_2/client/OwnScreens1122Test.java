package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiHopper;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiRepair;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_12_2.net.minecraftforge.fml.client.FMLConfigGuiFactory;
import org.junit.jupiter.api.Test;

/** Screens of the game and of FML that mods extend without repeating what the original already does. */
class OwnScreens1122Test {
    static class OwnAnvil extends GuiRepair {
        OwnAnvil() {
            super((legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer) null, (legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }
    }

    static class OwnHopper extends GuiHopper {
        OwnHopper() {
            super(null, null);
        }
    }

    static class OwnFactory extends FMLConfigGuiFactory {
        @Override
        public GuiScreen createConfigGui(GuiScreen parent) {
            return null;
        }
    }

    @Test
    void theNameFieldOfAModsAnvilGetsTheKeys() {
        assertTrue(LegacyContainerScreen1122.readsKeys(OwnAnvil.class));
        assertTrue(LegacyContainerScreen1122.readsKeys(GuiRepair.class));
        assertFalse(LegacyContainerScreen1122.readsKeys(OwnHopper.class));
    }

    @Test
    void aFactoryThatOnlyMakesTheScreenHasOne() {
        assertTrue(new OwnFactory().hasConfigGui());
    }
}

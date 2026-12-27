package legacyconnector.v1_6_4.net.minecraft.src.forge;

import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/**
 * The GUI handler of Forge before FML's. Forge 3 (1.2.5) had one call for both sides: the Container on the server, the GuiScreen on the client. The builds for
 * 1.2.3 and 1.2.4 had one for each, {@code getGuiContainer} in the server's Forge and {@code getGuiScreen} in the client's. A mod has the one of its build.
 */
public interface IGuiHandler {
    default Object getGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }

    default Container getGuiContainer(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }

    default GuiScreen getGuiScreen(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }
}

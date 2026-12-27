package org.kylebeep.legacyconnector.v1_18_2.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.kylebeep.legacyconnector.core.client.LeftWindow;
import org.kylebeep.legacyconnector.v1_20_1.Forge1201Runtime;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ModOwners1201;

/**
 * A mod of 1.13.2 to 1.18.2 goes from its own window straight to the player's inventory ({@code setScreen(new InventoryScreen(player))}). 1.13.2's
 * container screens made their container the open one when they were set up; until 1.18.2 {@code handleInventoryMouseClick} sent a click whatever window
 * was open. Since 1.19 a click for another window than the open one is ignored, so mods of 1.19.2 and later put the inventory back themselves.
 */
public final class InventoryReturn1182 {
    private InventoryReturn1182() {}

    public static void onOpening(ScreenEvent.Opening event) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player == null || player.containerMenu == player.inventoryMenu || !LeftWindow.showsInventory(event.getNewScreen())) return;
        AbstractContainerMenu open = player.containerMenu;
        if (ofOldMod(open, event.getCurrentScreen())) LeftWindow.leave(open);
    }

    /** Whether the window or the screen that shows it is a mod's of those versions. */
    private static boolean ofOldMod(AbstractContainerMenu menu, Screen screen) {
        String mod = ModOwners1201.of(menu.getClass());
        if (mod == null && screen != null) mod = ModOwners1201.of(screen.getClass());
        return mod != null && clicksAnyWindow(Forge1201Runtime.sourceVersion(mod));
    }

    /** Whether the version's client sent clicks for a window that was not the open one. */
    static boolean clicksAnyWindow(String source) {
        return switch (source) {
            case "1.13.2", "1.14.4", "1.15.2", "1.16.1", "1.16.5", "1.17.1", "1.18.2" -> true;
            default -> false;
        };
    }
}

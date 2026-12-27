package org.kylebeep.legacyconnector.vb1_7_3;

import java.lang.ref.WeakReference;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.DispenserBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.block.entity.FurnaceBlockEntity;
import legacyconnector.vb1_7_3.net.minecraft.client.Minecraft;
import legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.Screen;
import legacyconnector.vb1_7_3.net.minecraft.client.gui.screen.ingame.*;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.screen.*;

/**
 * The original screen a mod's {@code OnTickInGUI} is given for the window the player has open: the mod's own screen, or for one of the game's the Beta
 * screen of that container with the native window's size, so a list drawn beside the inventory finds its place. It stays the same object while the window
 * is open, as it did in Beta (mods lay out their overlay when they see another one).
 */
public final class HookScreensB173 {
    /** What the client shows. {@code original}: a mod's own screen; {@code container}: a window with slots, {@code panelWidth} by {@code panelHeight}. */
    public record Window(Object shown, Screen original, boolean container, int width, int height, int panelWidth, int panelHeight) {}

    private static WeakReference<Object> window;
    private static Screen screen;

    static {
        org.kylebeep.legacyconnector.core.WorldStateReset.onWorldLeft(HookScreensB173::forget);
    }

    private HookScreensB173() {}

    private static synchronized void forget() {
        window = null;
        screen = null;
    }

    public static synchronized Screen of(Window open, PlayerEntity player, Minecraft minecraft) {
        if (open == null) {
            forget();
            return null;
        }
        if (open.original() != null) return open.original();
        ScreenHandler container = open.container() ? player.currentScreenHandler : null;
        boolean same = screen != null && window != null && window.get() == open.shown() && (screen instanceof HandledScreen h ? h.container : null) == container;
        if (!same) {
            window = new WeakReference<>(open.shown());
            screen = container == null ? new Screen() : create(container, player);
        }
        if (screen instanceof HandledScreen handled) handled.mcc$panel(open.panelWidth(), open.panelHeight());
        if (!same || screen.width != open.width() || screen.height != open.height()) screen.init(minecraft, open.width(), open.height());
        return screen;
    }

    private static HandledScreen create(ScreenHandler container, PlayerEntity player) {
        HandledScreen made;
        if (container == player.playerScreenHandler) made = new InventoryScreen(player);
        else if (container instanceof CraftingScreenHandler c) made = new CraftingScreen(player.inventory, c.world, c.x, c.y, c.z);
        else if (container instanceof FurnaceScreenHandler) made = new FurnaceScreen(player.inventory, new FurnaceBlockEntity());
        else if (container instanceof DispenserScreenHandler) made = new DispenserScreen(player.inventory, new DispenserBlockEntity());
        else if (container instanceof GenericContainerScreenHandler c) made = new DoubleChestScreen(player.inventory, c.inventory);
        else made = new HandledScreen(container) {
            @Override protected void drawBackground(float delta) {}
        };
        made.container = container;
        return made;
    }
}

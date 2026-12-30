package org.kylebeep.legacyconnector.compat.nei;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import org.kylebeep.legacyconnector.compat.cofh.CofhGuiTanks;

/**
 * What a legacy screen shows under the mouse besides its slots, as something a recipe viewer can look up: the fluid of a gauge the GUI draws, and an item
 * an NEI object handler names for that spot. Slots are the viewer's own business.
 */
public final class GuiIngredients {
    private GuiIngredients() {}

    /** A modern {@code ItemStack} or {@code FluidStack} and its area on the screen. */
    public record Found(Object ingredient, int x, int y, int width, int height) {}

    public static List<Found> under(GuiContainer legacy, int guiLeft, int guiTop, double mouseX, double mouseY) {
        if (legacy == null) return List.of();
        int mx = (int) Math.floor(mouseX), my = (int) Math.floor(mouseY);
        List<Found> out = new ArrayList<>();
        try {
            for (var g : CofhGuiTanks.gauges(legacy)) add(out, new Found(g.fluid(), guiLeft + g.x(), guiTop + g.y(), g.width(), g.height()), mx, my);
            for (var handler : legacyconnector.v1_7_10.codechicken.nei.forge.GuiContainerManager.objectHandlers) {
                var stack = handler.getStackUnderMouse(legacy, mx - guiLeft, my - guiTop);
                if (stack == null) continue;
                var modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(stack);
                if (!modern.isEmpty()) add(out, new Found(modern, mx - 8, my - 8, 16, 16), mx, my);
            }
        } catch (RuntimeException | LinkageError e) {
            // a handler that fails answers nothing
        }
        return out;
    }

    /** The 1.12.2 counterpart: only the fluid gauges (there is no NEI there). */
    public static List<Found> under1122(legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainer legacy, int guiLeft, int guiTop, double mouseX,
                                        double mouseY) {
        if (legacy == null) return List.of();
        List<Found> out = new ArrayList<>();
        try {
            for (var g : CofhGuiTanks.gauges1122(legacy)) {
                add(out, new Found(g.fluid(), guiLeft + g.x(), guiTop + g.y(), g.width(), g.height()), (int) Math.floor(mouseX), (int) Math.floor(mouseY));
            }
        } catch (RuntimeException | LinkageError e) {
            // a gauge that fails answers nothing
        }
        return out;
    }

    private static void add(List<Found> out, Found f, int x, int y) {
        if (x >= f.x && x < f.x + f.width && y >= f.y && y < f.y + f.height) out.add(f);
    }
}

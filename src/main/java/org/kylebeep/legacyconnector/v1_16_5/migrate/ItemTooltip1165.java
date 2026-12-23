package org.kylebeep.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.mixinplugin.LegacyHookTargets;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Gui1192;

/** The hovered item's tooltip drawn through the put-back {@code Screen.renderTooltip(pose, stack, x, y)}, so that hooks at its head or end run (render thread only). */
public final class ItemTooltip1165 {
    /** The put-back method of a screen. */
    public interface Drawn {
        void legacyconnector$itemTooltip1165(PoseStack pose, ItemStack stack, int x, int y);
    }

    /** What 1.21.1 was about to draw, at a place the old method may have been handed changed. */
    public interface Drawing {
        void at(int x, int y);
    }

    private static Boolean hooked;
    private static Drawing pending;

    private ItemTooltip1165() {}

    /** Whether a translated mixin hooks the old method (decided once: every mixin on the class is known when a screen draws). */
    public static boolean hooked() {
        Boolean h = hooked;
        if (h == null) {
            hooked = h = LegacyHookTargets.hooked("net/minecraft/client/gui/screens/Screen", "renderTooltip",
                    "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;II)V");
        }
        return h;
    }

    /** Asks {@code screen}'s old method; a hook that cancels it draws the tooltip itself, or none. */
    public static void draw(Drawn screen, PoseStack pose, ItemStack stack, int x, int y, Drawing drawing) {
        Drawing outer = pending;
        pending = drawing;
        try {
            screen.legacyconnector$itemTooltip1165(pose, stack, x, y);
        } finally {
            pending = outer;
        }
    }

    /** The old method's body: the drawing it stands in front of; called by someone else, the game's tooltip of the stack. */
    public static void body(PoseStack pose, ItemStack stack, int x, int y) {
        Drawing drawing = pending;
        pending = null; // a tooltip drawn from within the drawing is its own
        if (drawing != null) drawing.at(x, y);
        else Gui1192.graphics(pose).renderTooltip(Minecraft.getInstance().font, stack, x, y);
    }
}

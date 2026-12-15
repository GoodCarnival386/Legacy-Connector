package org.kylepitcock.legacyconnector.v1_16_5.client;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Vector2ic;

/**
 * Posts Forge 36's tooltip post events ({@link TooltipPostBackground1165}, {@link TooltipPostText1165}) where NeoForge has none: at the end of
 * {@code GuiGraphics.renderTooltipInternal} (mixin {@code GuiGraphicsTooltipPost1165Mixin}). The box is measured as vanilla measured it (widest component,
 * the heights, the positioner), with the position and font NeoForge's {@code RenderTooltipEvent.Pre} left (its last listener's answer). Inactive, and one
 * flag test per tooltip, until a mod loads one of the event classes.
 *
 * <p>What is not as in Forge 36: both events come after the text (Forge posted {@code PostBackground} before it, so what a mod draws there now covers the
 * text); the lines are the text the tooltip was asked to show through {@code renderTooltip}/{@code renderComponentTooltip} with text (empty for a
 * tooltip given as already split character sequences, or as components only).
 */
public final class Tooltips1165 {
    private static volatile boolean active;
    private static RenderTooltipEvent.Pre lastPre;
    private static List<? extends FormattedText> lines = List.of();

    private Tooltips1165() {
    }

    static synchronized void activate() {
        if (active) return;
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RenderTooltipEvent.Pre.class, e -> lastPre = e);
        active = true;
    }

    /** The text of the tooltip about to be drawn (called at the start of the text entry points). */
    public static void lines(List<? extends FormattedText> text) {
        if (active) lines = text == null ? List.of() : text;
    }

    public static void afterTooltip(GuiGraphics graphics, ItemStack stack, Font font, List<ClientTooltipComponent> components, int mouseX, int mouseY,
                                    ClientTooltipPositioner positioner) {
        if (!active || components.isEmpty()) return;
        RenderTooltipEvent.Pre pre = lastPre;
        lastPre = null;
        List<? extends FormattedText> text = lines;
        lines = List.of();
        if (pre != null && pre.getComponents() == components) {
            font = pre.getFont();
            mouseX = pre.getX();
            mouseY = pre.getY();
        }
        int width = 0;
        int height = components.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent c : components) {
            width = Math.max(width, c.getWidth(font));
            height += c.getHeight();
        }
        Vector2ic at = positioner.positionTooltip(graphics.guiWidth(), graphics.guiHeight(), mouseX, mouseY, width, height);
        ItemStack s = stack == null ? ItemStack.EMPTY : stack;
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        try {
            NeoForge.EVENT_BUS.post(new TooltipPostBackground1165(s, text, graphics.pose(), at.x(), at.y(), font, width, height));
            NeoForge.EVENT_BUS.post(new TooltipPostText1165(s, text, graphics.pose(), at.x(), at.y(), font, width, height));
        } finally {
            graphics.pose().popPose();
        }
    }
}

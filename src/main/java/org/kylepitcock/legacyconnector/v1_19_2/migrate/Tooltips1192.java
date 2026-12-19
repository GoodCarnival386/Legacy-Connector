package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

/**
 * Forge 43's tooltip hooks and events (1.19.2 jars, forward stage C). 1.19.2 drew tooltips on a {@code PoseStack} and passed a fallback font
 * beside the tooltip's own; 1.21.1 draws on a {@code GuiGraphics}, has one font, and positions the tooltip through a positioner (vanilla's default,
 * which 1.19.2's placement was). The fallback font goes: 1.21.1 picks the font itself.
 */
public final class Tooltips1192 {
    private Tooltips1192() {}

    /** {@code ForgeHooksClient.gatherTooltipComponents(stack, lines, mouseX, screenWidth, screenHeight, font, fallbackFont)}. */
    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines, int mouseX, int screenWidth,
            int screenHeight, Font font, Font fallbackFont) {
        return ClientHooks.gatherTooltipComponents(stack, lines, mouseX, screenWidth, screenHeight, font != null ? font : fallbackFont);
    }

    /** {@code ForgeHooksClient.gatherTooltipComponents(stack, lines, image, mouseX, screenWidth, screenHeight, font, fallbackFont)}. */
    public static List<ClientTooltipComponent> gatherTooltipComponents(ItemStack stack, List<? extends FormattedText> lines,
            Optional<TooltipComponent> image, int mouseX, int screenWidth, int screenHeight, Font font, Font fallbackFont) {
        return ClientHooks.gatherTooltipComponents(stack, lines, image, mouseX, screenWidth, screenHeight, font != null ? font : fallbackFont);
    }

    /** {@code ForgeHooksClient.onRenderTooltipPre(stack, poseStack, x, y, screenWidth, screenHeight, components, font, fallbackFont)}. */
    public static RenderTooltipEvent.Pre onRenderTooltipPre(ItemStack stack, PoseStack poseStack, int x, int y, int screenWidth, int screenHeight,
            List<ClientTooltipComponent> components, Font font, Font fallbackFont) {
        return ClientHooks.onRenderTooltipPre(stack, Gui1192.graphics(poseStack), x, y, screenWidth, screenHeight, components,
                font != null ? font : fallbackFont, DefaultTooltipPositioner.INSTANCE);
    }

    /** {@code ForgeHooksClient.onRenderTooltipColor(stack, poseStack, x, y, font, components)}. */
    public static RenderTooltipEvent.Color onRenderTooltipColor(ItemStack stack, PoseStack poseStack, int x, int y, Font font,
            List<ClientTooltipComponent> components) {
        return ClientHooks.onRenderTooltipColor(stack, Gui1192.graphics(poseStack), x, y, font, components);
    }

    /** {@code new RenderTooltipEvent.Pre(stack, poseStack, x, y, screenWidth, screenHeight, font, components)}. */
    public static RenderTooltipEvent.Pre newPre(ItemStack stack, PoseStack poseStack, int x, int y, int screenWidth, int screenHeight, Font font,
            List<ClientTooltipComponent> components) {
        return new RenderTooltipEvent.Pre(stack, Gui1192.graphics(poseStack), x, y, screenWidth, screenHeight, font, components,
                DefaultTooltipPositioner.INSTANCE);
    }

    /** {@code new RenderTooltipEvent.Color(stack, poseStack, x, y, font, background, borderStart, borderEnd, components)}. */
    public static RenderTooltipEvent.Color newColor(ItemStack stack, PoseStack poseStack, int x, int y, Font font, int background, int borderStart,
            int borderEnd, List<ClientTooltipComponent> components) {
        return new RenderTooltipEvent.Color(stack, Gui1192.graphics(poseStack), x, y, font, background, borderStart, borderEnd, components);
    }

}

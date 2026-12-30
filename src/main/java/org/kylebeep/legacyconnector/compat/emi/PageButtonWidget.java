package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiRecipeButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.compat.nei.PageButtons;
import org.kylebeep.legacyconnector.compat.nei.PageFit;

/** A button a mod added beside a recipe of an NEI handler ({@link PageButtons}). EMI's own are on the right, these are on the left from the top. */
final class PageButtonWidget extends Widget {
    /** Where EMI has the buttons of its left column, and how far apart. */
    private static final int LEFT = -17, STEP = 14;

    private final GuiRecipeButton button;
    /** Where the frame of the handler's page starts in EMI's. */
    private final int frameX, frameY;
    private final Bounds bounds;
    private final PageFit fit;

    PageButtonWidget(GuiRecipeButton button, int place, int frameX, int frameY, PageFit fit) {
        this.fit = fit;
        this.button = button;
        this.frameX = frameX;
        this.frameY = frameY;
        this.bounds = new Bounds(LEFT, place * STEP, button.width, button.height);
    }

    @Override
    public Bounds getBounds() {
        return bounds;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        PageButtons.draw(button, graphics, bounds.x(), bounds.y(), mouseX, mouseY);
        if (bounds.contains(mouseX, mouseY)) PageButtons.drawMarks(button, graphics, 0, 0, fit, frameX, frameY);
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
        return org.kylebeep.legacyconnector.compat.nei.TipLines.components(PageButtons.tooltip(button, mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(int mouseX, int mouseY, int mouseButton) {
        if (!PageButtons.press(button)) return false;
        NEIClientUtils.playClickSound();
        return true;
    }
}

package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import net.minecraft.client.gui.GuiGraphics;
import org.kylebeep.legacyconnector.compat.nei.PageFit;

/** One of EMI's own slots, with its frame, on a page that may be shown smaller. */
final class FitSlot extends SlotWidget {
    private final PageFit fit;
    private boolean drawing;

    FitSlot(EmiIngredient stack, int x, int y, PageFit fit) {
        super(stack, x, y);
        this.fit = fit;
    }

    @Override
    public Bounds getBounds() {
        return drawing ? super.getBounds() : EmiPageFit.out(fit, super.getBounds());
    }

    @Override
    public void render(GuiGraphics draw, int mouseX, int mouseY, float delta) {
        drawing = true;
        fit.push(draw);
        try {
            super.render(draw, fit.x(mouseX), fit.y(mouseY), delta);
        } finally {
            draw.pose().popPose();
            drawing = false;
        }
    }
}

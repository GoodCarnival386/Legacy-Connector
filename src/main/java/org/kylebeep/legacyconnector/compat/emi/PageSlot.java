package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.SlotWidget;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.kylebeep.legacyconnector.compat.nei.SlotExtras;

/** A slot of a NEI page: with the texts NEI drew over it and its lines in the tooltip. */
class PageSlot extends SlotWidget {
    private final NeiBridge.Recipe page;
    private final NeiBridge.Slot slot;

    PageSlot(EmiIngredient stack, NeiBridge.Recipe page, NeiBridge.Slot slot, int x, int y) {
        super(stack, x, y);
        this.page = page;
        this.slot = slot;
    }

    /** How far the handler has moved the slot from its first place (a list that scrolls). */
    private int movedX, movedY;

    @Override
    public Bounds getBounds() {
        Bounds b = super.getBounds();
        return movedX == 0 && movedY == 0 ? b : new Bounds(b.x() + movedX, b.y() + movedY, b.width(), b.height());
    }

    @Override
    public void render(GuiGraphics draw, int mouseX, int mouseY, float delta) {
        var place = SlotExtras.places(page, List.of(slot)).get(0);
        movedX = place.x - slot.x();
        movedY = place.y - slot.y();
        super.render(draw, mouseX, mouseY, delta);
    }

    @Override
    public void drawOverlay(GuiGraphics draw, int mouseX, int mouseY, float delta) {
        super.drawOverlay(draw, mouseX, mouseY, delta);
        SlotExtras.draw(page, slot, draw, getBounds().x() + 1, getBounds().y() + 1);
    }

    @Override
    protected void addSlotTooltip(List<ClientTooltipComponent> list) {
        addLines(page, slot, list);
        super.addSlotTooltip(list);
    }

    static void addLines(NeiBridge.Recipe page, NeiBridge.Slot slot, List<ClientTooltipComponent> list) {
        for (var line : org.kylebeep.legacyconnector.core.PrivateUseColors.components(SlotExtras.tooltip(page, slot))) {
            list.add(ClientTooltipComponent.create(line.getVisualOrderText()));
        }
    }
}

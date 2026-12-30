package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.api.recipe.IFocus;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** JEI 4's {@code IRecipeLayoutDrawable} without a JEI: a recipe a mod draws on its own screen, at the place the mod sets. */
final class Emi1122Drawable extends Jei1122Host.Layout {
    private final Jei1122Host.Page page;
    private final Jei1122Host.Recipe recipe;
    private final EmiStack asked;
    private final boolean uses;
    private List<Emi1122Slot> slots;

    Emi1122Drawable(Jei1122Host.Page page, Jei1122Host.Recipe recipe, IFocus<?> focus) {
        super(page.legacy());
        this.page = page;
        this.recipe = recipe;
        this.asked = focus == null ? null : Emi1122Stacks.ofLegacy(focus.getValue());
        this.uses = focus != null && focus.getMode() == IFocus.Mode.INPUT;
    }

    private List<Emi1122Slot> slots() {
        if (slots == null) slots = Emi1122Slot.of(placed(), asked == null || asked.isEmpty() ? null : asked::isEqual, uses);
        return slots;
    }

    private Emi1122Slot at(int mouseX, int mouseY) {
        for (Emi1122Slot s : slots()) if (s.getBounds().contains(mouseX - posX, mouseY - posY) && !s.getStack().isEmpty()) return s;
        return null;
    }

    @Override
    public void drawRecipe(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int mouseX, int mouseY) {
        var gui = RenderContext.gui();
        if (gui == null) return;
        gui.pose().pushPose();
        gui.pose().translate(posX, posY, 0);
        try {
            page.draw(recipe, gui, mouseX - posX, mouseY - posY);
            for (Emi1122Slot s : slots()) s.render(gui, mouseX - posX, mouseY - posY, 0);
        } finally {
            gui.pose().popPose();
        }
    }

    @Override
    public void drawOverlays(legacyconnector.v1_12_2.net.minecraft.client.Minecraft minecraft, int mouseX, int mouseY) {
        var gui = RenderContext.gui();
        if (gui == null || !isMouseOver(mouseX, mouseY)) return;
        Emi1122Slot slot = at(mouseX, mouseY);
        List<Component> lines = slot != null ? slot.getStack().getEmiStacks().get(0).getTooltipText() : page.tooltip(recipe, mouseX - posX, mouseY - posY);
        if (!lines.isEmpty()) gui.renderComponentTooltip(Minecraft.getInstance().font, lines, mouseX, mouseY);
    }

    @Override
    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= posX && mouseY >= posY && mouseX < posX + page.getWidth() && mouseY < posY + page.getHeight();
    }

    @Override
    public Object getIngredientUnderMouse(int mouseX, int mouseY) {
        Emi1122Slot slot = at(mouseX, mouseY);
        return slot == null ? null : Emi1122Stacks.legacy(slot.getStack());
    }
}

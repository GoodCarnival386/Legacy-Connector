package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.Widget;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host;
import org.kylebeep.legacyconnector.compat.jei.Jei1122Host.Recipe;
import org.kylebeep.legacyconnector.compat.nei.PageFit;
import org.kylebeep.legacyconnector.compat.nei.PageSize;

/**
 * A recipe of a 1.12.2 JEI category as an EMI recipe: found by what its wrapper says it takes and makes, laid out by the category's own code when
 * its page is shown.
 */
final class Emi1122Recipe implements EmiRecipe {
    final Recipe recipe;
    /** The placeholder fluids it uses for more than filling a container. */
    final java.util.Set<net.minecraft.world.level.material.Fluid> usesPlain = new java.util.HashSet<>(2);
    /** Its item inputs slot by slot, for the fill button ({@link Emi1122Fill}). */
    EmiRecipe filling;
    private final EmiRecipeCategory category;
    private final ResourceLocation id;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<EmiStack> outputs = new ArrayList<>();
    private int[] page;

    Emi1122Recipe(Recipe recipe, EmiRecipeCategory category, ResourceLocation id, Jei1122Host.Parts parts) {
        this.recipe = recipe;
        this.category = category;
        this.id = id;
        for (var slot : parts.in()) {
            var in = EmiIngredient.of(Emi1122Stacks.of(slot).stream().filter(s -> !s.isEmpty()).toList());
            if (!in.isEmpty()) inputs.add(in);
        }
        // EMI's outputs are single stacks: every alternative of a slot is one, so that a lookup finds each
        for (var slot : parts.made()) for (EmiStack s : Emi1122Stacks.of(slot)) if (!s.isEmpty()) outputs.add(s);
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return expected().size(page()[0]);
    }

    @Override
    public int getDisplayHeight() {
        return expected().size(page()[1]);
    }

    /**
     * The page's {width, height}: what the category says, and as far as its slots reach. JEI 4's window left room around a page, where some put
     * slots (GregTech's list of parts, two rows below its page); EMI's ends at the page.
     */
    private int[] page() {
        if (page == null) {
            page = PageSize.withSlots(recipe.category().getWidth(), recipe.category().getHeight(),
                    recipe.category().layoutOf(recipe, null).placed().stream().map(p -> new int[] {p.x, p.y, p.kind == Jei1122Host.Kind.ITEM ? 16 : p.width(), p.kind == Jei1122Host.Kind.ITEM ? 16 : p.height()}).toList());
        }
        return page;
    }

    private PageFit expected() {
        return EmiPageFit.expected(category, page()[0], page()[1]);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        EmiStack asked = EmiSteps.askedStack();
        boolean uses = EmiSteps.askedForUses();
        // categories whose slots cycle through several recipes narrow them to what was looked up
        Object legacy = asked == null ? null : Emi1122Stacks.legacy(asked);
        var layout = recipe.category().layoutOf(recipe, legacy == null ? null : Jei1122Host.focusOf(legacy, !uses));
        var slots = Emi1122Slot.of(layout.placed(), asked == null ? null : asked::isEqual, uses);
        PageFit fit = EmiPageFit.of(widgets, page()[0], page()[1]);
        org.kylebeep.legacyconnector.compat.nei.PageSpill.show(this, org.kylebeep.legacyconnector.compat.nei.PageSpill.measure(page()[0],
                page()[1], fit, off -> recipe.category().draw(recipe, off, -10_000, -10_000)));
        widgets.add(new Page(slots, fit, new Bounds(0, 0, widgets.getWidth(), widgets.getHeight())));
        for (Emi1122Slot slot : slots) {
            widgets.add(slot.fit(fit));
            if (!slot.isInput()) slot.recipeContext(this);
        }
        if (layout.shapeless()) widgets.addTexture(EmiTexture.SHAPELESS, widgets.getWidth() - 16, 0);
    }

    /** What the category and the recipe draw themselves, under the slots; their tooltips where no filled slot is; their mouse clicks. */
    private final class Page extends Widget {
        private final List<Emi1122Slot> slots;
        private final PageFit fit;
        private final Bounds bounds;

        Page(List<Emi1122Slot> slots, PageFit fit, Bounds bounds) {
            this.slots = slots;
            this.fit = fit;
            this.bounds = bounds;
        }

        @Override
        public Bounds getBounds() {
            return bounds;
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
            fit.push(graphics);
            try {
                recipe.category().draw(recipe, graphics, fit.x(mouseX), fit.y(mouseY));
            } finally {
                graphics.pose().popPose();
            }
        }

        private boolean overSlot(int x, int y) {
            for (Emi1122Slot s : slots) if (s.getBounds().contains(x, y) && !s.getStack().isEmpty()) return true;
            return false;
        }

        @Override
        public List<ClientTooltipComponent> getTooltip(int mouseX, int mouseY) {
            if (overSlot(mouseX, mouseY)) return List.of();
            List<ClientTooltipComponent> out = new ArrayList<>();
            for (Component c : recipe.category().tooltip(recipe, fit.x(mouseX), fit.y(mouseY))) out.add(ClientTooltipComponent.create(c.getVisualOrderText()));
            return out;
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            return recipe.category().click(recipe, fit.x(mouseX), fit.y(mouseY), button);
        }
    }
}

package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.compat.jei.VanillaRecipes;

/** An anvil recipe of a 1.12.2 plugin on EMI's anvil page, whose own recipes only repair: lists of the same length show the same entry. */
final class Emi1122Anvil implements EmiRecipe {
    private final List<EmiStack> left, right, made;
    private final ResourceLocation id;

    Emi1122Anvil(VanillaRecipes.Modern recipe, ResourceLocation id) {
        this.left = Emi1122Stacks.of(recipe.first());
        this.right = Emi1122Stacks.of(recipe.second());
        this.made = Emi1122Stacks.of(recipe.made());
        this.id = id;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return VanillaEmiRecipeCategories.ANVIL_REPAIRING;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return right.isEmpty() ? List.of(EmiIngredient.of(left)) : List.of(EmiIngredient.of(left), EmiIngredient.of(right));
    }

    @Override
    public List<EmiStack> getOutputs() {
        return made;
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public int getDisplayWidth() {
        return 125;
    }

    @Override
    public int getDisplayHeight() {
        return 18;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(EmiTexture.PLUS, 27, 3);
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 75, 1);
        widgets.add(new Turning(left, 0));
        widgets.add(new Turning(right, 49));
        widgets.add(new Turning(made, 107)).recipeContext(this);
    }

    private static final class Turning extends SlotWidget {
        private final List<EmiStack> stacks;

        Turning(List<EmiStack> stacks, int x) {
            super(EmiStack.EMPTY, x, 0);
            this.stacks = stacks;
        }

        @Override
        public EmiIngredient getStack() {
            return stacks == null || stacks.isEmpty() ? EmiStack.EMPTY : stacks.get(EmiSteps.now(stacks.size()));
        }
    }
}

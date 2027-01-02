package org.kylebeep.legacyconnector.v1_18_2.jei7;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.resources.ResourceLocation;

/**
 * Added to a translated mod's recipe category of JEI 5 to 9 ({@code forward/1.18.2/mc-bridges.tsv}): the category is known by an id and a recipe class, and
 * lays its slots out from the recipe's ingredients; JEI 19 asks for a {@link RecipeType} and builds slots. A method the category declares itself wins.
 */
public interface Jei7Category extends IRecipeCategory<Object> {
    ResourceLocation getUid();

    Class<?> getRecipeClass();

    default void setIngredients(Object recipe, IIngredients7 ingredients) {
    }

    default void setRecipe(IRecipeLayout7 layout, Object recipe, IIngredients7 ingredients) {
    }

    @Override
    @SuppressWarnings("unchecked")
    default RecipeType<Object> getRecipeType() {
        return (RecipeType<Object>) Jei7.register(getUid(), getRecipeClass());
    }

    @Override
    default void setRecipe(IRecipeLayoutBuilder builder, Object recipe, IFocusGroup focuses) {
        Ingredients7 ingredients = new Ingredients7();
        setIngredients(recipe, ingredients);
        Layout7 layout = new Layout7(this, focuses);
        setRecipe(layout, recipe, ingredients);
        layout.build(builder);
    }
}

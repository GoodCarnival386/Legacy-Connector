package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.codechicken.nei.recipe.IRecipeHandler;

/** Moves a recipe's ingredients into the GUI it was looked up from (JEI's transfer button asks it, {@code compat.jei.NeiTransfer}). */
public interface IOverlayHandler {
    /** @param shift whether as many as fit are moved, not the ingredients of one craft */
    default void overlayRecipe(GuiContainer firstGui, IRecipeHandler recipe, int recipeIndex, boolean shift) {
    }

    // The methods later NEI builds (GTNH's) added, with their defaults.

    /** Moves the ingredients of up to {@code multiplier} crafts; how many it moved. */
    default int transferRecipe(GuiContainer firstGui, IRecipeHandler recipe, int recipeIndex, int multiplier) {
        return 0;
    }

    /** False: the GUI only shows the recipe, nothing is moved (the transfer button then draws its ghost items). */
    default boolean canFillCraftingGrid(GuiContainer firstGui, IRecipeHandler recipe, int recipeIndex) {
        return true;
    }

    default boolean craft(GuiContainer firstGui, IRecipeHandler recipe, int recipeIndex, int multiplier) {
        return false;
    }

    default boolean canCraft(GuiContainer firstGui, IRecipeHandler handler, int recipeIndex) {
        return false;
    }

    default boolean requireShiftForOverlayRecipe() {
        return false;
    }

    /** For each ingredient whether the GUI's slots hold it. */
    default java.util.List<legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton.ItemOverlayState> presenceOverlay(
            GuiContainer firstGui, IRecipeHandler recipe, int recipeIndex) {
        return legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils.presenceOverlay(recipe.getIngredientStacks(recipeIndex),
                legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils.mcc$takeable(firstGui));
    }
}

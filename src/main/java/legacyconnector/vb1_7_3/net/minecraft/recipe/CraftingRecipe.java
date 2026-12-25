package legacyconnector.vb1_7_3.net.minecraft.recipe;

import legacyconnector.vb1_7_3.net.minecraft.inventory.CraftingInventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;

/** Beta 1.7.3 {@code IRecipe}. One a mod puts into {@code CraftingManager.getRecipeList()} crafts at every table ({@code CustomRecipeB173}). */
public interface CraftingRecipe {
    boolean matches(CraftingInventory grid);

    ItemStack craft(CraftingInventory grid);

    int getSize();

    ItemStack getOutput();
}

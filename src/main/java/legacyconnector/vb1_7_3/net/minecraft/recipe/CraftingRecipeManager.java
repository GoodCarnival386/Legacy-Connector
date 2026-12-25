package legacyconnector.vb1_7_3.net.minecraft.recipe;

import java.util.ArrayList;
import java.util.List;

import legacyconnector.vb1_7_3.net.minecraft.inventory.CraftingInventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.vb1_7_3.RecipesB173;

/**
 * Beta 1.7.3 {@code CraftingManager}. Recipes added here become data pack recipes like {@code ModLoader.AddRecipe}'s, and {@link #craft}
 * (a mod's own crafting table) asks the modern recipe manager, which holds vanilla's and the converted ones. {@link #recipes} is the list
 * Beta had: the game's recipes Beta items take part in, sorted as Beta sorted its own, then the mods' in the order they came. It is a plain list:
 * what a mod adds to it, takes out or replaces is read when the recipe pack is made ({@code RecipesB173}).
 */
public class CraftingRecipeManager {
    public static final CraftingRecipeManager INSTANCE = new CraftingRecipeManager();
    /** Without the game's recipes until somebody asks for the list ({@link #mcc$fill}). */
    public List recipes = new ArrayList();

    protected CraftingRecipeManager() {}

    public static final CraftingRecipeManager getInstance() {
        return INSTANCE;
    }

    public void addShapedRecipe(ItemStack output, Object... inputs) {
        RecipesB173.shaped(output, inputs);
    }

    public void addShapelessRecipe(ItemStack output, Object... inputs) {
        RecipesB173.shapeless(output, inputs);
    }

    /** MCP {@code findMatchingRecipe}. */
    public ItemStack craft(CraftingInventory grid) {
        return RecipesB173.craft(grid);
    }

    public List getRecipes() {
        mcc$fill();
        return recipes;
    }

    /** Puts the game's recipes in front, once. Reading them takes a moment and few mods look, so it waits for the first one. */
    public void mcc$fill() {
        RecipesB173.fillCrafting(recipes);
    }
}

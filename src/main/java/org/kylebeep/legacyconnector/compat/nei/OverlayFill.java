package org.kylebeep.legacyconnector.compat.nei;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.codechicken.nei.api.DefaultOverlayRenderer;
import legacyconnector.v1_7_10.codechicken.nei.api.IOverlayHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton;
import legacyconnector.v1_7_10.codechicken.nei.recipe.IRecipeHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.RecipeInfo;
import legacyconnector.v1_7_10.codechicken.nei.recipe.ShapedRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * A recipe moved from the recipe viewer (JEI, EMI) into the open legacy GUI: the overlay handler a mod registered with NEI
 * ({@code API.registerGuiOverlayHandler}) for the GUI and the recipe's overlay id, or the recipe as ghost items where the mod only said where its slots
 * are ({@code API.registerGuiOverlay}). Where neither is registered there is no button, as in NEI.
 */
public final class OverlayFill {
    /** NEI's slot order of a recipe without a shape. */
    private static final int[][] SHAPELESS = {{0, 0}, {1, 0}, {0, 1}, {1, 1}, {0, 2}, {1, 2}, {2, 0}, {2, 1}, {2, 2}};

    private OverlayFill() {}

    /** A legacy recipe page: the handler that shows the recipe, its index there, and what the viewer shows ({@link NeiBridge.Recipe} or a crafting recipe). */
    public record Page(IRecipeHandler handler, int index, Object recipe) {
        public static Page of(NeiBridge.Recipe recipe) {
            return new Page(recipe.handler(), recipe.index(), recipe);
        }

        /** Where the frame of the handler's page starts in the viewer's: NEI's crafting grid began at 25, 6, the viewers' at 1, 1. */
        public int frameX() {
            return recipe instanceof NeiBridge.Recipe own ? -PageSize.x(own) : -24;
        }

        public int frameY() {
            return recipe instanceof NeiBridge.Recipe own ? -PageSize.y(own) : -5;
        }
    }

    /** What the open GUI does with a page; {@code overlay} null: its ghost items. */
    public record Fill(GuiContainer gui, Page page, IOverlayHandler overlay, DefaultOverlayRenderer ghosts) {
        /** The button that has marks for the ingredients or a tooltip of its own, null when the viewer's button says it all. */
        public GuiOverlayButton marks() {
            GuiOverlayButton button = moves() ? PageButtons.transfer(gui, page) : null;
            return PageButtons.replaced(button) || button != null && !button.canFillCraftingGrid() ? button : null;
        }

        /** Items are moved, so the mouse must hold none. */
        public boolean moves() {
            return overlay != null;
        }

        public void run(boolean maxTransfer) {
            GuiOverlayButton button = moves() ? PageButtons.transfer(gui, page) : null;
            if (PageButtons.replaced(button) && PageButtons.press(button)) return;
            if (overlay != null) overlay.overlayRecipe(gui, page.handler(), page.index(), maxTransfer);
            else GhostRecipes.show(gui, ghosts);
        }
    }

    /** What the GUI does with the page, null when nothing is registered for it. */
    public static Fill of(GuiContainer gui, Page page) {
        if (gui == null || page == null || page.handler() == null) return null;
        IOverlayHandler overlay = page.handler().getOverlayHandler(gui, page.index());
        if (overlay != null && overlay.canFillCraftingGrid(gui, page.handler(), page.index())) return new Fill(gui, page, overlay, null);
        return page.handler().getOverlayRenderer(gui, page.index()) instanceof DefaultOverlayRenderer ghosts ? new Fill(gui, page, null, ghosts) : null;
    }

    /**
     * A crafting table recipe as NEI's own crafting page showed it (overlay id {@code crafting}). {@code shown}: the items of the viewer's nine slots,
     * asked for a recipe that lists no ingredients (a special one).
     */
    public static Page crafting(GuiContainer gui, CraftingRecipe recipe, Supplier<List<List<net.minecraft.world.item.ItemStack>>> shown) {
        if (!RecipeInfo.hasOverlayHandler(gui, "crafting") && !RecipeInfo.hasDefaultOverlay(gui, "crafting")) return null;
        List<ItemStack[]> ingredients = new ArrayList<>();
        for (var ingredient : recipe.getIngredients()) ingredients.add(legacy(List.of(ingredient.getItems())));
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 0;
        if (ingredients.isEmpty()) {
            for (var slot : shown.get()) ingredients.add(legacy(slot));
            width = 3;
        }
        Object[] grid = grid(ingredients, width);
        if (grid == null) return null;
        ShapedRecipeHandler handler = new ShapedRecipeHandler();
        var result = recipe.getResultItem(net.minecraft.client.Minecraft.getInstance().level.registryAccess());
        ItemStack out = result.isEmpty() ? new ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Blocks.crafting_table) : ItemStack.mcc$wrap(result.copy());
        handler.arecipes.add(handler.new CachedShapedRecipe(3, 3, grid, out));
        return new Page(handler, 0, recipe);
    }

    private static ItemStack[] legacy(List<net.minecraft.world.item.ItemStack> stacks) {
        return stacks.stream().filter(s -> !s.isEmpty()).map(s -> ItemStack.mcc$wrap(s.copy())).toArray(ItemStack[]::new);
    }

    /** The nine cells of the grid; {@code width} 0: a recipe without a shape. Null when the recipe is larger than the grid. */
    static <T> Object[] grid(List<T[]> ingredients, int width) {
        Object[] grid = new Object[9];
        for (int i = 0; i < ingredients.size(); i++) {
            if (ingredients.get(i).length == 0) continue;
            int x = width == 0 ? i < 9 ? SHAPELESS[i][0] : 3 : i % width;
            int y = width == 0 ? i < 9 ? SHAPELESS[i][1] : 3 : i / width;
            if (x > 2 || y > 2) return null;
            grid[y * 3 + x] = ingredients.get(i);
        }
        return grid;
    }
}

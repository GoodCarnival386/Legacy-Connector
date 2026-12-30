package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.api.IOverlayHandler;
import legacyconnector.v1_7_10.codechicken.nei.api.IRecipeOverlayRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/** One recipe of a handler, and what the handler can do with it in an open GUI. */
public class RecipeHandlerRef {
    public final IRecipeHandler handler;
    public final int recipeIndex;

    protected RecipeHandlerRef(IRecipeHandler handler, int recipeIndex) {
        this.handler = handler;
        this.recipeIndex = recipeIndex;
    }

    public static RecipeHandlerRef of(IRecipeHandler handler, int recipeIndex) {
        return new RecipeHandlerRef(handler, recipeIndex);
    }

    /** The GUI behind a recipe screen, null for one without a container. */
    private static GuiContainer prepareGui(GuiContainer gui) {
        if (gui instanceof GuiRecipe recipes) gui = recipes.firstGui;
        return gui != null && gui.inventorySlots != null ? gui : null;
    }

    public IOverlayHandler getOverlayHandler(GuiContainer gui) {
        gui = prepareGui(gui);
        return gui != null && handler.hasOverlay(gui, gui.inventorySlots, recipeIndex) ? handler.getOverlayHandler(gui, recipeIndex) : null;
    }

    public boolean canFillCraftingGrid(GuiContainer gui) {
        IOverlayHandler overlay = getOverlayHandler(gui);
        return overlay != null && overlay.canFillCraftingGrid(prepareGui(gui), handler, recipeIndex);
    }

    public boolean canCraft(GuiContainer gui) {
        IOverlayHandler overlay = getOverlayHandler(gui);
        return overlay != null && overlay.canCraft(prepareGui(gui), handler, recipeIndex);
    }

    public List<GuiOverlayButton.ItemOverlayState> getPresenceOverlay(GuiContainer gui) {
        IOverlayHandler overlay = getOverlayHandler(gui);
        return overlay == null ? List.of() : overlay.presenceOverlay(prepareGui(gui), handler, recipeIndex);
    }

    /** {@code multiplier}: how many times the recipe, 0 for as often as it fits. */
    public void fillCraftingGrid(GuiContainer gui, int multiplier) {
        IOverlayHandler overlay = getOverlayHandler(gui);
        if (overlay != null) overlay.overlayRecipe(prepareGui(gui), handler, recipeIndex, multiplier != 1);
    }

    public boolean craft(GuiContainer gui, int multiplier) {
        IOverlayHandler overlay = getOverlayHandler(gui);
        gui = prepareGui(gui);
        return overlay != null && overlay.canCraft(gui, handler, recipeIndex) && overlay.craft(gui, handler, recipeIndex, multiplier);
    }

    public IRecipeOverlayRenderer getRecipeOverlayRenderer(GuiContainer gui) {
        gui = prepareGui(gui);
        return gui != null && handler.hasOverlay(gui, gui.inventorySlots, recipeIndex) ? handler.getOverlayRenderer(gui, recipeIndex) : null;
    }

    public boolean canUseOverlayRenderer(GuiContainer gui) {
        return getRecipeOverlayRenderer(gui) != null;
    }

    public void useOverlayRenderer(GuiContainer gui) {
        if (getRecipeOverlayRenderer(gui) instanceof legacyconnector.v1_7_10.codechicken.nei.api.DefaultOverlayRenderer ghosts)
            org.kylebeep.legacyconnector.compat.nei.GhostRecipes.show(prepareGui(gui), ghosts);
    }
}

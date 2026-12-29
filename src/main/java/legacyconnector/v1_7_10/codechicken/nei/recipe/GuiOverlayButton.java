package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientUtils;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.api.IOverlayHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/**
 * GTNH NEI's transfer button: moves the recipe's items into the open GUI. The recipe viewer draws its own button for it; a mod that puts another one
 * in its place ({@link GuiRecipeButton.UpdateRecipeButtonsEvent}) gets the viewer's clicks, and its marks on the ingredients are drawn.
 */
public class GuiOverlayButton extends GuiRecipeButton {
    protected static final int BUTTON_ID_SHIFT = 4;

    public final GuiContainer firstGui;
    protected final List<ItemOverlayState> itemPresenceCache = new ArrayList<>();
    protected boolean requireShiftForOverlayRecipe = true;
    protected boolean canUseOverlayRenderer;
    protected boolean canFillCraftingGrid;
    protected boolean hasOverlay;
    private boolean missing;

    public GuiOverlayButton(GuiContainer firstGui, RecipeHandlerRef handlerRef, int x, int y) {
        super(handlerRef, x, y, handlerRef.recipeIndex + BUTTON_ID_SHIFT, "+");
        this.firstGui = firstGui != null && firstGui.inventorySlots != null ? firstGui : null;
        IOverlayHandler overlay = null;
        if (this.firstGui != null) {
            overlay = handlerRef.getOverlayHandler(this.firstGui);
            canUseOverlayRenderer = handlerRef.getRecipeOverlayRenderer(this.firstGui) != null;
            canFillCraftingGrid = handlerRef.canFillCraftingGrid(this.firstGui);
            hasOverlay = canUseOverlayRenderer || overlay != null;
        }
        setRequireShiftForOverlayRecipe(overlay == null || overlay.requireShiftForOverlayRecipe());
        ingredientsOverlay();
    }

    @Override
    public List<String> handleTooltip(List<String> tip) {
        return tip;
    }

    /** The viewer names its own keys. */
    @Override
    public Map<String, String> handleHotkeys(int mouseX, int mouseY, Map<String, String> hotkeys) {
        return hotkeys;
    }

    /** NEI went back to the first GUI here; the viewer does so itself after a transfer. */
    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        if (firstGui != null) overlayRecipe(NEIClientUtils.shiftKey());
    }

    /** NEI marked what is there only on request, so only what is missing is marked. */
    @Override
    public void drawItemOverlay() {
        for (ItemOverlayState state : ingredientsOverlay()) if (!state.isPresent() || state.getClass() != ItemOverlayState.class) state.draw(ItemOverlayFormat.BACKGROUND);
    }

    protected List<ItemOverlayState> ingredientsOverlay() {
        List<PositionedStack> ingredients = handlerRef.handler.getIngredientStacks(handlerRef.recipeIndex);
        if (itemPresenceCache.size() == ingredients.size()) return itemPresenceCache;
        itemPresenceCache.clear();
        if (firstGui != null) {
            itemPresenceCache.addAll(handlerRef.getPresenceOverlay(firstGui));
            if (itemPresenceCache.isEmpty()) itemPresenceCache.addAll(presenceOverlay(ingredients));
        }
        missing = itemPresenceCache.stream().anyMatch(s -> !s.isPresent());
        updateEnabled();
        return itemPresenceCache;
    }

    protected List<ItemOverlayState> presenceOverlay(List<PositionedStack> ingredients) {
        return NEIClientUtils.presenceOverlay(ingredients, NEIClientUtils.mcc$takeable(firstGui));
    }

    @Override
    public void onPermutationsChanged() {
        itemPresenceCache.clear();
    }

    public void setRequireShiftForOverlayRecipe(boolean require) {
        requireShiftForOverlayRecipe = require;
        updateEnabled();
    }

    private void updateEnabled() {
        enabled = hasOverlay() || canFillCraftingGrid && (requireShiftForOverlayRecipe || !missing);
    }

    public void setCanUseOverlayRenderer(boolean can) {
        canUseOverlayRenderer = can;
    }

    public boolean useOverlayRenderer() {
        return canUseOverlayRenderer;
    }

    public boolean requireShiftForOverlayRecipe() {
        return requireShiftForOverlayRecipe;
    }

    public boolean canFillCraftingGrid() {
        return canFillCraftingGrid && !missing;
    }

    public boolean hasOverlay() {
        return hasOverlay;
    }

    public Recipe getRecipe() {
        return Recipe.of(handlerRef);
    }

    /** The viewer's button moves items with a plain click too, and shift asks for as many as fit, where NEI wanted shift to move any at all. */
    public void overlayRecipe(boolean shift) {
        if (canFillCraftingGrid) handlerRef.fillCraftingGrid(firstGui, shift ? 0 : 1);
        else if (hasOverlay() && useOverlayRenderer()) handlerRef.useOverlayRenderer(firstGui);
    }

    @Override
    public void lastKeyTyped(char c, int key) {
    }

    /** How the ingredients are marked. */
    public enum ItemOverlayFormat {
        BACKGROUND,
        ICON;

        public static ItemOverlayFormat from(int setting) {
            return setting == 2 ? BACKGROUND : ICON;
        }
    }

    /** An ingredient of the recipe and whether the player has it at hand. */
    public static class ItemOverlayState {
        protected PositionedStack slot;
        protected boolean isPresent;

        public ItemOverlayState(PositionedStack slot, boolean isPresent) {
            this.slot = slot;
            this.isPresent = isPresent;
        }

        public boolean isPresent() {
            return isPresent;
        }

        public PositionedStack getSlot() {
            return slot;
        }

        /** In the frame of the recipe. NEI's icons were part of its own resources; the viewers colour the slot. */
        public void draw(ItemOverlayFormat format) {
            GuiDraw.drawRect(slot.relx, slot.rely, 16, 16, isPresent ? 0x6600AA00 : 0x66FF0000);
        }
    }
}

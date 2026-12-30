package legacyconnector.v1_7_10.codechicken.nei.recipe;

import legacyconnector.v1_7_10.codechicken.nei.NEIServerUtils;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/**
 * GTNH NEI: how a handler's page and tab look. The recipe viewer takes the item of the tab from it ({@link GuiRecipeTab#handlerMap}); the sizes
 * and buttons are those of NEI's own recipe page and are only kept for the mods that read them back.
 */
public class HandlerInfo {
    public static int DEFAULT_HEIGHT = 65;
    public static int DEFAULT_WIDTH = 166;
    public static int DEFAULT_MAX_PER_PAGE = 1;

    private final String handlerName;
    private final String modName;
    private final String modId;
    private int height = DEFAULT_HEIGHT;
    private int width = DEFAULT_WIDTH;
    private int yShift;
    private int windowWidth;
    private boolean multipleWidgetsAllowed = false;
    private boolean showFavoritesButton = true;
    private boolean showOverlayButton = true;
    private boolean showBadge = false;
    private boolean allowOverflowX = true;
    private boolean allowOverflowY = false;
    private boolean recipeSpacing = false;
    private legacyconnector.v1_7_10.codechicken.nei.drawable.DrawableResource image;
    private ItemStack itemStack;

    public HandlerInfo(String handlerName, String modName, String modId, boolean requiresMod, String excludedModId) {
        this.handlerName = handlerName;
        this.modName = modName;
        this.modId = modId;
    }

    public void setHandlerDimensions(int height, int width, int maxRecipesPerPage) {
        setHandlerDimensions(width, height);
        multipleWidgetsAllowed = maxRecipesPerPage > 1;
    }

    /** The width comes first here, unlike in the method with three numbers. */
    public void setHandlerDimensions(int width, int height) {
        this.height = height;
        this.width = width;
    }

    public boolean setItem(String itemId, String nbtString) {
        if (hasImageOrItem()) return false;
        itemStack = NEIServerUtils.getModdedItem(itemId, nbtString);
        return itemStack != null;
    }

    public boolean setImage(String texture, int x, int y, int width, int height) {
        return setImage(texture, x, y, width, height, 256, 256);
    }

    public boolean setImage(String texture, int x, int y, int width, int height, int textureWidth, int textureHeight) {
        if (hasImageOrItem()) return false;
        image = new legacyconnector.v1_7_10.codechicken.nei.drawable.DrawableBuilder(texture, x, y, width, height).setTextureSize(textureWidth, textureHeight).build();
        return true;
    }

    /** The picture of the handler's tab, null for none. */
    public legacyconnector.v1_7_10.codechicken.nei.drawable.DrawableResource getImage() {
        return image;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public String getModName() {
        return modName;
    }

    public String getModId() {
        return modId;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public int getHeight() {
        return height;
    }

    public int getWidth() {
        return width;
    }

    public int getMaxRecipesPerPage() {
        return multipleWidgetsAllowed ? Integer.MAX_VALUE : 1;
    }

    public boolean hasImageOrItem() {
        return image != null || itemStack != null;
    }

    public int getYShift() {
        return yShift;
    }

    public void setYShift(int value) {
        yShift = value;
    }

    public int getWindowWidth() {
        return windowWidth;
    }

    public void setWindowWidth(int value) {
        windowWidth = value;
    }

    public void setUseCustomScroll(boolean value) {
    }

    public boolean isMultipleWidgetsAllowed() {
        return multipleWidgetsAllowed;
    }

    public void setMultipleWidgetsAllowed(boolean value) {
        multipleWidgetsAllowed = value;
    }

    public boolean getShowFavoritesButton() {
        return showFavoritesButton;
    }

    public void setShowFavoritesButton(boolean value) {
        showFavoritesButton = value;
    }

    public boolean getShowOverlayButton() {
        return showOverlayButton;
    }

    public void setShowOverlayButton(boolean value) {
        showOverlayButton = value;
    }

    public boolean getShowBadge() {
        return showBadge;
    }

    public void setShowBadge(boolean value) {
        showBadge = value;
    }

    public boolean isAllowOverflowX() {
        return allowOverflowX;
    }

    public void setAllowOverflowX(boolean value) {
        allowOverflowX = value;
    }

    public boolean isAllowOverflowY() {
        return allowOverflowY;
    }

    public void setAllowOverflowY(boolean value) {
        allowOverflowY = value;
    }

    public boolean isRecipeSpacing() {
        return recipeSpacing;
    }

    public void setRecipeSpacing(boolean value) {
        recipeSpacing = value;
    }

    public static class Builder {
        private final HandlerInfo info;

        public Builder(String handlerName, String modName, String modId) {
            info = new HandlerInfo(handlerName, modName, modId, true, null);
            info.multipleWidgetsAllowed = true;
        }

        public Builder(Class<? extends IRecipeHandler> handlerClass, String modName, String modId) {
            this(handlerClass.getName(), modName, modId);
        }

        public Builder setDisplayStack(String itemId, String nbtString) {
            return setDisplayStack(NEIServerUtils.getModdedItem(itemId, nbtString));
        }

        public Builder setDisplayStack(ItemStack stack) {
            info.itemStack = stack;
            info.image = null;
            return this;
        }

        public Builder setDisplayImage(legacyconnector.v1_7_10.codechicken.nei.drawable.DrawableResource image) {
            info.image = image;
            info.itemStack = null;
            return this;
        }

        /** The viewer's tab shows an item: the picture is not drawn, the handler's machine takes its place. */
        public Builder setDisplayImage(ResourceLocation location, int x, int y, int width, int height) {
            return setDisplayImage(location, x, y, width, height, 256, 256);
        }

        public Builder setDisplayImage(ResourceLocation location, int x, int y, int width, int height, int textureWidth, int textureHeight) {
            return setDisplayImage(new legacyconnector.v1_7_10.codechicken.nei.drawable.DrawableBuilder(location, x, y, width, height).setTextureSize(textureWidth, textureHeight).build());
        }

        public Builder setUseCustomScroll(boolean value) {
            return this;
        }

        public Builder setShiftY(int value) {
            info.yShift = value;
            return this;
        }

        public Builder setWidth(int value) {
            info.width = value;
            return this;
        }

        public Builder setHeight(int value) {
            info.height = value;
            return this;
        }

        public Builder setMaxRecipesPerPage(int value) {
            info.multipleWidgetsAllowed = value > 1;
            return this;
        }

        public Builder setWindowWidth(int value) {
            info.windowWidth = value;
            return this;
        }

        public Builder setMultipleWidgetsAllowed(boolean value) {
            info.setMultipleWidgetsAllowed(value);
            return this;
        }

        public Builder setShowFavoritesButton(boolean value) {
            info.setShowFavoritesButton(value);
            return this;
        }

        public Builder setShowOverlayButton(boolean value) {
            info.setShowOverlayButton(value);
            return this;
        }

        public Builder setShowBadge(boolean value) {
            info.setShowBadge(value);
            return this;
        }

        public Builder setAllowOverflowX(boolean value) {
            info.setAllowOverflowX(value);
            return this;
        }

        public Builder setAllowOverflowY(boolean value) {
            info.setAllowOverflowY(value);
            return this;
        }

        public Builder setRecipeSpacing(boolean value) {
            info.setRecipeSpacing(value);
            return this;
        }

        public HandlerInfo build() {
            return info;
        }
    }
}

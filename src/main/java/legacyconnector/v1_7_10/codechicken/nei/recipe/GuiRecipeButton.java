package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.nei.GuiNEIButton;
import legacyconnector.v1_7_10.codechicken.nei.drawable.Drawable;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Cancelable;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraftforge.client.event.GuiScreenEvent;

/** A small button beside a recipe. Mods add theirs through {@link UpdateRecipeButtonsEvent}; the recipe viewer shows them next to its own. */
public abstract class GuiRecipeButton extends GuiNEIButton {
    public static final int BUTTON_WIDTH = 12;
    public static final int BUTTON_HEIGHT = 12;

    public final RecipeHandlerRef handlerRef;

    protected GuiRecipeButton(RecipeHandlerRef handlerRef, int x, int y, int id, String text) {
        super(id, x, y, BUTTON_WIDTH, BUTTON_HEIGHT, text);
        this.handlerRef = handlerRef;
    }

    /** What to draw instead of the text, null for the text. */
    protected Drawable getIcon(boolean hover) {
        return null;
    }

    @Override
    protected void drawContent(Minecraft mc, int mouseX, int mouseY, boolean hover) {
        Drawable icon = getIcon(hover);
        if (icon == null) super.drawContent(mc, mouseX, mouseY, hover);
        else icon.draw(xPosition + (width - icon.getWidth()) / 2, yPosition + (height - icon.getHeight()) / 2);
    }

    public abstract List<String> handleTooltip(List<String> tip);

    /** Adds what the button does with which key to {@code hotkeys} (key name to text). */
    public abstract Map<String, String> handleHotkeys(int mouseX, int mouseY, Map<String, String> hotkeys);

    public abstract void lastKeyTyped(char c, int key);

    public boolean onHotkeyPressed() {
        return false;
    }

    /** Drawn over the recipe while the mouse is on the button. */
    public abstract void drawItemOverlay();

    public void update() {
    }

    public void onPermutationsChanged() {
    }

    public boolean mouseScrolled(int scroll) {
        return false;
    }

    public Rectangle4i bounds() {
        return new Rectangle4i(xPosition, yPosition, width, height);
    }

    public boolean contains(int x, int y) {
        return bounds().contains(x, y);
    }

    /** The buttons of a recipe, when its page is made. */
    public static class UpdateRecipeButtonsEvent extends GuiScreenEvent {
        public List<GuiRecipeButton> buttonList;
        public RecipeHandlerRef handlerRef;
        public int width;
        public int height;

        public UpdateRecipeButtonsEvent(GuiRecipe gui, RecipeHandlerRef handlerRef, int width, int height, List<GuiRecipeButton> buttons) {
            super(gui);
            this.handlerRef = handlerRef;
            this.width = width;
            this.height = height;
            this.buttonList = new ArrayList<>(buttons);
        }

        /** Cancelled, its own list is used and no other button made. */
        @Cancelable
        public static class Pre extends UpdateRecipeButtonsEvent {
            public HandlerInfo handlerInfo;

            public Pre(GuiRecipe gui, RecipeHandlerRef handlerRef, int width, int height, HandlerInfo handlerInfo) {
                super(gui, handlerRef, width, height, new ArrayList<>());
                this.handlerInfo = handlerInfo;
            }
        }

        public static class Post extends UpdateRecipeButtonsEvent {
            public Post(GuiRecipe gui, RecipeHandlerRef handlerRef, int width, int height, List<GuiRecipeButton> buttons) {
                super(gui, handlerRef, width, height, buttons);
            }
        }
    }
}

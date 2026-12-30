package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.codechicken.nei.drawable.Drawable;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiButton;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** A button of any size with the look of the game's own. */
public class GuiNEIButton extends GuiButton {
    protected static final ResourceLocation guiTex = new ResourceLocation("textures/gui/widgets.png");

    public GuiNEIButton(int id, int x, int y, int width, int height, String text) {
        super(id, x, y, width, height, text);
    }

    protected Drawable getBackground(int mouseX, int mouseY, boolean hover) {
        int state = getHoverState(hover);
        return Drawable.of(width, height, (x, y, w, h) -> mcc$drawBackground(state, x, y, w, h));
    }

    @Override
    public void drawButton(Minecraft mc, int mouseX, int mouseY) {
        if (!visible) return;
        boolean hover = mouseX >= xPosition && mouseY >= yPosition && mouseX < xPosition + width && mouseY < yPosition + height;
        legacyconnector.v1_7_10.org.lwjgl.opengl.GL11.glColor4f(1, 1, 1, 1);
        getBackground(mouseX, mouseY, hover).draw(xPosition, yPosition, width, height);
        mouseDragged(mc, mouseX, mouseY);
        drawContent(mc, mouseX, mouseY, hover);
    }

    /** The colours of the game's buttons: NEI took them from its resource pack settings. */
    protected int getTextColour(boolean hover) {
        return !enabled ? 0xA0A0A0 : hover ? 0xFFFFA0 : 0xE0E0E0;
    }

    protected void drawContent(Minecraft mc, int mouseX, int mouseY, boolean hover) {
        drawCenteredString(mc.fontRenderer, displayString, xPosition + width / 2, yPosition + (height - 8) / 2, getTextColour(hover));
    }
}

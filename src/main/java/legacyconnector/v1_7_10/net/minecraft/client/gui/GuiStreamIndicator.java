package legacyconnector.v1_7_10.net.minecraft.client.gui;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's pulsing signs of a running Twitch broadcast at the right edge: the viewer count, whether it is paused and whether the microphone is on.
 * {@link Minecraft#getTwitchStream} says whether one runs; the modern game has none, so they show only when a mod gives the game a stream.
 */
public class GuiStreamIndicator {
    private static final ResourceLocation locationStreamIndicator = new ResourceLocation("textures/gui/stream_indicator.png");
    private final Minecraft mc;
    /** The pulse, 0 to 1. */
    private float field_152443_c = 1.0F;
    private int field_152444_d = 1;

    public GuiStreamIndicator(Minecraft mc) {
        this.mc = mc;
    }

    /** Draws the signs left of {@code x}, from {@code y} down. */
    public void render(int x, int y) {
        var stream = mc.getTwitchStream();
        if (stream == null || !stream.func_152934_n()) return;
        GL11.glEnable(GL11.GL_BLEND);
        int viewers = stream.func_152920_A();
        if (viewers > 0) {
            String text = "" + viewers;
            int width = mc.fontRenderer.getStringWidth(text);
            int left = x - width - 1, top = y + 20 - 1, bottom = y + 20 + mc.fontRenderer.FONT_HEIGHT - 1;
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            Tessellator t = Tessellator.mcc$get$instance();
            GL11.glColor4f(0.0F, 0.0F, 0.0F, (0.65F + 0.35000002F * field_152443_c) / 2.0F);
            t.startDrawingQuads();
            t.addVertex(left, bottom, 0.0D);
            t.addVertex(x, bottom, 0.0D);
            t.addVertex(x, top, 0.0D);
            t.addVertex(left, top, 0.0D);
            t.draw();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            mc.fontRenderer.drawString(text, x - width, y + 20, 0xFFFFFF);
        }
        mcc$sign(x, y, stream.isPaused() ? 16 : 0, 0);
        mcc$sign(x, y, stream.func_152929_G() ? 48 : 32, 17);
    }

    private void mcc$sign(int x, int y, int v, int left) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.65F + 0.35000002F * field_152443_c);
        mc.getTextureManager().bindTexture(locationStreamIndicator);
        float v0 = v * 0.015625F, v1 = (v + 16) * 0.015625F;
        Tessellator t = Tessellator.mcc$get$instance();
        t.startDrawingQuads();
        t.addVertexWithUV(x - 16 - left, y + 16, 150.0D, 0.0D, v1);
        t.addVertexWithUV(x - left, y + 16, 150.0D, 1.0D, v1);
        t.addVertexWithUV(x - left, y, 150.0D, 1.0D, v0);
        t.addVertexWithUV(x - 16 - left, y, 150.0D, 0.0D, v0);
        t.draw();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** One tick of the pulse. */
    public void func_152439_a() {
        var stream = mc.getTwitchStream();
        if (stream == null || !stream.func_152934_n()) {
            field_152443_c = 1.0F;
            field_152444_d = 1;
            return;
        }
        field_152443_c += 0.025F * field_152444_d;
        if (field_152443_c < 0.0F) {
            field_152444_d *= -1;
            field_152443_c = 0.0F;
        } else if (field_152443_c > 1.0F) {
            field_152444_d *= -1;
            field_152443_c = 1.0F;
        }
    }
}

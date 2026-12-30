package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The colour a rectangle of the old {@code Gui} class ends up with. 1.7.10 and 1.12.2 gave drawRect a colour of its own and drew a textured rectangle
 * in the current colour alone when GL_TEXTURE_2D was off; both switched the texture on again after drawRect and drawGradientRect.
 */
class GuiRectangleColourTest {
    /** Notes each rectangle with the shader colour it is really drawn with: the one set when the batch is flushed. */
    private static final class Recorder extends GuiGraphics {
        private List<Integer> waiting;
        List<String> drawn;
        private boolean closing;

        private Recorder() {
            super(null, null);
        }

        /** Without the game's constructor, which asks a running client for its sprites. */
        static Recorder make() throws ReflectiveOperationException {
            var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            unsafe.setAccessible(true);
            Recorder made = (Recorder) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(Recorder.class);
            var pose = GuiGraphics.class.getDeclaredField("pose");
            pose.setAccessible(true);
            pose.set(made, new PoseStack());
            made.waiting = new ArrayList<>();
            made.drawn = new ArrayList<>();
            return made;
        }

        @Override
        public void fill(int x1, int y1, int x2, int y2, int color) {
            waiting.add(color);
        }

        @Override
        public void fill(RenderType type, int x1, int y1, int x2, int y2, int color) {
            waiting.add(color);
        }

        @Override
        public void fillGradient(RenderType type, int x1, int y1, int x2, int y2, int from, int to, int z) {
            waiting.add(from);
        }

        @Override
        public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
            drawn.add("texture");
        }

        @Override
        public void setColor(float red, float green, float blue, float alpha) {
            if (!closing) RenderSystem.setShaderColor(red, green, blue, alpha);
        }

        @Override
        public void flush() {
            float[] c = RenderSystem.getShaderColor();
            for (int color : waiting) {
                int alpha = Math.round((color >>> 24) * c[3]), red = Math.round((color >> 16 & 255) * c[0]);
                drawn.add("alpha " + alpha + " red " + red);
            }
            waiting.clear();
        }
    }

    private static final class Gui1122 extends legacyconnector.v1_12_2.net.minecraft.client.gui.Gui {
        void gradient(int color) {
            drawGradientRect(0, 0, 10, 10, color, color);
        }
    }

    private static final class Gui1710 extends legacyconnector.v1_7_10.net.minecraft.client.gui.Gui {
        void gradient(int color) {
            drawGradientRect(0, 0, 10, 10, color, color);
        }
    }

    private Object threadBefore;
    private Recorder gui;

    private static java.lang.reflect.Field renderThread() throws ReflectiveOperationException {
        var field = RenderSystem.class.getDeclaredField("renderThread");
        field.setAccessible(true);
        return field;
    }

    @BeforeEach
    void openAScreen() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
        threadBefore = renderThread().get(null);
        renderThread().set(null, Thread.currentThread());
        gui = Recorder.make();
        RenderContext.beginGui(gui);
    }

    @AfterEach
    void closeIt() throws ReflectiveOperationException {
        if (gui != null) {
            RenderContext.color(1, 1, 1, 1);
            RenderContext.setTexture2d(true);
            gui.closing = true;
        }
        renderThread().set(null, threadBefore); // on the render thread the end of a screen talks to the graphics driver
        if (gui != null) RenderContext.end();
    }

    @Test
    void aFlatRectangleHasTheCurrentColourOnce1710() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 0.2F);
        RenderContext.mcc$fill(gui, 0, 0, 10, 10, RenderContext.argb()); // drawTexturedModalRect with the texture off, after its call to the driver
        gui.flush();
        assertEquals(List.of("alpha 51 red 255"), gui.drawn);
        assertArrayEquals(new float[] {1, 1, 1, 0.2F}, RenderSystem.getShaderColor(), "the mod's colour stays set");
    }

    @Test
    void aFlatRectangleHasTheCurrentColourOnce1122() {
        GlStateManager.disableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 0.2F);
        new Gui1122().drawTexturedModalRect(0, 0, 0, 0, 10, 10);
        new Gui1122().drawTexturedModalRect(0.5F, 0.5F, 0, 0, 10, 10);
        gui.flush();
        assertEquals(List.of("alpha 51 red 255", "alpha 51 red 255"), gui.drawn);
    }

    @Test
    void aColourLeftBehindDoesNotReachDrawRect1122() {
        GlStateManager.color(0.5F, 1.0F, 1.0F, 0.5F);
        legacyconnector.v1_12_2.net.minecraft.client.gui.Gui.drawRect(0, 0, 10, 10, 0x80FF0000);
        new Gui1122().gradient(0x80FF0000);
        gui.flush();
        assertEquals(List.of("alpha 128 red 255", "alpha 128 red 255"), gui.drawn);
    }

    @Test
    void theTextureIsOnAgainAfterwards() {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        legacyconnector.v1_7_10.net.minecraft.client.gui.Gui.drawRect(0, 0, 10, 10, -1);
        assertTrue(RenderContext.texture2dEnabled(), "1.7.10 drawRect");
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        new Gui1710().gradient(-1);
        assertTrue(RenderContext.texture2dEnabled(), "1.7.10 drawGradientRect");
        GlStateManager.disableTexture2D();
        legacyconnector.v1_12_2.net.minecraft.client.gui.Gui.drawRect(0, 0, 10, 10, -1);
        assertTrue(RenderContext.texture2dEnabled(), "1.12.2 drawRect");
        GlStateManager.disableTexture2D();
        new Gui1122().gradient(-1);
        assertTrue(RenderContext.texture2dEnabled(), "1.12.2 drawGradientRect");
    }
}

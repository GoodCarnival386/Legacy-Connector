package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** What {@code glPopAttrib} brings back (the list of the glPushAttrib reference page of OpenGL 2.1). */
class AttribStack1710Test {
    private static final int PIXEL_MODE = 0x20, ENABLE = 0x2000;

    @AfterEach
    void reset() {
        PixelTransfer.reset();
        RenderContext.immediate().cancel();
    }

    @Test
    void thePixelTransferComesBack() {
        int[] names = {GL11.GL_RED_SCALE, GL11.GL_ALPHA_BIAS, GL11.GL_DEPTH_SCALE, GL11.GL_INDEX_SHIFT, GL11.GL_INDEX_OFFSET, GL11.GL_MAP_COLOR, GL11.GL_MAP_STENCIL};
        GL11.glPixelTransferf(GL11.GL_GREEN_BIAS, 0.5F);
        RenderContext.pushAttrib(PIXEL_MODE);
        float[] was = new float[names.length];
        for (int i = 0; i < names.length; i++) {
            was[i] = PixelTransfer.get(names[i]);
            GL11.glPixelTransferf(names[i], 3);
        }
        GL11.glPixelTransferf(GL11.GL_GREEN_BIAS, 0);
        RenderContext.popAttrib();
        for (int i = 0; i < names.length; i++) assertEquals(was[i], PixelTransfer.get(names[i]), "name " + names[i]);
        assertEquals(0.5F, PixelTransfer.get(GL11.GL_GREEN_BIAS));

        PixelTransfer.reset();
        RenderContext.pushAttrib(PIXEL_MODE);
        GL11.glPixelTransferf(GL11.GL_RED_SCALE, 2);
        RenderContext.popAttrib();
        assertFalse(PixelTransfer.active(), "uploads after the pop are untouched");

        RenderContext.pushAttrib(ENABLE);
        GL11.glPixelTransferf(GL11.GL_RED_SCALE, 2);
        RenderContext.popAttrib();
        assertEquals(2, PixelTransfer.get(GL11.GL_RED_SCALE), "not saved by another bit");
    }
}

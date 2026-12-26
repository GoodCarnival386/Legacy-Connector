package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

/** A renderer that saves GL_LIGHTING, GL_ALPHA_TEST or GL_FOG with glIsEnabled or glGetBoolean and restores it must not leave it off. */
class FixedFunctionQueries1710Test {
    private static void remembers(int cap, Consumer<Boolean> track) {
        try {
            for (boolean on : new boolean[] {false, true}) {
                track.accept(on);
                assertEquals(on, GL11.glIsEnabled(cap), "glIsEnabled " + cap);
                assertEquals(on, GL11.glGetBoolean(cap), "glGetBoolean " + cap);
                assertEquals(on ? 1 : 0, GL11.glGetInteger(cap), "glGetInteger " + cap);
                assertEquals(on ? 1F : 0F, GL11.glGetFloat(cap), "glGetFloat " + cap);
                assertEquals(on ? 1D : 0D, GL11.glGetDouble(cap), "glGetDouble " + cap);
                var ints = java.nio.IntBuffer.allocate(16);
                GL11.glGetInteger(cap, ints);
                assertEquals(on ? 1 : 0, ints.get(0), "glGetInteger into a buffer " + cap);
            }
        } finally {
            track.accept(true); // on is what a frame starts with
        }
    }

    @Test
    void theTrackedStateAnswers() {
        remembers(GL11.GL_LIGHTING, RenderContext::setLighting);
        remembers(GL11.GL_ALPHA_TEST, RenderContext::setAlphaTest);
        remembers(GL11.GL_FOG, RenderContext::setFog);
        remembers(GL11.GL_TEXTURE_2D, RenderContext::setUnitTexture2d);
    }

    @Test
    void theAlphaFunctionComesBackAfterARenderersOwn() {
        try {
            RenderContext.setAlphaFunc(516, 0.1F);
            int func = GL11.glGetInteger(3009);
            float ref = GL11.glGetFloat(3010);
            assertEquals(516F, GL11.glGetFloat(3009));
            RenderContext.setAlphaFunc(519, 0.0F);
            assertEquals(519, GL11.glGetInteger(3009));
            RenderContext.setAlphaFunc(func, ref);
            assertEquals(516, GL11.glGetInteger(3009));
            assertEquals(0.1F, GL11.glGetFloat(3010));
        } finally {
            RenderContext.setAlphaFunc(516, 0.1F);
        }
    }

    @Test
    void shadeModelRescalingAndFogAnswer() {
        try {
            assertEquals(0x1D01, GL11.glGetInteger(2900));
            RenderContext.setShadeModel(0x1D00);
            assertEquals(0x1D00, GL11.glGetInteger(2900));
            RenderContext.setRescaleNormal(true);
            org.junit.jupiter.api.Assertions.assertTrue(GL11.glIsEnabled(32826));
            // a test thread is no render thread, as one that builds chunks: GL's defaults, no exception
            assertEquals(0F, GL11.glGetFloat(2915));
            assertEquals(1F, GL11.glGetFloat(2916));
            assertEquals(0x2601, GL11.glGetInteger(2917));
            GL11.glGetFloat(2918, java.nio.FloatBuffer.allocate(16));
        } finally {
            RenderContext.setShadeModel(0x1D01);
            RenderContext.setRescaleNormal(false);
        }
    }

    @Test
    void blendAndDepthStateAnswerInsideAFrame() {
        RenderContext.beginWorld(new com.mojang.blaze3d.vertex.PoseStack(), type -> null, 0, 0, RenderContext.KIND_WORLD);
        try {
            assertEquals(false, GL11.glIsEnabled(3042));
            assertEquals(true, GL11.glGetBoolean(2929));
            RenderContext.setBlend(true);
            RenderContext.setDepthFunc(514);
            RenderContext.setDepthWrite(false);
            assertEquals(true, GL11.glIsEnabled(3042));
            assertEquals(514, GL11.glGetInteger(2932));
            assertEquals(false, GL11.glGetBoolean(2930));
        } finally {
            RenderContext.end();
        }
    }
}

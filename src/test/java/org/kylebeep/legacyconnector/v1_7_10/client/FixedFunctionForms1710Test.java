package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import legacyconnector.v1_7_10.org.lwjgl.opengl.ARBMultitexture;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL13;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The forms of the fixed-function calls that did nothing: other numbers of components, other number types, and reading the state back. */
class FixedFunctionForms1710Test {
    @AfterEach
    void stop() {
        RenderContext.immediate().cancel();
        ClientArrays.enable(ClientArrays.VERTEX_ARRAY, false);
        ClientArrays.enable(ClientArrays.TEXTURE_COORD_ARRAY, false);
    }

    private static void corner(double u, double v, Runnable coordinates) {
        RenderContext.immediate().begin(GL11.GL_QUADS);
        GL11.glTexCoord2f(9, 9);
        coordinates.run();
        GL11.glVertex4i(2, 4, 6, 2);
        double[] corner = RenderContext.immediate().mcc$vertices().get(0);
        assertArrayEquals(new double[] {1, 2, 3, u, v}, java.util.Arrays.copyOf(corner, 5), 1e-6);
        RenderContext.immediate().cancel();
    }

    @Test
    void textureCoordinatesOfOneThreeAndFourComponents() {
        corner(0.5, 0, () -> GL11.glTexCoord1f(0.5F));
        corner(0.5, 0, () -> GL11.glTexCoord1d(0.5));
        corner(0.5, 0.25, () -> GL11.glTexCoord3f(0.5F, 0.25F, 7));
        corner(0.5, 0.25, () -> GL11.glTexCoord3d(0.5, 0.25, 7));
        corner(0.25, 0.125, () -> GL11.glTexCoord4f(0.5F, 0.25F, 7, 2));
        corner(0.25, 0.125, () -> GL11.glTexCoord4d(0.5, 0.25, 7, 2));
        corner(0.25, 0.125, () -> GL13.glMultiTexCoord4f(GL13.GL_TEXTURE0, 0.5F, 0.25F, 7, 2));
        corner(0.5, 0.25, () -> ARBMultitexture.glMultiTexCoord3dARB(GL13.GL_TEXTURE0, 0.5, 0.25, 7));
        corner(9, 9, () -> GL13.glMultiTexCoord2f(GL13.GL_TEXTURE1, 240, 0)); // the lightmap's, not the texture's
    }

    /** A trapezoid with the top edge half as wide: with q = 1 below and 2 above, the picture's middle row lies a third of the way up, as in a view of a floor. */
    @Test
    void aQPerCornerIsDividedBetweenTheCornersToo() {
        RenderContext.immediate().begin(GL11.GL_QUADS);
        GL11.glTexCoord4d(0, 0, 0, 1);
        GL11.glVertex2d(0, 0);
        GL11.glTexCoord4d(1, 0, 0, 1);
        GL11.glVertex2d(4, 0);
        GL11.glTexCoord4d(2, 2, 0, 2);
        GL11.glVertex2d(3, 3);
        GL11.glTexCoord4d(0, 2, 0, 2);
        GL11.glVertex2d(1, 3);
        var v = RenderContext.immediate().mcc$vertices();
        double[] third = RenderContext.divided(v.get(0), v.get(1), v.get(2), v.get(3), 0.5, 1 / 3.0);
        assertArrayEquals(new double[] {2, 1, 0, 0.5, 0.5}, java.util.Arrays.copyOf(third, 5), 1e-6);
        double[] corner = RenderContext.divided(v.get(0), v.get(1), v.get(2), v.get(3), 1, 1);
        assertArrayEquals(new double[] {3, 3, 0, 1, 1}, java.util.Arrays.copyOf(corner, 5), 1e-6);
        assertEquals(v.get(2)[5], corner[5], "the colour is kept");
    }

    @Test
    void theStipplePatternIsReadBackAndSavedByItsAttribute() {
        var pattern = java.nio.ByteBuffer.allocate(128);
        for (int i = 0; i < 128; i++) pattern.put(i, (byte) (i * 7));
        var out = java.nio.ByteBuffer.allocate(128);
        RenderContext.pushAttrib(0x10); // GL_POLYGON_STIPPLE_BIT
        GL11.glPolygonStipple(pattern);
        GL11.glGetPolygonStipple(out);
        assertEquals(pattern, out);
        RenderContext.popAttrib();
        GL11.glGetPolygonStipple(out);
        assertEquals(-1, out.getInt(64), "every pixel, as GL starts");
    }

    @Test
    void drawsUnderAnotherPatternOrSecondaryColourAreNotTheSame() {
        float[][] none = new float[6][4];
        int[] rows = new int[32];
        var plain = new LegacyFixedFunction.Clip(none, 0);
        var red = new LegacyFixedFunction.Clip(none, 0, new float[] {1, 0, 0}, null);
        assertEquals(red, new LegacyFixedFunction.Clip(none, 0, new float[] {1, 0, 0}, null));
        org.junit.jupiter.api.Assertions.assertNotEquals(plain, red);
        org.junit.jupiter.api.Assertions.assertNotEquals(plain, new LegacyFixedFunction.Clip(none, 0, null, rows));
    }

    @Test
    void anArrayElementIsOneCorner() {
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, GL11.GL_FLOAT, 0, FloatBuffer.wrap(new float[] {0, 0, 0, 1, 2, 3}));
        ClientArrays.enable(ClientArrays.VERTEX_ARRAY, true);
        RenderContext.immediate().begin(GL11.GL_QUADS);
        GL11.glArrayElement(1);
        assertEquals(1, RenderContext.immediate().mcc$vertices().size());
        assertArrayEquals(new double[] {1, 2, 3}, java.util.Arrays.copyOf(RenderContext.immediate().mcc$vertices().get(0), 3), 0);
    }

    @Test
    void textureGenerationIsReadBack() {
        GL11.glTexGen(GL11.GL_S, GL11.GL_OBJECT_PLANE, DoubleBuffer.wrap(new double[] {1, 2, 3, 4}));
        GL11.glTexGend(GL11.GL_S, GL11.GL_TEXTURE_GEN_MODE, GL11.GL_OBJECT_LINEAR);
        try {
            assertEquals(GL11.GL_OBJECT_LINEAR, GL11.glGetTexGeni(GL11.GL_S, GL11.GL_TEXTURE_GEN_MODE));
            FloatBuffer out = FloatBuffer.allocate(5).position(1);
            GL11.glGetTexGen(GL11.GL_S, GL11.GL_OBJECT_PLANE, out);
            assertArrayEquals(new float[] {0, 1, 2, 3, 4}, out.array());
            assertEquals(1, out.position());
        } finally {
            GL11.glTexGen(GL11.GL_S, GL11.GL_OBJECT_PLANE, IntBuffer.wrap(new int[] {1, 0, 0, 0}));
            GL11.glTexGeni(GL11.GL_S, GL11.GL_TEXTURE_GEN_MODE, GL11.GL_EYE_LINEAR);
        }
    }

    @Test
    void materialsAndTheTextureEnvironmentAnswer() {
        IntBuffer colour = IntBuffer.allocate(4);
        GL11.glMaterial(GL11.GL_FRONT, GL11.GL_EMISSION, FloatBuffer.wrap(new float[] {1, 0, 0, 1}));
        try {
            GL11.glGetMaterial(GL11.GL_FRONT, GL11.GL_EMISSION, colour);
            assertArrayEquals(new int[] {Integer.MAX_VALUE, 0, 0, Integer.MAX_VALUE}, colour.array());
        } finally {
            GL11.glMaterial(GL11.GL_FRONT, GL11.GL_EMISSION, FloatBuffer.wrap(new float[] {0, 0, 0, 1}));
        }
        assertEquals(GL11.GL_MODULATE, GL11.glGetTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE), "what GL starts with");
    }
}

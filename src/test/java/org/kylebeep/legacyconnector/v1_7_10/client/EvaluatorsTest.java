package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.FloatBuffer;
import java.util.List;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Curves and surfaces from control points. */
class EvaluatorsTest {
    @AfterEach
    void stop() {
        RenderContext.immediate().cancel();
        for (int cap : new int[] {GL11.GL_MAP1_VERTEX_3, GL11.GL_MAP1_TEXTURE_COORD_1, GL11.GL_MAP2_VERTEX_3, GL11.GL_AUTO_NORMAL}) Evaluators.enable(cap, false);
    }

    private static double[] position(double[] corner) {
        return java.util.Arrays.copyOf(corner, 3);
    }

    @Test
    void aCurveOfThreePoints() {
        GL11.glMap1f(GL11.GL_MAP1_VERTEX_3, 0, 2, 3, 3, FloatBuffer.wrap(new float[] {0, 0, 0, 1, 2, 0, 2, 0, 0}));
        Evaluators.enable(GL11.GL_MAP1_VERTEX_3, true);
        GL11.glMap1f(GL11.GL_MAP1_TEXTURE_COORD_1, 0, 2, 1, 2, FloatBuffer.wrap(new float[] {0, 1}));
        Evaluators.enable(GL11.GL_MAP1_TEXTURE_COORD_1, true);
        RenderContext.immediate().begin(GL11.GL_LINE_STRIP);
        GL11.glTexCoord2f(5, 5);
        GL11.glEvalCoord1f(0);
        GL11.glEvalCoord1f(1);
        GL11.glEvalCoord1f(2);
        GL11.glVertex3f(9, 9, 9);
        List<double[]> v = RenderContext.immediate().mcc$vertices();
        assertArrayEquals(new double[] {0, 0, 0}, position(v.get(0)), 1e-6);
        assertArrayEquals(new double[] {1, 1, 0}, position(v.get(1)), 1e-6);
        assertArrayEquals(new double[] {2, 0, 0}, position(v.get(2)), 1e-6);
        assertEquals(0.5, v.get(1)[3], 1e-6);
        assertEquals(5, v.get(3)[3], "the current texture coordinate stays");
    }

    @Test
    void aFlatSurfaceAndItsNormal() {
        // u along x, v along y: the blocks of u lie six values apart, those of v three
        GL11.glMap2f(GL11.GL_MAP2_VERTEX_3, 0, 1, 6, 2, 0, 1, 3, 2, FloatBuffer.wrap(new float[] {0, 0, 1, 0, 4, 1, 2, 0, 1, 2, 4, 1}));
        Evaluators.enable(GL11.GL_MAP2_VERTEX_3, true);
        Evaluators.enable(GL11.GL_AUTO_NORMAL, true);
        GL11.glMapGrid2f(2, 0, 1, 4, 0, 1);
        RenderContext.immediate().begin(GL11.GL_POINTS);
        GL11.glEvalPoint2(1, 1);
        double[] corner = RenderContext.immediate().mcc$vertices().get(0);
        assertArrayEquals(new double[] {1, 1, 1}, position(corner), 1e-6);
        assertEquals(0x1000000 | 127 << 16, (int) corner[9], "facing z");
        float[] order = new float[2];
        GL11.glGetMap(GL11.GL_MAP2_VERTEX_3, GL11.GL_ORDER, FloatBuffer.wrap(order));
        assertArrayEquals(new float[] {2, 2}, order);
    }

    @Test
    void withoutAVertexMapNothingHappens() {
        RenderContext.immediate().begin(GL11.GL_POINTS);
        GL11.glEvalCoord1f(0.5F);
        assertEquals(0, RenderContext.immediate().mcc$vertices().size());
    }
}

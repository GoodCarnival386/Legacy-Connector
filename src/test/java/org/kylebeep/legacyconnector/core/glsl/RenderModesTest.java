package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.joml.Matrix4f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

/** What GL's feedback and selection modes write for a face drawn in a screen of 100 x 100 units shown on 200 x 200 pixels. */
class RenderModesTest {
    private static final Matrix4f SCREEN = new Matrix4f().ortho(0, 100, 0, 100, -1, 1);

    @AfterEach
    void draw() {
        RenderModes.renderMode(GL11.GL_RENDER);
    }

    private static void face(float x0, float y0, float x1, float y1, int culled) {
        try (ByteBufferBuilder memory = new ByteBufferBuilder(256)) {
            BufferBuilder b = new BufferBuilder(memory, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            b.addVertex(x0, y0, 0).setColor(255, 0, 0, 255);
            b.addVertex(x1, y0, 0).setColor(255, 0, 0, 255);
            b.addVertex(x1, y1, 0).setColor(255, 0, 0, 255);
            b.addVertex(x0, y1, 0).setColor(255, 0, 0, 255);
            try (MeshData mesh = b.buildOrThrow()) {
                RenderModes.take(mesh, SCREEN, new int[] {0, 0, 200, 200}, new float[] {0, 1}, culled, false, new float[] {1, 1, 1, 1});
            }
        }
    }

    @Test
    void feedbackWritesTheCornersInTheWindow() {
        float[] out = new float[32];
        RenderModes.feedbackBuffer(GL11.GL_2D, FloatBuffer.wrap(out));
        RenderModes.renderMode(GL11.GL_FEEDBACK);
        face(10, 20, 30, 40, 0);
        assertEquals(10, RenderModes.renderMode(GL11.GL_RENDER));
        assertArrayEquals(new float[] {GL11.GL_POLYGON_TOKEN, 4, 20, 40, 60, 40, 60, 80, 20, 80}, java.util.Arrays.copyOf(out, 10), 1e-3F);
    }

    @Test
    void whatLiesOutsideTheViewIsCutOffAndABackFaceIsCulled() {
        float[] out = new float[64];
        RenderModes.feedbackBuffer(GL11.GL_2D, FloatBuffer.wrap(out));
        RenderModes.renderMode(GL11.GL_FEEDBACK);
        face(-50, 20, 30, 40, 0);
        assertEquals(10, RenderModes.renderMode(GL11.GL_FEEDBACK));
        float least = 1000;
        for (int i = 2; i < 10; i += 2) least = Math.min(least, out[i]);
        assertEquals(0, least, 1e-3F);
        face(200, 20, 300, 40, 0);
        assertEquals(0, RenderModes.renderMode(GL11.GL_FEEDBACK));
        face(30, 20, 10, 40, GL11.GL_BACK);
        assertEquals(0, RenderModes.renderMode(GL11.GL_FEEDBACK));
        face(10, 20, 30, 40, GL11.GL_BACK);
        assertEquals(10, RenderModes.renderMode(GL11.GL_RENDER));
    }

    @Test
    void aBufferThatIsTooSmallIsToldWithMinusOne() {
        RenderModes.feedbackBuffer(GL11.GL_3D_COLOR, FloatBuffer.allocate(5));
        RenderModes.renderMode(GL11.GL_FEEDBACK);
        face(10, 20, 30, 40, 0);
        assertEquals(-1, RenderModes.renderMode(GL11.GL_RENDER));
    }

    @Test
    void selectionNamesWhatWasHit() {
        int[] out = new int[16];
        RenderModes.selectBuffer(IntBuffer.wrap(out));
        RenderModes.renderMode(GL11.GL_SELECT);
        RenderModes.initNames();
        RenderModes.pushName(7);
        face(10, 20, 30, 40, 0);
        RenderModes.loadName(8);
        face(200, 20, 300, 40, 0);
        RenderModes.pushName(9);
        face(10, 20, 30, 40, 0);
        assertEquals(2, RenderModes.renderMode(GL11.GL_RENDER));
        assertEquals(1, out[0]);
        assertEquals(out[1], out[2]);
        assertEquals(0.5, (out[1] & 0xFFFFFFFFL) / 4294967295.0, 1e-6);
        assertEquals(7, out[3]);
        assertArrayEquals(new int[] {8, 9}, java.util.Arrays.copyOfRange(out, 7, 9));
        assertEquals(2, out[4]);
    }
}

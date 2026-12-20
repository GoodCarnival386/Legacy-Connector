package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/**
 * GL 1.x immediate mode from a 1.16 mod's raw calls ({@code GL11.glBegin}, {@code glVertex*}, {@code glColor*}, {@code glTexCoord*}, {@code glNormal*},
 * {@code glEnd}). The core profile has none of these: LWJGL aborted the JVM at the first {@code glBegin}. The vertices are collected with GL's
 * current colour, texture coordinate and normal at each {@code glVertex}, as GL took them, and {@code glEnd} draws them as client arrays
 * ({@link ClientArrays1165}: the legacy render state set up around the draw, else the fixed-function program configured from GL's state).
 *
 * <p>GL's current colour is the layer's shader colour outside {@code glBegin}/{@code glEnd} ({@code glColor} there sets it, as before); inside, a
 * {@code glColor} sets the colour of the vertices that follow. The vertices carry their colour, so the draw runs with a white shader colour, and the
 * colour set last is the current colour afterwards, as in GL. A display list being compiled records the batch instead ({@link DisplayLists1165}).
 * Render thread only.
 */
public final class Immediate1165 {
    private Immediate1165() {}

    /** Floats per vertex: position 3, colour 4, texture 2, normal 3. */
    static final int FLOATS = 12;
    static final int STRIDE = FLOATS * 4;

    private static boolean inside;
    private static int mode;
    private static float[] data = new float[FLOATS * 64];
    private static int count;
    private static boolean textured, normals, colored;
    /** GL's current colour inside the batch (set from the shader colour at glBegin), texture coordinate and normal. */
    private static final float[] color = new float[4];
    private static float s, t;
    private static float nx, ny = 0, nz = 1;

    /** Whether a {@code glBegin} is open. */
    public static boolean inside() {
        return inside;
    }

    public static void glBegin(int glMode) {
        inside = true;
        mode = glMode;
        count = 0;
        textured = normals = colored = false;
        float[] c = RenderSystem.getShaderColor();
        System.arraycopy(c, 0, color, 0, 4);
    }

    /** A {@code glColor} inside {@code glBegin}: the colour of the vertices that follow; false outside (the caller sets the shader colour). */
    public static boolean color(float r, float g, float b, float a) {
        if (!inside) return false;
        color[0] = r;
        color[1] = g;
        color[2] = b;
        color[3] = a;
        colored = true;
        return true;
    }

    public static void glTexCoord2f(float u, float v) {
        s = u;
        t = v;
        if (inside) textured = true;
    }

    public static void glTexCoord2d(double u, double v) {
        glTexCoord2f((float) u, (float) v);
    }

    public static void glNormal3f(float x, float y, float z) {
        nx = x;
        ny = y;
        nz = z;
        if (inside) normals = true;
    }

    public static void glVertex3f(float x, float y, float z) {
        if (!inside) return; // GL ignores a vertex outside glBegin/glEnd
        if ((count + 1) * FLOATS > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
        int o = count * FLOATS;
        data[o] = x;
        data[o + 1] = y;
        data[o + 2] = z;
        System.arraycopy(color, 0, data, o + 3, 4);
        data[o + 7] = s;
        data[o + 8] = t;
        data[o + 9] = nx;
        data[o + 10] = ny;
        data[o + 11] = nz;
        count++;
    }

    public static void glVertex3d(double x, double y, double z) {
        glVertex3f((float) x, (float) y, (float) z);
    }

    public static void glVertex2f(float x, float y) {
        glVertex3f(x, y, 0.0F);
    }

    public static void glVertex2d(double x, double y) {
        glVertex3f((float) x, (float) y, 0.0F);
    }

    public static void glVertex2i(int x, int y) {
        glVertex3f(x, y, 0.0F);
    }

    public static void glVertex3i(int x, int y, int z) {
        glVertex3f(x, y, z);
    }

    /** A finished batch: its mode, vertices and which attributes it set. */
    record Batch(int mode, float[] vertices, int count, boolean textured, boolean normals, float[] colorAfter, boolean colored) {}

    public static void glEnd() {
        if (!inside) return;
        inside = false;
        Batch batch = new Batch(mode, java.util.Arrays.copyOf(data, count * FLOATS), count, textured, normals, color.clone(), colored);
        if (DisplayLists1165.record(batch)) return;
        draw(batch);
    }

    /** Draws a batch as client arrays (also a display list's batch when the list is called). */
    static void draw(Batch b) {
        if (b.count > 0) {
            ByteBuffer buf = MemoryUtil.memAlloc(b.count * STRIDE);
            ClientArrays1165.Pointer[] saved = ClientArrays1165.save();
            float[] shaderColor = RenderSystem.getShaderColor().clone();
            try {
                buf.asFloatBuffer().put(b.vertices, 0, b.count * FLOATS);
                long address = MemoryUtil.memAddress(buf);
                ClientArrays1165.clientArrays(address, STRIDE, b.textured, b.normals);
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F); // the vertices carry the colour
                ClientArrays1165.drawArrays(b.mode, 0, b.count);
            } finally {
                RenderSystem.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
                ClientArrays1165.restore(saved);
                MemoryUtil.memFree(buf);
            }
        }
        // the colour set last in the batch stays GL's current colour
        if (b.colored) RenderSystem.setShaderColor(b.colorAfter[0], b.colorAfter[1], b.colorAfter[2], b.colorAfter[3]);
    }
}

package org.kylebeep.legacyconnector.core.glsl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

/**
 * {@code glRenderMode} of OpenGL 1.x (GL 2.1 sections 5.2 and 5.3): in GL_FEEDBACK and GL_SELECT nothing is drawn. Feedback writes what would have been
 * drawn, cut by the view and in window coordinates, to the caller's buffer (a mod measures a mob that way: it draws it once and takes the outermost
 * coordinates); selection writes the names of what lies in the view. The core profile has neither, so every mesh on its way to the driver is taken
 * here while one is on, the host's own as well as a mod's. Render thread only.
 */
public final class RenderModes {
    /** The view volume in clip space: -w to w for each of x, y and z. */
    private static final float[][] VIEW = {{1, 0, 0, 1}, {-1, 0, 0, 1}, {0, 1, 0, 1}, {0, -1, 0, 1}, {0, 0, 1, 1}, {0, 0, -1, 1}};

    private static int mode = GL11.GL_RENDER;
    private static FloatBuffer feedback;
    private static int feedbackType, written;
    private static boolean overflow;

    private static IntBuffer selection;
    private static final int[] NAMES = new int[64]; // GL_MAX_NAME_STACK_DEPTH's least value
    private static int depth, hits;
    private static boolean hit;
    private static float nearest, farthest;

    private RenderModes() {}

    /** Whether drawing is taken instead of drawn: no kept copy may be drawn then, it would go past {@link #take}. */
    public static boolean collecting() {
        return mode != GL11.GL_RENDER;
    }

    public static int mode() {
        return mode;
    }

    public static void feedbackBuffer(int type, FloatBuffer buffer) {
        if (mode == GL11.GL_FEEDBACK) return;
        feedbackType = type;
        feedback = buffer.slice();
    }

    public static void selectBuffer(IntBuffer buffer) {
        if (mode != GL11.GL_SELECT) selection = buffer.slice();
    }

    /**
     * Changes the mode. The caller has drawn what was waiting before the call. Answers what the mode that ends gave: the values written (feedback), the
     * hits (selection), -1 when the buffer was too small, 0 for drawing.
     */
    public static int renderMode(int next) {
        if (next != GL11.GL_RENDER && next != GL11.GL_FEEDBACK && next != GL11.GL_SELECT) return 0;
        if (next == GL11.GL_FEEDBACK && feedback == null || next == GL11.GL_SELECT && selection == null) return 0; // GL_INVALID_OPERATION
        int result = 0;
        if (mode == GL11.GL_FEEDBACK) {
            result = overflow ? -1 : written;
        } else if (mode == GL11.GL_SELECT) {
            endHit();
            result = overflow ? -1 : hits;
        }
        mode = next;
        written = hits = depth = 0;
        overflow = hit = false;
        return result;
    }

    // ------------------------------------------------------------------ names

    public static void initNames() {
        if (mode != GL11.GL_SELECT) return;
        endHit();
        depth = 0;
    }

    public static void pushName(int name) {
        if (mode != GL11.GL_SELECT) return;
        endHit();
        if (depth < NAMES.length) NAMES[depth++] = name;
    }

    public static void popName() {
        if (mode != GL11.GL_SELECT) return;
        endHit();
        if (depth > 0) depth--;
    }

    public static void loadName(int name) {
        if (mode != GL11.GL_SELECT) return;
        endHit();
        if (depth > 0) NAMES[depth - 1] = name;
    }

    public static int nameDepth() {
        return depth;
    }

    /** The record of what was hit under the names until now: their number, the least and the greatest depth over the whole range of an integer, the names. */
    private static void endHit() {
        if (!hit) return;
        hit = false;
        hits++;
        select(depth);
        select((int) (long) (nearest * 4294967295.0));
        select((int) (long) (farthest * 4294967295.0));
        for (int i = 0; i < depth; i++) select(NAMES[i]);
    }

    private static void select(int value) {
        if (written < selection.capacity()) selection.put(written++, value);
        else overflow = true;
    }

    private static void hitAt(float z) {
        z = Math.max(0, Math.min(1, z));
        nearest = hit ? Math.min(nearest, z) : z;
        farthest = hit ? Math.max(farthest, z) : z;
        hit = true;
    }

    // ------------------------------------------------------------------ feedback

    private static void value(float value) {
        if (written < feedback.capacity()) feedback.put(written++, value);
        else overflow = true;
    }

    public static void passThrough(float token) {
        if (mode != GL11.GL_FEEDBACK) return;
        value(GL11.GL_PASS_THROUGH_TOKEN);
        value(token);
    }

    /** A drawing at the raster position (GL_BITMAP_TOKEN, GL_DRAW_PIXEL_TOKEN, GL_COPY_PIXEL_TOKEN); answers whether it was taken. */
    public static boolean raster(int token, float x, float y, float z, float w, float[] colour) {
        if (mode == GL11.GL_RENDER) return false;
        if (mode == GL11.GL_SELECT) {
            hitAt(z);
        } else {
            value(token);
            corner(x, y, z, w, colour, new float[] {0, 0, 0, 1});
        }
        return true;
    }

    private static void corner(float x, float y, float z, float w, float[] colour, float[] tex) {
        value(x);
        value(y);
        if (feedbackType == GL11.GL_2D) return;
        value(z);
        if (feedbackType == GL11.GL_4D_COLOR_TEXTURE) value(w);
        if (feedbackType == GL11.GL_3D) return;
        for (int i = 0; i < 4; i++) value(colour[i]);
        if (feedbackType == GL11.GL_3D_COLOR) return;
        for (int i = 0; i < 4; i++) value(tex[i]);
    }

    // ------------------------------------------------------------------ meshes

    /** While a mode other than drawing is on: takes the mesh (closed then) with the matrices, the viewport and the culling of its draw. */
    public static boolean take(MeshData mesh) {
        if (mode == GL11.GL_RENDER || !RenderSystem.isOnRenderThread()) return false;
        try {
            int[] viewport = new int[4];
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            float[] range = new float[2];
            GL11.glGetFloatv(GL11.GL_DEPTH_RANGE, range);
            int culled = GL11.glIsEnabled(GL11.GL_CULL_FACE) ? GL11.glGetInteger(GL11.GL_CULL_FACE_MODE) : 0;
            boolean clockwise = GL11.glGetInteger(GL11.GL_FRONT_FACE) == GL11.GL_CW;
            take(mesh, new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()), viewport, range, culled, clockwise,
                    RenderSystem.getShaderColor());
        } finally {
            mesh.close();
        }
        return true;
    }

    static void take(MeshData mesh, Matrix4f toClip, int[] viewport, float[] range, int culled, boolean clockwise, float[] modulator) {
        MeshData.DrawState state = mesh.drawState();
        VertexFormat format = state.format();
        if (!format.contains(VertexFormatElement.POSITION)) return;
        VertexFormat.Mode kind = state.mode();
        boolean wide = kind == VertexFormat.Mode.LINES || kind == VertexFormat.Mode.LINE_STRIP;
        boolean lines = wide || kind == VertexFormat.Mode.DEBUG_LINES || kind == VertexFormat.Mode.DEBUG_LINE_STRIP;
        int[] order = wide ? wideLines(kind, state.vertexCount()) : ClipMesh.primitives(mesh, kind);
        if (order == null) return;
        int corners = lines ? 2 : kind == VertexFormat.Mode.QUADS && mesh.indexBuffer() == null ? 4 : 3;
        ClipMesh.Layout layout = ClipMesh.Layout.of(format);
        int colourAt = -1, texAt = -1, k = 0;
        for (VertexFormatElement e : layout.elements()) {
            if (e == VertexFormatElement.COLOR) colourAt = k;
            if (e == VertexFormatElement.UV0) texAt = k;
            k += e.count();
        }
        long base = MemoryUtil.memAddress(mesh.vertexBuffer());
        int stride = format.getVertexSize();
        float[][] poly = new float[corners + VIEW.length][layout.floats()], spare = new float[corners + VIEW.length][layout.floats()];
        float[][] window = new float[corners + VIEW.length][4];
        for (int p = 0; p + corners <= order.length; p += corners) {
            for (int c = 0; c < corners; c++) layout.read(base + (long) order[p + c] * stride, poly[c]);
            int n = lines ? ClipMesh.clipSegment(poly, VIEW, VIEW.length, toClip) : ClipMesh.clipPolygon(poly, corners, VIEW, VIEW.length, toClip, spare);
            int m = 0;
            for (int i = 0; i < n; i++) {
                float[] at = window(poly[i], toClip, viewport, range, window[m]);
                if (at == null || m > 0 && !lines && same(at, window[m - 1])) continue; // a triangle drawn as a face of four corners
                if (m != i) System.arraycopy(poly[i], 0, poly[m], 0, poly[i].length);
                m++;
            }
            if (!lines && m > 1 && same(window[0], window[m - 1])) m--;
            if (m < (lines ? 2 : 3)) continue;
            if (!lines && culled != 0) {
                float area = 0;
                for (int i = 0; i < m; i++) {
                    float[] a = window[i], b = window[(i + 1) % m];
                    area += a[0] * b[1] - b[0] * a[1];
                }
                boolean front = area > 0 != clockwise;
                if (culled == GL11.GL_FRONT_AND_BACK || (culled == GL11.GL_FRONT) == front) continue;
            }
            if (mode == GL11.GL_SELECT) {
                for (int i = 0; i < m; i++) hitAt(window[i][2]);
                continue;
            }
            value(lines ? GL11.GL_LINE_TOKEN : GL11.GL_POLYGON_TOKEN);
            if (!lines) value(m);
            for (int i = 0; i < m; i++) {
                float[] colour = new float[4], tex = {0, 0, 0, 1};
                for (int c = 0; c < 4; c++) colour[c] = (colourAt < 0 ? 1 : poly[i][colourAt + c] / 255F) * modulator[c];
                if (texAt >= 0) {
                    tex[0] = poly[i][texAt];
                    tex[1] = poly[i][texAt + 1];
                }
                corner(window[i][0], window[i][1], window[i][2], window[i][3], colour, tex);
            }
        }
    }

    /** Lines the line shader widens: every corner is there twice, a pair of corners to a line. */
    private static int[] wideLines(VertexFormat.Mode kind, int count) {
        int points = count / 2;
        int lines = kind == VertexFormat.Mode.LINES ? points / 2 : Math.max(0, points - 1);
        int step = kind == VertexFormat.Mode.LINES ? 4 : 2;
        int[] out = new int[lines * 2];
        for (int i = 0; i < lines; i++) {
            out[i * 2] = i * step;
            out[i * 2 + 1] = i * step + 2;
        }
        return out;
    }

    private static boolean same(float[] a, float[] b) {
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }

    /** Window coordinates (and the clip w) of a position; null behind the eye. */
    static float[] window(float[] v, Matrix4f toClip, int[] viewport, float[] range, float[] out) {
        float w = toClip.m03() * v[0] + toClip.m13() * v[1] + toClip.m23() * v[2] + toClip.m33();
        if (!(w > 0)) return null;
        float x = (toClip.m00() * v[0] + toClip.m10() * v[1] + toClip.m20() * v[2] + toClip.m30()) / w;
        float y = (toClip.m01() * v[0] + toClip.m11() * v[1] + toClip.m21() * v[2] + toClip.m31()) / w;
        float z = (toClip.m02() * v[0] + toClip.m12() * v[1] + toClip.m22() * v[2] + toClip.m32()) / w;
        out[0] = viewport[0] + (x + 1) * 0.5F * viewport[2];
        out[1] = viewport[1] + (y + 1) * 0.5F * viewport[3];
        out[2] = range[0] + (z + 1) * 0.5F * (range[1] - range[0]);
        out[3] = w;
        return out;
    }
}

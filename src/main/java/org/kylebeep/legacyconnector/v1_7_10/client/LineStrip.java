package org.kylebeep.legacyconnector.v1_7_10.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * A line as the rectangle GL rasterised for it: facing the camera, {@code glLineWidth} window pixels wide at each end, whatever the model-view scales.
 * Textured lines in the world (the line pipeline knows a colour only, while GL drew a line like any other primitive, with the bound texture along
 * it) and every line of a screen, where a mod's block or model is often drawn many times enlarged: also of an item icon there, which is drawn without
 * the screen at hand (the line pipeline's own width and its shift towards the camera smeared the wire frame of a machine's ball over the whole ball).
 */
final class LineStrip {
    /** Nearer to the eye than this a line is cut off, as the near plane did (0.05 in the old game). */
    private static final float NEAR = 0.05F;

    /**
     * The width where the mod set none. GL began with 1, but the old game set 2 for the outline of the block aimed at and never put it back
     * ({@code RenderGlobal.drawSelectionBox}), so 2 is what its lines were drawn with in play.
     */
    static final float LEFT_BY_THE_GAME = 2.0F;

    private final Matrix4f modelView, projection, inverse;
    private final float width;
    private final int windowWidth, windowHeight;

    /** {@code width}: pixels, 0 where the mod set none ({@link #LEFT_BY_THE_GAME}). */
    LineStrip(Matrix4f modelView, Matrix4f projection, float width, int windowWidth, int windowHeight) {
        this.modelView = modelView;
        this.projection = projection;
        this.inverse = modelView.invert(new Matrix4f());
        this.width = width <= 0.0F ? LEFT_BY_THE_GAME : width;
        this.windowWidth = windowWidth;
        this.windowHeight = windowHeight;
    }

    /** The camera of the running draw, or null where a line is not drawn as it is (a chunk being built) or the line pipeline draws it. */
    static LineStrip current(RenderContext.State st) {
        return !st.texture2d && !inScreen(st) ? null : camera(st);
    }

    /** Whether this is drawn in a screen or on the HUD: with the screen at hand, or as an item icon there (an item's frame under a flat projection). */
    static boolean inScreen(RenderContext.State st) {
        if (RenderContext.gui(st) != null) return true;
        return !st.itemBrightness.isEmpty() && st.capture == null && flat(st.projection != null ? st.projection
                : com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread() ? com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix() : null);
    }

    /** A projection without perspective: a screen's. */
    static boolean flat(Matrix4f projection) {
        return projection != null && !SlotLight.perspective(projection);
    }

    /** The camera of the running draw, or null where there is none. */
    static LineStrip camera(RenderContext.State st) {
        if (st.capture != null) return null;
        Matrix4f modelView = new Matrix4f(), projection = new Matrix4f();
        if (!RenderContext.legacyViewMatrices(modelView, projection) || Math.abs(modelView.determinant()) < 1.0E-20F) return null;
        var game = net.minecraft.client.Minecraft.getInstance();
        var window = game == null ? null : game.getWindow(); // (no game in a unit test)
        return new LineStrip(modelView, projection, st.lineWidth, window == null ? 854 : Math.max(1, window.getWidth()),
                window == null ? 480 : Math.max(1, window.getHeight()));
    }

    /** Whether a line is drawn as such a rectangle: always in a screen, in the world only with a texture along it. */
    static boolean drawn(boolean gui, double[] a, double[] b) {
        return gui || textured(a, b);
    }

    /** Whether the texture runs along this line; one coordinate for both ends is a colour only (mostly a mod that gave none). */
    static boolean textured(double[] a, double[] b) {
        return a[3] != b[3] || a[4] != b[4];
    }

    /** The four corners (a's two, then b's two, going round), or null for a line that cannot be seen. */
    double[][] corners(double[] a, double[] b) {
        Vector4f ea = eye(a), eb = eye(b);
        float wa = w(ea), wb = w(eb);
        if (wa < NEAR && wb < NEAR || projection.m00() == 0.0F || projection.m11() == 0.0F) return null;
        if (wa < NEAR) {
            a = between(a, b, (NEAR - wa) / (wb - wa));
            ea = eye(a);
            wa = NEAR;
        } else if (wb < NEAR) {
            b = between(b, a, (NEAR - wb) / (wa - wb));
            eb = eye(b);
            wb = NEAR;
        }
        Vector4f ca = projection.transform(new Vector4f(ea)), cb = projection.transform(new Vector4f(eb));
        // the direction in window pixels; the strip is widened across it
        float dx = (cb.x / wb - ca.x / wa) * windowWidth, dy = (cb.y / wb - ca.y / wa) * windowHeight;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 1.0E-6F) return null; // seen end on
        float px = -dy / length * width, py = dx / length * width;
        Vector3f sa = side(px, py, wa), sb = side(px, py, wb);
        return new double[][] {moved(a, sa, 1), moved(a, sa, -1), moved(b, sb, -1), moved(b, sb, 1)};
    }

    /**
     * The parts of a line that GL's stipple drew ({@code glLineStipple}): a fragment counter {@code counter[0]} runs along the line, one per window
     * pixel of its longer axis, and a fragment is drawn when bit {@code counter / factor % 16} of the pattern is set. The parts are cut at window
     * distances and put back on the segment with its perspective. {@code out} gets the two ends of every part.
     */
    void stipple(double[] a, double[] b, int factor, int pattern, int[] counter, java.util.function.BiConsumer<double[], double[]> out) {
        Vector4f ea = eye(a), eb = eye(b);
        float wa = w(ea), wb = w(eb);
        if (wa < NEAR && wb < NEAR) return;
        if (wa < NEAR) {
            a = between(a, b, (NEAR - wa) / (wb - wa));
            ea = eye(a);
            wa = NEAR;
        } else if (wb < NEAR) {
            b = between(b, a, (NEAR - wb) / (wa - wb));
            eb = eye(b);
            wb = NEAR;
        }
        Vector4f ca = projection.transform(new Vector4f(ea)), cb = projection.transform(new Vector4f(eb));
        float dx = (cb.x / wb - ca.x / wa) * windowWidth * 0.5F, dy = (cb.y / wb - ca.y / wa) * windowHeight * 0.5F;
        float length = Math.max(Math.abs(dx), Math.abs(dy));
        if (!(length < MAX_STIPPLED)) { // longer than any window: most of it is outside, and its dots could not be told apart
            out.accept(a, b);
            return;
        }
        int n = Math.round(length), from = counter[0];
        counter[0] = from + n;
        for (int i = 0; i < n; ) {
            int run = i;
            boolean on = (pattern >> ((from + i) / factor & 15) & 1) != 0;
            while (i < n && ((pattern >> ((from + i) / factor & 15) & 1) != 0) == on) i++;
            if (on) out.accept(run == 0 ? a : along(a, b, (float) run / n, wa, wb), i == n ? b : along(a, b, (float) i / n, wa, wb));
        }
    }

    private static final float MAX_STIPPLED = 16384.0F;

    /** The vertex a window share {@code t} of the way from {@code a} to {@code b}; its colour is the nearer end's. */
    private static double[] along(double[] a, double[] b, float t, float wa, float wb) {
        float u = t * wa / ((1.0F - t) * wb + t * wa);
        return u < 0.5F ? between(a, b, u) : between(b, a, 1.0F - u);
    }

    private Vector4f eye(double[] v) {
        return modelView.transform(new Vector4f((float) v[0], (float) v[1], (float) v[2], 1.0F));
    }

    private float w(Vector4f eye) {
        return projection.m03() * eye.x + projection.m13() * eye.y + projection.m23() * eye.z + projection.m33() * eye.w;
    }

    /** Half the width in model units at depth {@code w}: a window pixel spans 2w / (P00 * width) of the eye's space across. */
    private Vector3f side(float px, float py, float w) {
        return inverse.transformDirection(new Vector3f(px * w / (projection.m00() * windowWidth), py * w / (projection.m11() * windowHeight), 0.0F));
    }

    private static double[] moved(double[] v, Vector3f by, int sign) {
        double[] c = v.clone();
        c[0] += sign * by.x;
        c[1] += sign * by.y;
        c[2] += sign * by.z;
        return c;
    }

    /** The vertex a part {@code t} of the way from {@code a} to {@code b}, with a's colour and light. */
    private static double[] between(double[] a, double[] b, float t) {
        double[] c = a.clone();
        for (int i = 0; i < 5; i++) c[i] = a[i] + (b[i] - a[i]) * t;
        return c;
    }
}

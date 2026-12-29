package org.kylebeep.legacyconnector.v1_7_10.client;

import org.lwjgl.opengl.GL11;

/**
 * GL 1.x's evaluators (GL 2.1 section 5.1): {@code glMap1}, {@code glMap2} give the control points of a Bezier curve or surface for vertices, colours,
 * normals and texture coordinates, {@code glEvalCoord} draws a corner at a place on it, {@code glMapGrid} and {@code glEvalMesh} a whole net of them.
 */
public final class Evaluators {
    /** The order of the targets from GL_MAP1_COLOR_4 on: colour, index, normal, texture with 1 to 4 components, vertex with 3 and 4. */
    private static final int COLOUR = 0, INDEX = 1, NORMAL = 2, TEXTURE = 3, VERTEX3 = 7, VERTEX4 = 8;
    private static final int[] SIZE = {4, 1, 3, 1, 2, 3, 4, 3, 4};
    private static final float[][] INITIAL = {{1, 1, 1, 1}, {1}, {0, 0, 1}, {0}, {0, 0}, {0, 0, 0}, {0, 0, 0, 1}, {0, 0, 0}, {0, 0, 0, 1}};

    /** Control points one after another, u before v; {@code to} is where the domain ends. */
    private static final class Map {
        double u1, u2 = 1, v1, v2 = 1;
        int uOrder = 1, vOrder = 1;
        double[] points;
        boolean on;

        Map(int kind) {
            points = new double[SIZE[kind]];
            for (int i = 0; i < points.length; i++) points[i] = INITIAL[kind][i];
        }
    }

    private static final Map[] ONE = new Map[9], TWO = new Map[9];
    private static boolean autoNormal;
    private static double gridU1, gridU2 = 1, grid2U1, grid2U2 = 1, gridV1, gridV2 = 1;
    private static int gridN = 1, gridNu = 1, gridNv = 1;

    static {
        for (int i = 0; i < 9; i++) {
            ONE[i] = new Map(i);
            TWO[i] = new Map(i);
        }
    }

    private Evaluators() {}

    /** The switches (bit i the i-th map of one direction, bit 9 + i of two, bit 18 the automatic normal) and the grids: what GL_EVAL_BIT saves. The control points are never saved. */
    record Saved(int on, int n, int nu, int nv, double u1, double u2, double u21, double u22, double v1, double v2) {}

    private static final Saved START = saved();
    private static boolean touched;

    /** For {@code glPushAttrib}; one shared object until a mod uses an evaluator. */
    static Saved modes() {
        return touched ? saved() : START;
    }

    private static Saved saved() {
        int on = autoNormal ? 1 << 18 : 0;
        for (int i = 0; i < 9; i++) on |= (ONE[i].on ? 1 << i : 0) | (TWO[i].on ? 1 << 9 + i : 0);
        return new Saved(on, gridN, gridNu, gridNv, gridU1, gridU2, grid2U1, grid2U2, gridV1, gridV2);
    }

    /** {@code glPopAttrib}: the switches (GL_ENABLE_BIT too), and with {@code grids} the grids. */
    static void restore(Saved was, boolean grids) {
        if (!touched) return;
        autoNormal = (was.on >> 18 & 1) != 0;
        for (int i = 0; i < 9; i++) {
            ONE[i].on = (was.on >> i & 1) != 0;
            TWO[i].on = (was.on >> 9 + i & 1) != 0;
        }
        if (!grids) return;
        grid1(was.n, was.u1, was.u2);
        grid2(was.nu, was.u21, was.u22, was.nv, was.v1, was.v2);
    }

    private static Map map(int target) {
        if (target >= GL11.GL_MAP1_COLOR_4 && target < GL11.GL_MAP1_COLOR_4 + 9) return ONE[target - GL11.GL_MAP1_COLOR_4];
        if (target >= GL11.GL_MAP2_COLOR_4 && target < GL11.GL_MAP2_COLOR_4 + 9) return TWO[target - GL11.GL_MAP2_COLOR_4];
        return null;
    }

    /** Whether {@code cap} of glEnable belongs to the evaluators. */
    public static boolean owns(int cap) {
        return cap == GL11.GL_AUTO_NORMAL || map(cap) != null;
    }

    public static void enable(int cap, boolean on) {
        touched |= on;
        if (cap == GL11.GL_AUTO_NORMAL) autoNormal = on;
        else map(cap).on = on;
    }

    public static boolean enabled(int cap) {
        return cap == GL11.GL_AUTO_NORMAL ? autoNormal : map(cap).on;
    }

    /** How many values a control point of the target has; 0 for an unknown target. */
    public static int size(int target) {
        return map(target) == null ? 0 : SIZE[target - (target >= GL11.GL_MAP2_COLOR_4 ? GL11.GL_MAP2_COLOR_4 : GL11.GL_MAP1_COLOR_4)];
    }

    public static void map1(int target, double u1, double u2, int stride, int order, java.util.function.IntToDoubleFunction points) {
        define(target, u1, u2, stride, order, 0, 1, 0, 1, points);
    }

    public static void map2(int target, double u1, double u2, int uStride, int uOrder, double v1, double v2, int vStride, int vOrder,
            java.util.function.IntToDoubleFunction points) {
        if (v1 != v2 && vStride >= size(target)) define(target, u1, u2, uStride, uOrder, v1, v2, vStride, vOrder, points);
    }

    private static void define(int target, double u1, double u2, int uStride, int uOrder, double v1, double v2, int vStride, int vOrder,
            java.util.function.IntToDoubleFunction points) {
        Map m = map(target);
        int k = size(target);
        if (m == null || u1 == u2 || uStride < k || uOrder < 1 || uOrder > 30 || vOrder < 1 || vOrder > 30) return; // GL_INVALID_VALUE
        m.points = new double[uOrder * vOrder * k];
        for (int i = 0; i < uOrder; i++) {
            for (int j = 0; j < vOrder; j++) for (int c = 0; c < k; c++) m.points[(i * vOrder + j) * k + c] = points.applyAsDouble(i * uStride + j * vStride + c);
        }
        m.u1 = u1;
        m.u2 = u2;
        m.v1 = v1;
        m.v2 = v2;
        m.uOrder = uOrder;
        m.vOrder = vOrder;
    }

    /** {@code glGetMap}: GL_COEFF, GL_ORDER or GL_DOMAIN. */
    public static double[] get(int target, int query) {
        Map m = map(target);
        if (m == null) return new double[0];
        boolean two = target >= GL11.GL_MAP2_COLOR_4;
        if (query == GL11.GL_COEFF) return m.points.clone();
        if (query == GL11.GL_ORDER) return two ? new double[] {m.uOrder, m.vOrder} : new double[] {m.uOrder};
        if (query == GL11.GL_DOMAIN) return two ? new double[] {m.u1, m.u2, m.v1, m.v2} : new double[] {m.u1, m.u2};
        return new double[0];
    }

    // ------------------------------------------------------------------ evaluation

    /** The Bernstein polynomials of the order at t. */
    private static double[] bernstein(int order, double t) {
        double[] b = new double[order];
        b[0] = 1;
        for (int n = 1; n < order; n++) {
            double carried = 0;
            for (int i = 0; i < n; i++) {
                double was = b[i];
                b[i] = carried + (1 - t) * was;
                carried = t * was;
            }
            b[n] = carried;
        }
        return b;
    }

    /** Their derivatives. */
    private static double[] slope(int order, double t) {
        double[] d = new double[order];
        if (order < 2) return d;
        double[] b = bernstein(order - 1, t);
        for (int i = 0; i < order; i++) d[i] = (order - 1) * ((i > 0 ? b[i - 1] : 0) - (i < order - 1 ? b[i] : 0));
        return d;
    }

    private static double[] sum(Map m, int k, double[] bu, double[] bv) {
        double[] out = new double[k];
        for (int i = 0; i < m.uOrder; i++) for (int j = 0; j < m.vOrder; j++) for (int c = 0; c < k; c++) out[c] += bu[i] * bv[j] * m.points[(i * m.vOrder + j) * k + c];
        return out;
    }

    private static double[] value(Map[] maps, int kind, double u, double v) {
        Map m = maps[kind];
        return sum(m, SIZE[kind], bernstein(m.uOrder, (u - m.u1) / (m.u2 - m.u1)), bernstein(m.vOrder, (v - m.v1) / (m.v2 - m.v1)));
    }

    /** The normal of the surface: the two directions along it multiplied, of length 1. */
    private static float[] surfaceNormal(int kind, double u, double v) {
        Map m = TWO[kind];
        double s = (u - m.u1) / (m.u2 - m.u1), t = (v - m.v1) / (m.v2 - m.v1);
        double[] bu = bernstein(m.uOrder, s), bv = bernstein(m.vOrder, t);
        double[] du = sum(m, SIZE[kind], slope(m.uOrder, s), bv), dv = sum(m, SIZE[kind], bu, slope(m.vOrder, t));
        if (kind == VERTEX4) {
            double[] p = sum(m, 4, bu, bv);
            for (int c = 0; c < 3; c++) {
                du[c] = (du[c] * p[3] - p[c] * du[3]) / (p[3] * p[3]);
                dv[c] = (dv[c] * p[3] - p[c] * dv[3]) / (p[3] * p[3]);
            }
        }
        double su = 1 / (m.u2 - m.u1), sv = 1 / (m.v2 - m.v1);
        double x = (du[1] * dv[2] - du[2] * dv[1]) * su * sv, y = (du[2] * dv[0] - du[0] * dv[2]) * su * sv, z = (du[0] * dv[1] - du[1] * dv[0]) * su * sv;
        double length = Math.sqrt(x * x + y * y + z * z);
        return length < 1.0E-12 ? new float[3] : new float[] {(float) (x / length), (float) (y / length), (float) (z / length)};
    }

    public static void coord1(double u) {
        coord(ONE, u, 0);
    }

    public static void coord2(double u, double v) {
        coord(TWO, u, v);
    }

    private static void coord(Map[] maps, double u, double v) {
        int vertex = maps[VERTEX4].on ? VERTEX4 : maps[VERTEX3].on ? VERTEX3 : -1;
        if (vertex < 0) return;
        double[] p = value(maps, vertex, u, v);
        double w = vertex == VERTEX4 && p[3] != 0 ? p[3] : 1;
        double[] colour = maps[COLOUR].on ? value(maps, COLOUR, u, v) : null;
        float[] normal = null;
        if (maps == TWO && autoNormal) {
            normal = surfaceNormal(vertex, u, v);
        } else if (maps[NORMAL].on) {
            double[] n = value(maps, NORMAL, u, v);
            normal = new float[] {(float) n[0], (float) n[1], (float) n[2]};
        }
        double[] tex = null;
        for (int k = 3; k >= 0 && tex == null; k--) if (maps[TEXTURE + k].on) tex = value(maps, TEXTURE + k, u, v);
        RenderContext.immediate().evaluated(p[0] / w, p[1] / w, p[2] / w, colour, normal, tex);
    }

    // ------------------------------------------------------------------ grids

    public static void grid1(int n, double u1, double u2) {
        if (n <= 0) return;
        touched = true;
        gridN = n;
        gridU1 = u1;
        gridU2 = u2;
    }

    public static void grid2(int nu, double u1, double u2, int nv, double v1, double v2) {
        if (nu <= 0 || nv <= 0) return;
        touched = true;
        gridNu = nu;
        gridNv = nv;
        grid2U1 = u1;
        grid2U2 = u2;
        gridV1 = v1;
        gridV2 = v2;
    }

    /** The place of a grid line: its two ends exactly, without rounding. */
    private static double at(int i, int n, double from, double to) {
        return i == n ? to : i * ((to - from) / n) + from;
    }

    public static void point1(int i) {
        coord1(at(i, gridN, gridU1, gridU2));
    }

    public static void point2(int i, int j) {
        coord2(at(i, gridNu, grid2U1, grid2U2), at(j, gridNv, gridV1, gridV2));
    }

    public static void mesh1(int mode, int p1, int p2) {
        if (mode != GL11.GL_POINT && mode != GL11.GL_LINE) return;
        LegacyVertices out = RenderContext.immediate();
        out.begin(mode == GL11.GL_POINT ? LegacyVertices.GL_POINTS : LegacyVertices.GL_LINE_STRIP);
        for (int i = p1; i <= p2; i++) point1(i);
        out.end();
    }

    public static void mesh2(int mode, int p1, int p2, int q1, int q2) {
        LegacyVertices out = RenderContext.immediate();
        if (mode == GL11.GL_FILL) {
            for (int i = q1; i < q2; i++) {
                out.begin(LegacyVertices.GL_QUAD_STRIP);
                for (int j = p1; j <= p2; j++) {
                    point2(j, i);
                    point2(j, i + 1);
                }
                out.end();
            }
        } else if (mode == GL11.GL_LINE) {
            for (int i = q1; i <= q2; i++) {
                out.begin(LegacyVertices.GL_LINE_STRIP);
                for (int j = p1; j <= p2; j++) point2(j, i);
                out.end();
            }
            for (int i = p1; i <= p2; i++) {
                out.begin(LegacyVertices.GL_LINE_STRIP);
                for (int j = q1; j <= q2; j++) point2(i, j);
                out.end();
            }
        } else if (mode == GL11.GL_POINT) {
            out.begin(LegacyVertices.GL_POINTS);
            for (int i = q1; i <= q2; i++) for (int j = p1; j <= p2; j++) point2(j, i);
            out.end();
        }
    }
}

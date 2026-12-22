package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import java.util.Map;
import java.util.WeakHashMap;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.VertexCompat;

/**
 * 1.14's {@code BufferBuilder} chain: {@code vertex(x, y, z)}, {@code uv(u, v)} (doubles), {@code uv2}, {@code color}, {@code normal} answered the builder
 * itself; 1.15 moved them to {@code IVertexBuilder} (answering that) and {@code uv} takes floats. The calls come here (forward/1.14.4/mc-calls.tsv; the
 * builder is the layer's {@link CompatBufferBuilder} in mod code, see forward/1.20.1), write through the same vertex helpers a 1.16 to 1.20 mod's calls
 * reach, and answer the builder again so the rest of the chain keeps its 1.14 shape. {@code offset(x, y, z)} (1.14's translation of every following
 * vertex, gone in 1.15) is kept per builder and added in {@link #vertex}.
 */
public final class Buffer1144 {
    private static final Map<CompatBufferBuilder, double[]> OFFSETS = new WeakHashMap<>();

    private Buffer1144() {}

    public static CompatBufferBuilder vertex(CompatBufferBuilder b, double x, double y, double z) {
        double[] o;
        synchronized (OFFSETS) {
            o = OFFSETS.isEmpty() ? null : OFFSETS.get(b);
        }
        if (o != null) {
            x += o[0];
            y += o[1];
            z += o[2];
        }
        VertexCompat.vertex(b, x, y, z);
        return b;
    }

    public static CompatBufferBuilder uv(CompatBufferBuilder b, double u, double v) {
        VertexCompat.uv(b, (float) u, (float) v);
        return b;
    }

    public static CompatBufferBuilder uv2(CompatBufferBuilder b, int u, int v) {
        VertexCompat.uv2(b, u, v);
        return b;
    }

    public static CompatBufferBuilder color(CompatBufferBuilder b, float r, float g, float bl, float a) {
        VertexCompat.color(b, r, g, bl, a);
        return b;
    }

    public static CompatBufferBuilder color(CompatBufferBuilder b, int r, int g, int bl, int a) {
        VertexCompat.color(b, r, g, bl, a);
        return b;
    }

    public static CompatBufferBuilder normal(CompatBufferBuilder b, float x, float y, float z) {
        VertexCompat.normal(b, x, y, z);
        return b;
    }

    /** 1.14's {@code offset(x, y, z)} (MCP {@code setTranslation}): every following vertex of this builder is moved by it, until the next call sets another. */
    public static void offset(CompatBufferBuilder b, double x, double y, double z) {
        synchronized (OFFSETS) {
            if (x == 0 && y == 0 && z == 0) OFFSETS.remove(b);
            else OFFSETS.put(b, new double[] {x, y, z});
        }
    }
}

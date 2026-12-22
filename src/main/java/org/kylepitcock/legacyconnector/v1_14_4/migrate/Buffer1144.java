package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.WeakHashMap;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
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

    /** The translation set by {@link #offset}, or zeros. */
    static double[] offsetOf(CompatBufferBuilder b) {
        synchronized (OFFSETS) {
            double[] o = OFFSETS.get(b);
            return o != null ? o : new double[3];
        }
    }

    /** {@code begin(mode, format)}: a format the mod built element by element is the game's own one with these elements, so its shader is found. */
    public static void begin(CompatBufferBuilder b, int mode, VertexFormat format) {
        org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165.begin(b, mode, Vf1144.known(format));
    }

    /**
     * {@code endVertex()}: 1.14's {@code BLOCK} format had no normal, today's has, and 1.21.1 refuses a vertex that lacks an element of its format. A normal
     * already written stays (a second write of an element is ignored).
     */
    public static void endVertex(CompatBufferBuilder b) {
        if (b.format != null && b.format.contains(VertexFormatElement.NORMAL) && b.isBuilding()) VertexCompat.normal(b, 0.0F, 1.0F, 0.0F);
        VertexCompat.endVertex(b);
    }

    /** {@code putBulkData(ints)}: raw vertices; a quad in 1.14's block layout (7 ints a vertex) is brought to today's, and the translation is added. */
    public static void putBulkData(CompatBufferBuilder b, int[] data) {
        int[] ints = DefaultVertexFormat.BLOCK.equals(b.format) ? org.kylepitcock.legacyconnector.v1_14_4.client.model.Quads1144.toBlock(data, b.format) : data;
        double[] o = offsetOf(b);
        int stride = b.format.getVertexSize() / 4;
        ByteBuffer bytes = ByteBuffer.allocate(ints.length * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < ints.length; i++) {
            int in = i % stride;
            if (in < 3) bytes.putFloat((float) (Float.intBitsToFloat(ints[i]) + o[in]));
            else bytes.putInt(ints[i]);
        }
        bytes.flip();
        b.putBulkData(bytes);
    }

    // ------------------------------------------------------------------ the finished bytes: end(); clear(); vertexBuffer.upload(getBuffer())

    /** The bytes of a finished draw and how to draw them. */
    private record Finished(ByteBuffer bytes, MeshData.DrawState state) {}

    /** The last finished draw per builder: 1.14's {@code clear()} reset the counters and left the bytes for {@code getBuffer()}. */
    private static final Map<CompatBufferBuilder, Finished> FINISHED = new WeakHashMap<>();

    private static Finished finished(CompatBufferBuilder b) {
        MeshData mesh = org.kylepitcock.legacyconnector.v1_18_2.migrate.Render1182.peekEnded(b);
        synchronized (FINISHED) {
            if (mesh == null) return FINISHED.get(b);
            ByteBuffer src = mesh.vertexBuffer(), copy = ByteBuffer.allocateDirect(src.remaining()).order(ByteOrder.nativeOrder());
            copy.put(src.duplicate()).flip();
            Finished f = new Finished(copy, mesh.drawState());
            FINISHED.put(b, f);
            return f;
        }
    }

    public static void clear(CompatBufferBuilder b) {
        finished(b);
        b.clear();
    }

    /** {@code getBuffer()}: the bytes of the last finished draw, empty before one. */
    public static ByteBuffer getBuffer(CompatBufferBuilder b) {
        Finished f = finished(b);
        return f != null ? f.bytes() : ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder());
    }

    /** {@code vertexBuffer.upload(bytes)}: bytes that came from {@link #getBuffer}; others are read as quads in the buffer's own format. */
    public static void upload(VertexBuffer vbo, ByteBuffer bytes) {
        MeshData.DrawState state = null;
        synchronized (FINISHED) {
            for (Finished f : FINISHED.values()) if (f.bytes() == bytes) state = f.state();
        }
        if (state == null) state = state(FORMATS.get(vbo), bytes.remaining());
        if (state == null || state.vertexCount() == 0) return;
        try (ByteBufferBuilder memory = new ByteBufferBuilder(bytes.remaining())) {
            MemoryUtil.memByteBuffer(memory.reserve(bytes.remaining()), bytes.remaining()).put(bytes.duplicate());
            vbo.bind();
            try {
                vbo.upload(new MeshData(memory.build(), state));
            } finally {
                VertexBuffer.unbind();
            }
        }
    }

    private static MeshData.DrawState state(VertexFormat format, int bytes) {
        if (format == null) return null;
        int vertices = bytes / format.getVertexSize();
        return new MeshData.DrawState(format, vertices, VertexFormat.Mode.QUADS.indexCount(vertices), VertexFormat.Mode.QUADS, VertexFormat.IndexType.least(vertices));
    }

    private static final Map<VertexBuffer, VertexFormat> FORMATS = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    /** {@code new VertexBuffer(format)}. */
    public static VertexBuffer vertexBuffer(VertexFormat format) {
        VertexBuffer vbo = org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165.newVertexBuffer(format);
        FORMATS.put(vbo, Vf1144.known(format));
        return vbo;
    }

    /** {@code vertexBuffer.draw(mode)}: in the current model-view, with the shader of the buffer's format (1.14 drew it with the arrays the mod had pointed at it). */
    public static void draw(VertexBuffer vbo, int mode) {
        VertexFormat format = vbo.getFormat();
        if (format == null) return;
        var shader = org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165.shaderFor(format);
        if (shader != null) RenderSystem.setShader(shader);
        org.kylepitcock.legacyconnector.v1_16_5.migrate.Vertex1165.draw(vbo, new Matrix4f(), mode);
    }
}

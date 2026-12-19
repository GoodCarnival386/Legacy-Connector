package org.kylepitcock.legacyconnector.core.glsl;

import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;

/**
 * GL 1.x flat shading ({@code glShadeModel(GL_FLAT)}): every fragment of a primitive took the colour GL computed for the primitive's provoking
 * vertex, its last one (the fourth of a quad, the third of a triangle, the second of a line). The core profile only has {@code flat} varyings, and
 * 1.21.1 draws a quad as the triangles (0, 1, 2) and (2, 3, 0), whose provoking vertices are 2 and 0, never 3. So a flat-shaded draw is made before
 * upload: the provoking vertex's colour and normal are copied to the other vertices of its primitive. Lit or not, interpolated or not, every fragment
 * then gets the provoking vertex's colour, whichever shader draws it (an Iris shader pack's included). Texture, lightmap and overlay coordinates
 * stay per vertex, as GL interpolated them under flat shading too.
 *
 * <p>Connected primitives (strips, fans, line strips) share vertices between primitives that need different colours; they are left smooth.
 */
public final class FlatShading {
    private FlatShading() {}

    /** Set by a legacy render state around its draw (render thread); the next upload is made flat. */
    private static boolean armed;

    /** {@code glShadeModel} of the draw about to be made: true flat, false smooth (the default). Render thread only. */
    public static void arm(boolean flat) {
        armed = flat;
    }

    public static boolean armed() {
        return armed;
    }

    /** Makes {@code mesh} flat when a legacy state armed it (render thread, before the upload). */
    public static void applyIfArmed(MeshData mesh) {
        if (!armed || mesh == null) return;
        MeshData.DrawState state = mesh.drawState();
        VertexFormat format = state.format();
        apply(mesh.vertexBuffer(), state.vertexCount(), format.getVertexSize(), offset(format, VertexFormatElement.COLOR),
                offset(format, VertexFormatElement.NORMAL), state.mode());
    }

    private static int offset(VertexFormat format, VertexFormatElement element) {
        return format.contains(element) ? format.getOffset(element) : -1;
    }

    /** Vertices per primitive and the provoking vertex's index in it, or null for modes whose primitives share vertices. */
    static int[] layout(VertexFormat.Mode mode) {
        return switch (mode) {
            // LINES: BufferBuilder writes each line vertex twice (the line shader widens the segment), so a segment is a, a, b, b
            case QUADS, LINES -> new int[] {4, 3};
            case TRIANGLES -> new int[] {3, 2};
            case DEBUG_LINES -> new int[] {2, 1};
            case LINE_STRIP, DEBUG_LINE_STRIP, TRIANGLE_STRIP, TRIANGLE_FAN -> null;
        };
    }

    /**
     * Copies, in {@code vertices} (absolute positions from 0), the provoking vertex's colour (4 bytes at {@code colorOffset}) and normal (3 bytes at
     * {@code normalOffset}) to the other vertices of each primitive; an offset of -1 means the format has no such element. Answers whether the mode
     * could be made flat.
     */
    public static boolean apply(ByteBuffer vertices, int vertexCount, int stride, int colorOffset, int normalOffset, VertexFormat.Mode mode) {
        int[] layout = layout(mode);
        if (layout == null) return false;
        if (colorOffset < 0 && normalOffset < 0) return true;
        int n = layout[0], provoking = layout[1];
        for (int first = 0; first + n <= vertexCount; first += n) {
            int from = (first + provoking) * stride;
            for (int v = 0; v < n; v++) {
                if (v == provoking) continue;
                int to = (first + v) * stride;
                if (colorOffset >= 0) vertices.putInt(to + colorOffset, vertices.getInt(from + colorOffset));
                if (normalOffset >= 0) {
                    for (int k = 0; k < 3; k++) vertices.put(to + normalOffset + k, vertices.get(from + normalOffset + k));
                }
            }
        }
        return true;
    }
}

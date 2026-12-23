package legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex;

import java.nio.ByteBuffer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.WorldVertexBufferUploader;
import org.kylepitcock.legacyconnector.v1_7_10.client.DisplayLists;
import org.kylepitcock.legacyconnector.v1_7_10.client.LegacyVertices;

/**
 * 1.12.2 vertex buffer object. The legacy bytes are kept on the heap (a GL buffer would be drawn with the fixed-function client
 * arrays the core profile lacks); the first {@link #drawArrays} decodes them into a draw for the render context, which is kept until the data
 * changes: a mod draws the same buffer every frame, often several times.
 */
public class VertexBuffer {
    private final VertexFormat vertexFormat;
    private ByteBuffer data;
    private int count;
    /** The decoded data for {@link #decodedMode}, or null. */
    private LegacyVertices.Snapshot decoded;
    private int decodedMode;

    public VertexBuffer(VertexFormat vertexFormatIn) {
        vertexFormat = vertexFormatIn;
    }

    public void bindBuffer() {
    }

    public void bufferData(ByteBuffer data) {
        int size = data.limit() - data.position();
        ByteBuffer copy = ByteBuffer.allocate(size).order(java.nio.ByteOrder.nativeOrder());
        copy.put(data.duplicate());
        copy.flip();
        this.data = copy;
        decoded = null;
        count = vertexFormat.getSize() == 0 ? 0 : size / vertexFormat.getSize();
    }

    public void drawArrays(int mode) {
        if (org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.on) org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.op("VB.drawArrays", vertexFormat, data, count, mode);
        if (data == null || count == 0) return;
        LegacyVertices.Snapshot draw = mcc$decoded(mode);
        if (!DisplayLists.recording() || !DisplayLists.record(() -> LegacyVertices.emit(draw))) LegacyVertices.emit(draw);
    }

    /** The buffer's data as a draw of this mode, decoded once per {@link #bufferData}. */
    LegacyVertices.Snapshot mcc$decoded(int mode) {
        if (decoded == null || decodedMode != mode) {
            decoded = WorldVertexBufferUploader.decode(new LegacyVertices(), data, vertexFormat, count, mode, false);
            decodedMode = mode;
        }
        return decoded;
    }

    public void unbindBuffer() {
    }

    public void deleteGlBuffers() {
        data = null;
        decoded = null;
        count = 0;
    }
}

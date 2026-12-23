package legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex;

import java.nio.ByteBuffer;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.WorldVertexBufferUploader;
import org.kylepitcock.legacyconnector.v1_7_10.client.DisplayLists;
import org.kylepitcock.legacyconnector.v1_7_10.client.LegacyVertices;

/**
 * 1.12.2 vertex buffer object. The legacy bytes are kept on the heap (a GL buffer would be drawn with the fixed-function client
 * arrays the core profile lacks). The first {@link #drawArrays} decodes them; the decoded draw is kept until the bytes change, like a display list, and
 * emitted into the render context: a mod draws a baked model from such a buffer every frame, and decoding thousands of vertices each time cost most of it.
 */
public class VertexBuffer {
    private final VertexFormat vertexFormat;
    private ByteBuffer data;
    private int count;
    private LegacyVertices.Snapshot decoded;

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
        if (decoded == null || decoded.mode() != mode) decoded = mcc$decode(mode);
        LegacyVertices.Snapshot draw = decoded;
        if (!DisplayLists.recording() || !DisplayLists.record(() -> LegacyVertices.emit(draw))) LegacyVertices.emit(draw);
    }

    private LegacyVertices.Snapshot mcc$decode(int mode) {
        return WorldVertexBufferUploader.decode(new LegacyVertices(), data, vertexFormat, count, mode, false);
    }

    public void unbindBuffer() {
    }

    public void deleteGlBuffers() {
        data = null;
        decoded = null;
        count = 0;
    }
}

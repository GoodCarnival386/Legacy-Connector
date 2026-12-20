package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.datafixers.util.Pair;
import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Render1182;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;

/** 1.16's builder.end() then builder.popNextBuffer(): the pop hands over what end() finished (a mod that builds its own vertex buffers). */
class Vertex1165PopTest {
    @Test
    void popAfterEndReturnsTheFinishedVertices() {
        CompatBufferBuilder builder = new CompatBufferBuilder(256);
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        builder.vertex(0.0, 0.0, 0.0);
        builder.vertex(1.0, 0.0, 0.0);
        builder.vertex(1.0, 1.0, 0.0);
        builder.vertex(0.0, 1.0, 0.0);
        Render1182.end(builder);
        Pair<MeshData.DrawState, ByteBuffer> popped = Vertex1165.popNextBuffer(builder);
        assertEquals(4, popped.getFirst().vertexCount());
        assertEquals(4 * DefaultVertexFormat.POSITION.getVertexSize(), popped.getSecond().remaining());
        // nothing left: a second pop is empty, as 1.16's was with no buffer queued
        assertEquals(0, Vertex1165.popNextBuffer(builder).getFirst().vertexCount());
    }
}

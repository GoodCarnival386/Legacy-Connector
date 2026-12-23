package org.kylepitcock.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.VertexBuffer;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_7_10.client.DisplayLists;
import org.kylepitcock.legacyconnector.v1_7_10.client.LegacyVertices;

/** A vertex buffer drawn every frame decodes its bytes once, and again after new bytes or for another primitive. */
class VertexBufferKept1122Test {
    @Test
    void theDecodedDrawIsKeptUntilTheBytesChange() throws ReflectiveOperationException {
        var buffer = new VertexBuffer(DefaultVertexFormats.POSITION);
        buffer.bufferData(quad(1));
        var first = draw(buffer, LegacyVertices.GL_QUADS);
        assertEquals(1.0, first.vertices().get(0)[0]);
        assertEquals(4, first.vertices().size());
        assertSame(first, draw(buffer, LegacyVertices.GL_QUADS));
        assertNotSame(first, draw(buffer, LegacyVertices.GL_TRIANGLE_FAN));

        buffer.bufferData(quad(2));
        assertEquals(2.0, draw(buffer, LegacyVertices.GL_QUADS).vertices().get(0)[0]);
        buffer.deleteGlBuffers();
        assertNull(draw(buffer, LegacyVertices.GL_QUADS));
    }

    /** Draws into a display list, which needs no window. */
    private static LegacyVertices.Snapshot draw(VertexBuffer buffer, int mode) throws ReflectiveOperationException {
        int list = DisplayLists.generate(1);
        DisplayLists.begin(list, DisplayLists.GL_COMPILE);
        try {
            buffer.drawArrays(mode);
        } finally {
            DisplayLists.end();
            DisplayLists.delete(list, 1);
        }
        var decoded = VertexBuffer.class.getDeclaredField("decoded");
        decoded.setAccessible(true);
        return (LegacyVertices.Snapshot) decoded.get(buffer);
    }

    private static ByteBuffer quad(float x) {
        var bytes = ByteBuffer.allocate(4 * 12).order(ByteOrder.nativeOrder());
        for (int i = 0; i < 4; i++) bytes.putFloat(x).putFloat(i).putFloat(0);
        bytes.flip();
        return bytes;
    }
}

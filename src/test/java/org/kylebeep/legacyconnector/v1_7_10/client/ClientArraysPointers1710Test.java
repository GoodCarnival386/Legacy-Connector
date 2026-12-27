package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.ShortBuffer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The element types LWJGL 2's pointer calls took besides floats: doubles, shorts and signed bytes. What is drawn with them needs a client. */
class ClientArraysPointers1710Test {
    private static final int BYTE = 5120, SHORT = 5122, DOUBLE = 5130;
    private static final int[] ARRAYS = {ClientArrays.VERTEX_ARRAY, ClientArrays.TEXTURE_COORD_ARRAY, ClientArrays.NORMAL_ARRAY};

    @BeforeEach
    void enable() {
        for (int array : ARRAYS) ClientArrays.enable(array, true);
    }

    @AfterEach
    void disable() {
        for (int array : ARRAYS) ClientArrays.enable(array, false);
    }

    @Test
    void doublesAreReadWithTheirOwnWidth() {
        DoubleBuffer data = DoubleBuffer.wrap(new double[] {0, 1.5, -2.25, 3, 4, 5});
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, DOUBLE, 0, data);
        assertEquals(1.5F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 1));
        assertEquals(-2.25F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 2));
        assertEquals(4.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 1));
        data.position(3); // the array starts at the buffer's position
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, DOUBLE, 0, data);
        assertEquals(3.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 0, 0));
        assertEquals(3, data.position(), "the caller's buffer is left as it was");
    }

    @Test
    void shortsArePlainInCoordinates() {
        ClientArrays.setPointer(ClientArrays.TEXTURE_COORD_ARRAY, 2, SHORT, 0, ShortBuffer.wrap(new short[] {1, 2, -3, 4}));
        assertEquals(-3.0F, ClientArrays.arrayValue(ClientArrays.TEXTURE_COORD_ARRAY, 1, 0));
    }

    /** Position, texture and lightmap of 1.12's BLOCK layout, set the way mods with their own buffers do: the lightmap's pointer comes last. */
    @Test
    void theLightmapUnitHasCoordinatesOfItsOwn() {
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 3, DOUBLE, 0, DoubleBuffer.wrap(new double[] {0, 0, 0, 1, 0, 0}));
        ClientArrays.enable(ClientArrays.NORMAL_ARRAY, false);
        ClientArrays.setPointer(ClientArrays.TEXTURE_COORD_ARRAY, 2, DOUBLE, 0, DoubleBuffer.wrap(new double[] {0.25, 0.5, 0.75, 1}));
        ClientArrays.clientUnit(0x84C1);
        ClientArrays.setPointer(ClientArrays.TEXTURE_COORD_ARRAY, 2, SHORT, 0, ShortBuffer.wrap(new short[] {240, 0, 16, 128}));
        ClientArrays.enable(ClientArrays.TEXTURE_COORD_ARRAY, true);
        ClientArrays.clientUnit(0x84C0);
        assertEquals("uv 0.25 0.5 light 240.0 0.0 v uv 0.75 1.0 light 16.0 128.0 v ", drawn());

        ClientArrays.clientUnit(0x84C1);
        ClientArrays.enable(ClientArrays.TEXTURE_COORD_ARRAY, false);
        ClientArrays.clientUnit(0x84C0);
        assertEquals("uv 0.25 0.5 v uv 0.75 1.0 v ", drawn());
    }

    /** Texture, normal and position in one buffer object, as OpenComputers' hologram has them. */
    @Test
    void interleavedArraysSetEveryArrayOfTheLayout() {
        int id = ClientArrays.genBuffer();
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, id);
        ClientArrays.data(ClientArrays.GL_ARRAY_BUFFER, id, java.nio.FloatBuffer.wrap(new float[] {9, 0, 0, 0, 0, 0, 0, 0, 0, 0.25F, 0.5F, 0, 1, 0, 7, 8, 9}));
        ClientArrays.enable(ClientArrays.COLOR_ARRAY, true);
        ClientArrays.interleaved(org.lwjgl.opengl.GL11.GL_T2F_N3F_V3F, 0, 4);
        assertEquals(0.5F, ClientArrays.arrayValue(ClientArrays.TEXTURE_COORD_ARRAY, 1, 1));
        assertEquals(1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 1, 1));
        assertEquals(7.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 0));
        assertEquals(9.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 2));
        assertEquals(false, ClientArrays.hasArray(ClientArrays.COLOR_ARRAY), "the layout has no colour");
        ClientArrays.deleteBuffer(id);
    }

    @Test
    void interleavedArraysFromMemoryWithBytesAsColour() {
        ByteBuffer data = ByteBuffer.allocate(40).order(ByteOrder.nativeOrder()).putInt(0).putFloat(1).putFloat(2).putFloat(3).putInt(0)
                .put(new byte[] {-1, 0, 0, -1}).putFloat(4).putFloat(5).putFloat(6).putInt(0).flip();
        ClientArrays.interleaved(org.lwjgl.opengl.GL11.GL_C4UB_V3F, 20, data);
        assertEquals(1.0F, ClientArrays.arrayValue(ClientArrays.COLOR_ARRAY, 1, 0));
        assertEquals(0.0F, ClientArrays.arrayValue(ClientArrays.COLOR_ARRAY, 1, 1));
        assertEquals(6.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 2));
        ClientArrays.enable(ClientArrays.COLOR_ARRAY, false);
    }

    @Test
    void theArraysComeBackAfterPopClientAttrib() {
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 2, SHORT, 0, ShortBuffer.wrap(new short[] {1, 2, 3, 4}));
        ClientArrays.enable(ClientArrays.NORMAL_ARRAY, false);
        ClientArrays.push(-1);
        ClientArrays.push(1); // the pixel part only
        int id = ClientArrays.genBuffer();
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, id);
        ClientArrays.interleaved(org.lwjgl.opengl.GL11.GL_N3F_V3F, 0, 0);
        ClientArrays.pop();
        assertEquals(id, ClientArrays.boundId(ClientArrays.GL_ARRAY_BUFFER));
        assertEquals(true, ClientArrays.hasArray(ClientArrays.NORMAL_ARRAY));
        ClientArrays.pop();
        assertEquals(0, ClientArrays.boundId(ClientArrays.GL_ARRAY_BUFFER));
        assertEquals(false, ClientArrays.hasArray(ClientArrays.NORMAL_ARRAY));
        assertEquals(4.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 1));
        ClientArrays.pop(); // nothing left: ignored
        assertEquals(2, ClientArrays.arraySize(ClientArrays.VERTEX_ARRAY));
        ClientArrays.deleteBuffer(id);
    }

    private static String drawn() {
        StringBuilder out = new StringBuilder();
        ClientArrays.draw(7, 0, 2, new ClientArrays.Emitter() {
            @Override public void begin(int mode) {}
            @Override public void texCoord(float u, float v) { out.append("uv ").append(u).append(' ').append(v).append(' '); }
            @Override public void color(float r, float g, float b, float a) {}
            @Override public void normal(float x, float y, float z) {}
            @Override public void light(float block, float sky) { out.append("light ").append(block).append(' ').append(sky).append(' '); }
            @Override public void vertex(float x, float y, float z) { out.append("v "); }
            @Override public void end() {}
        });
        return out.toString();
    }

    @Test
    void wholeNumbersOfNormalsAreFractions() {
        ByteBuffer bytes = ByteBuffer.allocate(8).order(ByteOrder.nativeOrder()).put(new byte[] {127, 0, -128, 0, 0, 127, 0, 0}).flip();
        ClientArrays.setPointer(ClientArrays.NORMAL_ARRAY, 3, BYTE, 4, bytes);
        assertEquals(1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 0, 0));
        assertEquals(-1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 0, 2));
        assertEquals(1.0F, ClientArrays.arrayValue(ClientArrays.NORMAL_ARRAY, 1, 1));
    }
}

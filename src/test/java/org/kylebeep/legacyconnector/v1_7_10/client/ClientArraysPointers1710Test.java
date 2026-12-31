package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.ShortBuffer;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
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

    @Test
    void theArraysComeBackAfterPopClientAttrib() {
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 2, SHORT, 0, ShortBuffer.wrap(new short[] {1, 2, 3, 4}));
        ClientArrays.enable(ClientArrays.NORMAL_ARRAY, false);
        GL11.glPushClientAttrib(-1);
        GL11.glPushClientAttrib(1); // the pixel part only
        int id = ClientArrays.genBuffer();
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, id);
        GL11.glInterleavedArrays(GL11.GL_N3F_V3F, 0, 0L);
        GL11.glPopClientAttrib();
        assertEquals(id, ClientArrays.boundId(ClientArrays.GL_ARRAY_BUFFER));
        assertEquals(true, ClientArrays.hasArray(ClientArrays.NORMAL_ARRAY));
        GL11.glPopClientAttrib();
        assertEquals(0, ClientArrays.boundId(ClientArrays.GL_ARRAY_BUFFER));
        assertEquals(false, ClientArrays.hasArray(ClientArrays.NORMAL_ARRAY));
        assertEquals(4.0F, ClientArrays.arrayValue(ClientArrays.VERTEX_ARRAY, 1, 1));
        GL11.glPopClientAttrib(); // nothing left: ignored
        assertEquals(2, ClientArrays.arraySize(ClientArrays.VERTEX_ARRAY));
        ClientArrays.deleteBuffer(id);
    }

    @Test
    void edgesFogAndSecondaryColourComeBackToo() {
        int[] arrays = {ClientArrays.EDGE_FLAG_ARRAY, ClientArrays.FOG_COORD_ARRAY, ClientArrays.SECONDARY_COLOR_ARRAY};
        GL11.glPushClientAttrib(2);
        for (int array : arrays) {
            ClientArrays.setPointer(array, 1, SHORT, 0, ShortBuffer.wrap(new short[] {1, 2}));
            ClientArrays.enable(array, true);
        }
        GL11.glPopClientAttrib();
        try {
            for (int array : arrays) assertEquals(false, ClientArrays.hasArray(array), "array " + array);
        } finally {
            for (int array : arrays) ClientArrays.enable(array, false);
        }
    }

    /** Arrays drawn while a list is compiled: their secondary colour and fog coordinate belong to the list, the current ones stay. */
    @Test
    void aListKeepsTheSecondaryColourAndFogOfItsArrays() {
        int[] arrays = {ClientArrays.FOG_COORD_ARRAY, ClientArrays.SECONDARY_COLOR_ARRAY};
        ClientArrays.enable(ClientArrays.TEXTURE_COORD_ARRAY, false);
        ClientArrays.enable(ClientArrays.NORMAL_ARRAY, false);
        ClientArrays.setPointer(ClientArrays.VERTEX_ARRAY, 2, SHORT, 0, ShortBuffer.wrap(new short[] {1, 2}));
        ClientArrays.setPointer(ClientArrays.FOG_COORD_ARRAY, 1, DOUBLE, 0, DoubleBuffer.wrap(new double[] {5}));
        ClientArrays.setPointer(ClientArrays.SECONDARY_COLOR_ARRAY, 3, DOUBLE, 0, DoubleBuffer.wrap(new double[] {0.5, 0, 0}));
        for (int array : arrays) ClientArrays.enable(array, true);
        RenderContext.mcc$fogCoord(1);
        RenderContext.mcc$secondaryColor(0, 0, 1);
        int list = DisplayLists.generate(1);
        DisplayLists.setBake(false); // baking needs a graphics context
        try {
            DisplayLists.begin(list, DisplayLists.GL_COMPILE);
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 1); // one corner alone draws nothing: a point would ask the window for its size
            DisplayLists.end();
            assertEquals(1, RenderContext.state().fogAt, "compiling changes nothing");
            assertEquals(0, RenderContext.state().secondary[0]);
            for (int array : arrays) ClientArrays.enable(array, false);
            ClientArrays.enable(ClientArrays.VERTEX_ARRAY, false);
            DisplayLists.call(list);
            assertEquals(5, RenderContext.state().fogAt, "calling it does");
            assertEquals(0.5F, RenderContext.state().secondary[0]);
        } finally {
            DisplayLists.setBake(true);
            DisplayLists.delete(list, 1);
            for (int array : arrays) ClientArrays.enable(array, false);
            RenderContext.immediate().cancel();
            RenderContext.mcc$fogCoord(0);
            RenderContext.mcc$secondaryColor(0, 0, 0);
        }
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

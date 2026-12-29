package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * {@code glInterleavedArrays}, each format as table 2.5 of the OpenGL 2.1 specification has it: the sizes st, sc and sv (0: the array is off), whether the
 * colour is four bytes, the offsets pc, pn and pv and the length s of a vertex. The table counts in f (a float) and c (four bytes), both 4 bytes long.
 */
class InterleavedArrays1710Test {
    private static final int[] ARRAYS = {ClientArrays.TEXTURE_COORD_ARRAY, ClientArrays.COLOR_ARRAY, ClientArrays.NORMAL_ARRAY, ClientArrays.VERTEX_ARRAY};

    @BeforeEach
    void allArraysOnWithOldPointers() {
        for (int array : ARRAYS) {
            ClientArrays.enable(array, true);
            ClientArrays.setPointer(array, 3, 0x1406, 0, FloatBuffer.wrap(new float[] {-7, -7, -7, -7, -7, -7}));
        }
    }

    @AfterEach
    void off() {
        for (int array : ARRAYS) ClientArrays.enable(array, false);
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, 0);
    }

    // format, st, sc, colour in bytes, normal, sv, pc, pn, pv, s
    @ParameterizedTest(name = "{0}")
    @CsvSource({
            "V2F,             0, 0, false, false, 2, 0, 0, 0, 2",
            "V3F,             0, 0, false, false, 3, 0, 0, 0, 3",
            "C4UB_V2F,        0, 4, true,  false, 2, 0, 0, 1, 3",
            "C4UB_V3F,        0, 4, true,  false, 3, 0, 0, 1, 4",
            "C3F_V3F,         0, 3, false, false, 3, 0, 0, 3, 6",
            "N3F_V3F,         0, 0, false, true,  3, 0, 0, 3, 6",
            "C4F_N3F_V3F,     0, 4, false, true,  3, 0, 4, 7, 10",
            "T2F_V3F,         2, 0, false, false, 3, 0, 0, 2, 5",
            "T4F_V4F,         4, 0, false, false, 4, 0, 0, 4, 8",
            "T2F_C4UB_V3F,    2, 4, true,  false, 3, 2, 0, 3, 6",
            "T2F_C3F_V3F,     2, 3, false, false, 3, 2, 0, 5, 8",
            "T2F_N3F_V3F,     2, 0, false, true,  3, 0, 2, 5, 8",
            "T2F_C4F_N3F_V3F, 2, 4, false, true,  3, 2, 6, 9, 12",
            "T4F_C4F_N3F_V4F, 4, 4, false, true,  4, 4, 8, 11, 15"})
    void everyFormatOfTheSpecification(String format, int st, int sc, boolean bytes, boolean normal, int sv, int pc, int pn, int pv, int s) throws Exception {
        int constant = org.lwjgl.opengl.GL11.class.getField("GL_" + format).getInt(null);

        // a bound buffer object with something else in front, the vertices one after another
        int id = ClientArrays.genBuffer();
        ClientArrays.bind(ClientArrays.GL_ARRAY_BUFFER, id);
        ClientArrays.data(ClientArrays.GL_ARRAY_BUFFER, id, vertices(5, s, bytes ? pc : -1));
        GL11.glInterleavedArrays(constant, 0, 20L);
        check(5, s, st, sc, bytes, normal, sv, pc, pn, pv);
        ClientArrays.deleteBuffer(id);

        // memory, with room between the vertices
        allArraysOnWithOldPointers();
        GL11.glInterleavedArrays(constant, (s + 2) * 4, vertices(0, s + 2, bytes ? pc : -1));
        check(0, s + 2, st, sc, bytes, normal, sv, pc, pn, pv);
    }

    /** Three vertices of {@code length} floats behind {@code before} others; each float is its own number, but the colour at {@code colour} is the bytes 255, 0, 51, 255. */
    private static ByteBuffer vertices(int before, int length, int colour) {
        ByteBuffer out = ByteBuffer.allocate((before + 3 * length) * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < before + 3 * length; i++) {
            if (colour >= 0 && i >= before && (i - before) % length == colour) out.put(new byte[] {-1, 0, 51, -1});
            else out.putFloat(i);
        }
        return out.flip();
    }

    private static void check(int before, int length, int st, int sc, boolean bytes, boolean normal, int sv, int pc, int pn, int pv) {
        for (int vertex = 0; vertex < 3; vertex++) {
            int start = before + vertex * length;
            array(ClientArrays.TEXTURE_COORD_ARRAY, vertex, st, start);
            array(ClientArrays.NORMAL_ARRAY, vertex, normal ? 3 : 0, start + pn);
            array(ClientArrays.VERTEX_ARRAY, vertex, sv, start + pv);
            if (!bytes) {
                array(ClientArrays.COLOR_ARRAY, vertex, sc, start + pc);
                continue;
            }
            float[] colour = {1, 0, 0.2F, 1};
            assertEquals(4, ClientArrays.arraySize(ClientArrays.COLOR_ARRAY));
            for (int i = 0; i < 4; i++) assertEquals(colour[i], ClientArrays.arrayValue(ClientArrays.COLOR_ARRAY, vertex, i), "colour " + i);
        }
    }

    private static void array(int array, int vertex, int size, int first) {
        String name = "array 0x" + Integer.toHexString(array);
        if (size == 0) {
            assertFalse(ClientArrays.hasArray(array), name + " is not in the format");
            return;
        }
        assertTrue(ClientArrays.hasArray(array), name);
        assertEquals(size, ClientArrays.arraySize(array), name);
        for (int i = 0; i < size; i++) assertEquals(first + i, ClientArrays.arrayValue(array, vertex, i), name + " vertex " + vertex + " component " + i);
    }

    /** A mod notes which arrays are on, sets its own up and puts the others back (MCHeli's model parts). */
    @org.junit.jupiter.api.Test
    void aModAsksWhichArraysAreOn() {
        for (int array : ARRAYS) {
            assertTrue(GL11.glIsEnabled(array), "on: " + Integer.toHexString(array));
            GL11.glDisableClientState(array);
            assertFalse(GL11.glIsEnabled(array), "off: " + Integer.toHexString(array));
        }
        GL11.glInterleavedArrays(org.lwjgl.opengl.GL11.GL_T2F_N3F_V3F, 0, FloatBuffer.allocate(8));
        assertTrue(GL11.glIsEnabled(ClientArrays.TEXTURE_COORD_ARRAY));
        assertTrue(GL11.glIsEnabled(ClientArrays.NORMAL_ARRAY));
        assertTrue(GL11.glIsEnabled(ClientArrays.VERTEX_ARRAY));
        assertFalse(GL11.glIsEnabled(ClientArrays.COLOR_ARRAY), "the format has no colour");
        assertFalse(GL11.glIsEnabled(0x8077), "GL_INDEX_ARRAY, colour index mode");
        assertTrue(GL11.glGetBoolean(ClientArrays.VERTEX_ARRAY));
        assertFalse(GL11.glGetBoolean(ClientArrays.COLOR_ARRAY));
    }
}

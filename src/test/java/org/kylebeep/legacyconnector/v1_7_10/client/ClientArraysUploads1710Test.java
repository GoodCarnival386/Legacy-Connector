package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What a mod uploads must end up in the memory copy, whatever kind of buffer it comes in: a star mesh given as doubles was not drawn at all. */
class ClientArraysUploads1710Test {
    private static final int ARRAY = 0x8892;
    private static final Set<Class<?>> KINDS = Set.of(ByteBuffer.class, ShortBuffer.class, IntBuffer.class, FloatBuffer.class, DoubleBuffer.class);
    private int buffer;

    @BeforeEach
    void bind() {
        buffer = ClientArrays.genBuffer();
        ClientArrays.bind(ARRAY, buffer);
    }

    @AfterEach
    void delete() {
        ClientArrays.deleteBuffer(buffer);
        ClientArrays.bind(ARRAY, 0);
    }

    /** A form the shim leaves out is LWJGL's own by inheritance, and writes into whatever buffer the driver has bound. */
    @Test
    void noFormReachesTheDriverByInheritance() throws Exception {
        ClassLoader loader = getClass().getClassLoader();
        Class<?> lwjgl = Class.forName("org.lwjgl.opengl.GL15", false, loader);
        List<String> left = new ArrayList<>();
        int seen = 0;
        for (String version : List.of("v1_7_10", "v1_12_2")) {
            Class<?> shim = Class.forName("legacyconnector." + version + ".org.lwjgl.opengl.GL15", false, loader);
            for (Method m : lwjgl.getDeclaredMethods()) {
                if (!Set.of("glBufferData", "glBufferSubData", "glGetBufferSubData").contains(m.getName())) continue;
                boolean old = false;
                for (Class<?> p : m.getParameterTypes()) old |= KINDS.contains(p);
                if (!old) continue;
                seen++;
                if (shim.getMethod(m.getName(), m.getParameterTypes()).getDeclaringClass() == lwjgl) left.add(version + " " + m);
            }
        }
        assertEquals(30, seen);
        assertEquals(List.of(), left);
    }

    @Test
    void doublesAndShortsAreKept() {
        assertTrue(ClientArrays.data(ARRAY, DoubleBuffer.wrap(new double[] {1.5, -2, 100})));
        double[] doubles = new double[3];
        assertTrue(ClientArrays.read(ARRAY, 0, DoubleBuffer.wrap(doubles)));
        assertArrayEquals(new double[] {1.5, -2, 100}, doubles);
        assertTrue(ClientArrays.data(ARRAY, ShortBuffer.wrap(new short[] {7, -8})));
        short[] shorts = new short[2];
        assertTrue(ClientArrays.read(ARRAY, 0, ShortBuffer.wrap(shorts)));
        assertArrayEquals(new short[] {7, -8}, shorts);
    }

    @Test
    void aPartIsChangedWhereItLies() {
        ClientArrays.data(ARRAY, FloatBuffer.wrap(new float[] {1, 2, 3, 4}));
        FloatBuffer part = FloatBuffer.wrap(new float[] {9, 20, 30});
        part.position(1);
        assertTrue(ClientArrays.write(ARRAY, 4, part));
        assertEquals(1, part.position());
        FloatBuffer all = FloatBuffer.allocate(4);
        ClientArrays.read(ARRAY, 0, all);
        assertEquals(0, all.position());
        assertArrayEquals(new float[] {1, 20, 30, 4}, all.array());
        assertTrue(ClientArrays.write(ARRAY, 12, FloatBuffer.wrap(new float[] {40, 50})), "what reaches past the end is left out");
        ClientArrays.read(ARRAY, 0, all);
        assertArrayEquals(new float[] {1, 20, 30, 40}, all.array());
    }

    @Test
    void aRealBufferIsTheDriversOwn() {
        ClientArrays.bind(ARRAY, 0);
        Buffer data = IntBuffer.wrap(new int[1]);
        assertFalse(ClientArrays.write(ARRAY, 0, data));
        assertFalse(ClientArrays.read(ARRAY, 0, data));
    }
}

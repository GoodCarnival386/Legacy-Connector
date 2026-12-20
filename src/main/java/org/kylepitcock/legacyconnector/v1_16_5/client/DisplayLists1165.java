package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;
import org.lwjgl.system.MemoryUtil;

/**
 * GL 1.x display lists from a 1.16 mod's raw calls ({@code GL11.glGenLists}, {@code glNewList}, {@code glEndList}, {@code glCallList},
 * {@code glDeleteLists}): gone from the core profile, where LWJGL aborted the JVM at the first call. A list records the draws made while it is
 * compiled: immediate-mode batches ({@link Immediate1165}) and tesselator draws ({@code Tessellator.draw()}), with their vertices; calling the list
 * draws them again under the state of the call (matrices, shader colour, render state), as GL replays a list's vertices. With
 * {@code GL_COMPILE_AND_EXECUTE} the draws also happen while compiling. State changes made while compiling (colour, matrices, switches) take effect
 * at once and are not recorded. Render thread only.
 */
public final class DisplayLists1165 {
    private DisplayLists1165() {}

    static final int GL_COMPILE = 0x1300, GL_COMPILE_AND_EXECUTE = 0x1301;

    /** One recorded draw. */
    interface Entry {
        void draw();
    }

    /** A tesselator draw: its format, mode and vertex bytes. */
    record Mesh(VertexFormat format, VertexFormat.Mode mode, int vertices, byte[] bytes) implements Entry {
        @Override
        public void draw() {
            try (ByteBufferBuilder memory = new ByteBufferBuilder(bytes.length)) {
                long to = memory.reserve(bytes.length);
                MemoryUtil.memByteBuffer(to, bytes.length).put(bytes);
                MeshData mesh = new MeshData(memory.build(),
                        new MeshData.DrawState(format, vertices, mode.indexCount(vertices), mode, VertexFormat.IndexType.least(vertices)));
                BufferUploader.drawWithShader(mesh);
            }
        }
    }

    record Batch(Immediate1165.Batch batch) implements Entry {
        @Override
        public void draw() {
            Immediate1165.draw(batch);
        }
    }

    private static final Map<Integer, List<Entry>> LISTS = new HashMap<>();
    private static int next = 1;
    private static int compiling;
    private static boolean execute;
    private static List<Entry> recording;

    /** {@code glGenLists(range)}: the first of {@code range} new consecutive names (0 for a range below 1, as GL). */
    public static int glGenLists(int range) {
        if (range < 1) return 0;
        int first = next;
        next += range;
        for (int i = 0; i < range; i++) LISTS.put(first + i, List.of());
        return first;
    }

    public static void glNewList(int list, int mode) {
        if (list == 0 || recording != null) return; // GL_INVALID_VALUE / GL_INVALID_OPERATION: no effect
        compiling = list;
        execute = mode == GL_COMPILE_AND_EXECUTE;
        recording = new ArrayList<>();
        if (list >= next) next = list + 1;
    }

    public static void glEndList() {
        if (recording == null) return;
        LISTS.put(compiling, List.copyOf(recording));
        recording = null;
        compiling = 0;
    }

    public static void glCallList(int list) {
        List<Entry> entries = LISTS.get(list);
        if (entries == null) return;
        if (recording != null) {
            recording.addAll(entries); // a list called while compiling another is part of it
            if (!execute) return;
        }
        for (Entry e : entries) e.draw();
    }

    public static void glDeleteLists(int list, int range) {
        for (int i = 0; i < range; i++) LISTS.remove(list + i);
    }

    public static boolean glIsList(int list) {
        return LISTS.containsKey(list);
    }

    /** Whether a list is being compiled. */
    public static boolean compiling() {
        return recording != null;
    }

    /** An immediate-mode batch ended: true when a list being compiled with {@code GL_COMPILE} took it (it is not drawn now). */
    static boolean record(Immediate1165.Batch batch) {
        if (recording == null) return false;
        recording.add(new Batch(batch));
        return !execute;
    }

    /** {@code Tessellator.draw()}: recorded into the list being compiled, drawn now unless the list is {@code GL_COMPILE}. */
    public static void tesselatorEnd(Tesselator tesselator) {
        if (recording == null) {
            CompatBufferBuilder.end(tesselator);
            return;
        }
        MeshData mesh = CompatBufferBuilder.of(tesselator).end();
        if (mesh == null) return;
        MeshData.DrawState state = mesh.drawState();
        ByteBuffer vertices = mesh.vertexBuffer();
        byte[] bytes = new byte[vertices.remaining()];
        vertices.duplicate().get(bytes);
        Mesh recorded = new Mesh(state.format(), state.mode(), state.vertexCount(), bytes);
        recording.add(recorded);
        if (execute) BufferUploader.drawWithShader(mesh);
        else mesh.close();
    }
}

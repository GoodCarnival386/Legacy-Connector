package org.kylepitcock.legacyconnector.core.glsl;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import org.kylepitcock.legacyconnector.core.flags.Flags;

/**
 * Off unless {@code legacyconnector.render.uniformCache=true}: the fixed-function programs ({@link FixedFunctionPrograms}) send only the uniforms whose
 * value changed since they last sent them. The game sends every uniform of a program for every batch. Render thread only.
 *
 * <p>A value GL holds is known only under these conditions; when one fails, everything is sent:
 * <ul>
 * <li>the game's own path binds the program inside this very {@code apply()} ({@link #binding}, at the real {@code glUseProgram} call): then the
 * uniforms reach it. A program the game believes bound already may have been replaced by a raw call, so such an apply sends all and remembers nothing;
 * <li>nobody else could write to it: a program left bound ({@code apply()} without the {@code clear()} that unbinds it) may have been written to by
 * anyone, raw calls included, so that window ends every value known ({@link #begin}); so does a uniform call through the game's path that is not the
 * program's own while the window is open, and a raw program bound by a mod ({@link #foreign}).
 * </ul>
 * Not seen: a raw {@code glUniform} made inside the draw call itself, and {@code glProgramUniform}, which needs no bound program.
 */
public final class UniformCache {
    private UniformCache() {}

    public static final boolean ON = Flags.UNIFORM_CACHE.on();
    /** Whether unchanged values are skipped now; what was sent is remembered either way (for comparing both in one game). */
    private static boolean skipping = true;

    /** Values remembered under an older number are not known any more. */
    private static int epoch;
    private static Object applying;
    private static int applyingProgram;
    private static boolean bound, open;

    public static void setSkipping(boolean on) {
        skipping = on;
    }

    /** {@code owner}'s {@code apply()} begins. */
    static void begin(Object owner, int program) {
        if (open) epoch++;
        open = true;
        applying = owner;
        applyingProgram = program;
        bound = false;
    }

    /** The game's path is about to call the real {@code glUseProgram}. */
    public static void binding(int program) {
        if (applying != null) bound = program == applyingProgram;
    }

    static void end() {
        applying = null;
        bound = false;
    }

    /** The program was unbound through the game's path. */
    static void cleared() {
        open = false;
    }

    /** A uniform or program call that is not a cached program's own. */
    public static void foreign() {
        if (applying == null && open) epoch++;
    }

    /** A mod bound a program of its own past the game. */
    public static void rawProgram() {
        epoch++;
        bound = false;
    }

    /** What one uniform of a program last sent. */
    public static final class Sent {
        private int[] bits;
        private int at;
        private boolean known;

        /** Whether the upload of these values can be left out; remembers them when they reach the program. {@code owner}: the program of the uniform. */
        public boolean skip(Object owner, IntBuffer ints, FloatBuffer floats) {
            if (owner == null || owner != applying || !bound) {
                known = false;
                return false;
            }
            int n = ints != null ? ints.capacity() : floats.capacity();
            if (bits == null || bits.length != n) {
                bits = new int[n];
                known = false;
            }
            boolean same = known && at == epoch;
            for (int i = 0; i < n; i++) {
                int v = ints != null ? ints.get(i) : Float.floatToRawIntBits(floats.get(i));
                if (bits[i] != v) {
                    bits[i] = v;
                    same = false;
                }
            }
            known = true;
            at = epoch;
            return same && skipping;
        }
    }

    /** A fixed-function program that tells the cache when it is bound. */
    static final class Program extends ShaderInstance {
        Program(ResourceProvider resources, ResourceLocation name, com.mojang.blaze3d.vertex.VertexFormat format) throws IOException {
            super(resources, name, format);
        }

        @Override
        public void apply() {
            begin(this, getId());
            try {
                super.apply();
            } finally {
                end();
            }
        }

        @Override
        public void clear() {
            super.clear();
            cleared();
        }
    }
}

package org.kylepitcock.legacyconnector.compat.jdk;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Legacy shader objects and programs (GL20 and ARB_shader_objects). Mods create and compile them on loading threads, which have no GL
 * context, in GLSL for the fixed-function pipeline, which the core profile rejects. So the ids handed out are the layer's own: a shader keeps
 * its source, a program its shaders, attribute bindings, uniform names and the values set on them. The first time a program is used on the
 * render thread its shaders are translated ({@link LegacyGlsl}) and a real program is linked; the draw paths that honour a bound legacy program
 * ({@code LegacyProgramDraw}) then draw with it and upload the uniforms the mod set. A program that does not compile or link logs its driver
 * message once and draws as if no program were bound (what the virtual programs always did).
 */
public final class LegacyPrograms {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/GLSL");
    private static final AtomicInteger NEXT = new AtomicInteger(0x20000000);
    public static final int COMPILE_STATUS = 35713, LINK_STATUS = 35714, VALIDATE_STATUS = 35715, OBJECT_COMPILE_STATUS_ARB = 35725,
            OBJECT_LINK_STATUS_ARB = 35714, INFO_LOG_LENGTH = 35716, ATTACHED_SHADERS = 35717, ACTIVE_UNIFORMS = 35718, DELETE_STATUS = 35712,
            SHADER_TYPE = 35663, SHADER_SOURCE_LENGTH = 35720;

    private LegacyPrograms() {}

    static final class Shader {
        final int type;
        volatile String source = "";

        Shader(int type) {
            this.type = type;
        }
    }

    /** A value set with glUniform*: floats or ints, components per element, or a matrix of n x n. */
    record Uniform(float[] f, int[] i, int components, int matrix, boolean transpose) {}

    public static final class Program {
        final int id;
        final List<Integer> shaders = new CopyOnWriteArrayList<>();
        /**
         * The stages and sources the last glLinkProgram saw. GL keeps a linked program's code after its shaders are detached or deleted (mods
         * detach right after linking), so the real program, linked only on first use, is built from these.
         */
        volatile List<Shader> linkedSources = List.of();
        /** Uniform names in the order their (virtual) locations were handed out: location = index. */
        final List<String> names = new CopyOnWriteArrayList<>();
        final Map<String, Integer> locations = new ConcurrentHashMap<>();
        final Map<Integer, Uniform> values = new ConcurrentHashMap<>();
        /** Bumped by every link: a relinked program (a reloaded shader) is translated again. */
        volatile int linked;
        // render thread only: the real programs, one per vertex layout it was drawn with
        final Linked[] layouts = new Linked[LAYOUTS.length];
        int realizedAt = -1;
        boolean failed;
        Map<String, String> renames = Map.of();
        String log = "";
        /** The legacy class that created it (the first caller outside the layer), for the census report. */
        String owner = "?";

        Program(int id) {
            this.id = id;
        }

        int location(String name) {
            return locations.computeIfAbsent(name, n -> {
                synchronized (names) {
                    names.add(n);
                    return names.size() - 1;
                }
            });
        }

    }

    /**
     * Vertex layouts a program is drawn with: the attribute location of each of {@link LegacyGlsl#ATTRIBUTES} (position, UV0, colour, normal, UV2).
     * {@link #LAYOUT_TESSELLATOR}: the format legacy immediate geometry is drawn in (POSITION_TEX_COLOR_NORMAL; no lightmap coordinate).
     * {@link #LAYOUT_BLOCK}: the modern block format of chunk section buffers (position, colour, UV0, UV2, normal).
     */
    public static final int LAYOUT_TESSELLATOR = 0, LAYOUT_BLOCK = 1;
    private static final int[][] LAYOUTS = {{0, 1, 2, 3, 5}, {0, 2, 1, 4, 3}};

    /** A real program linked for one layout, with its uniform locations. */
    public static final class Linked {
        final Program program;
        final int real;
        private final Map<String, Integer> locations = new HashMap<>();

        Linked(Program program, int real) {
            this.program = program;
            this.real = real;
        }

        /** The location of a uniform in the real program, -1 when it has none. */
        int location(String name) {
            Integer cached = locations.get(name);
            if (cached != null) return cached;
            int loc = GL20C.glGetUniformLocation(real, program.renames.getOrDefault(name, name));
            locations.put(name, loc);
            return loc;
        }
    }

    private static final Map<Integer, Shader> SHADERS = new ConcurrentHashMap<>();
    private static final Map<Integer, Program> PROGRAMS = new ConcurrentHashMap<>();
    /** The program legacy code bound (glUseProgram), per the render thread. */
    private static volatile Program current;
    private static final java.util.Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    // ---- the GL20 calls

    public static int createShader(int type) {
        int id = NEXT.getAndIncrement();
        SHADERS.put(id, new Shader(type));
        return id;
    }

    public static void shaderSource(int shader, CharSequence source) {
        Shader s = SHADERS.get(shader);
        if (s != null) s.source = source == null ? "" : source.toString();
    }

    public static void shaderSource(int shader, java.nio.ByteBuffer source) {
        if (source == null) return;
        byte[] b = new byte[source.remaining()];
        source.duplicate().get(b);
        int end = b.length;
        while (end > 0 && b[end - 1] == 0) end--; // LWJGL 2 callers often pass a zero-terminated buffer
        shaderSource(shader, new String(b, 0, end, java.nio.charset.StandardCharsets.UTF_8));
    }

    public static int createProgram() {
        int id = NEXT.getAndIncrement();
        Program p = new Program(id);
        p.owner = caller();
        PROGRAMS.put(id, p);
        return id;
    }

    public static void attach(int program, int shader) {
        Program p = PROGRAMS.get(program);
        if (p != null && SHADERS.containsKey(shader) && !p.shaders.contains(shader)) p.shaders.add(shader);
    }

    public static void detach(int program, int shader) {
        Program p = PROGRAMS.get(program);
        if (p != null) p.shaders.remove((Integer) shader);
    }

    public static void link(int program) {
        Program p = PROGRAMS.get(program);
        if (p == null) return;
        List<Shader> sources = new ArrayList<>();
        for (int id : p.shaders) {
            Shader s = SHADERS.get(id);
            if (s == null) continue;
            Shader copy = new Shader(s.type);
            copy.source = s.source;
            sources.add(copy);
        }
        p.linkedSources = List.copyOf(sources);
        p.linked++;
    }

    public static void use(int program) {
        current = program == 0 ? null : PROGRAMS.get(program);
    }

    public static void deleteShader(int shader) {
        // a shader attached to a program stays until the program is gone (GL keeps it while attached)
        for (Program p : PROGRAMS.values()) if (p.shaders.contains(shader)) return;
        SHADERS.remove(shader);
    }

    public static void deleteProgram(int program) {
        Program p = PROGRAMS.remove(program);
        if (p == null) return;
        if (current == p) current = null;
        for (int i = 0; i < p.layouts.length; i++) {
            Linked l = p.layouts[i];
            p.layouts[i] = null;
            if (l != null) com.mojang.blaze3d.systems.RenderSystem.recordRenderCall(() -> GL20C.glDeleteProgram(l.real));
        }
    }

    /** The first class on the stack outside the layer's own packages (the mod that made the program). */
    private static String caller() {
        return StackWalker.getInstance().walk(f -> f.map(StackWalker.StackFrame::getClassName)
                .filter(c -> !c.startsWith("org.kylepitcock.legacyconnector.") && !c.startsWith("legacyconnector.")).findFirst().orElse("?"));
    }

    /**
     * The shader census: links every program legacy code has linked so far (all vertex layouts it can be drawn with), the way its first draw
     * would, and writes one line per program (OK or FAILED, the class that made it, its shaders' first lines) to {@code report}, with the
     * driver's message and the translated source of each failure. Programs are otherwise linked only when first drawn, so an effect nobody
     * triggered in a test would hide a translation failure. Render thread. Returns the summary line.
     */
    public static String census(java.nio.file.Path report) {
        com.mojang.blaze3d.systems.RenderSystem.assertOnRenderThread();
        int ok = 0, failed = 0, unlinked = 0;
        StringBuilder out = new StringBuilder(), fails = new StringBuilder();
        List<Program> all = new ArrayList<>(PROGRAMS.values());
        all.sort(java.util.Comparator.comparingInt(p -> p.id));
        for (Program p : all) {
            if (p.linked == 0) {
                unlinked++;
                continue;
            }
            boolean good = true;
            for (int layout = 0; layout < LAYOUTS.length && good; layout++) good = realize(p, layout) != null;
            StringBuilder heads = new StringBuilder();
            for (Shader sh : p.linkedSources) {
                String first = sh.source.strip().lines().filter(l -> !l.isBlank() && !l.startsWith("#version")).findFirst().orElse("");
                heads.append(sh.type == LegacyGlsl.VERTEX ? " vs[" : sh.type == LegacyGlsl.FRAGMENT ? " fs[" : " other[")
                        .append(Integer.toHexString(sh.source.hashCode())).append(' ').append(first.length() > 60 ? first.substring(0, 60) : first).append(']');
            }
            out.append(good ? "OK     " : "FAILED ").append(Integer.toHexString(p.id)).append(' ').append(p.owner).append(heads).append('\n');
            if (good) ok++;
            else {
                failed++;
                fails.append("---- ").append(Integer.toHexString(p.id)).append(' ').append(p.owner).append('\n').append(p.log).append('\n');
            }
        }
        String summary = "GLSL CENSUS: " + (ok + failed) + " legacy programs linked, " + ok + " ok, " + failed + " failed"
                + (unlinked > 0 ? " (" + unlinked + " created but never linked by the mod)" : "");
        try {
            java.nio.file.Files.createDirectories(report.toAbsolutePath().getParent());
            java.nio.file.Files.writeString(report, summary + "\n\n" + out + (fails.length() > 0 ? "\nFailures\n" + fails : ""));
        } catch (java.io.IOException e) {
            LOG.warn("Cannot write {}", report, e);
        }
        LOG.info("{} (report: {})", summary, report);
        return summary;
    }

    /** Deleting through the ARB call, which takes shaders and programs alike. */
    public static void deleteObject(int object) {
        if (PROGRAMS.containsKey(object)) deleteProgram(object);
        else deleteShader(object);
    }

    public static boolean isProgram(int id) {
        return PROGRAMS.containsKey(id);
    }

    public static int uniformLocation(int program, CharSequence name) {
        Program p = PROGRAMS.get(program);
        if (p == null || name == null) return -1;
        String n = name.toString();
        int bracket = n.indexOf('[');
        // "arr[0]" is the array itself (GL answers the same location for both)
        if (bracket > 0 && n.endsWith("[0]")) n = n.substring(0, bracket);
        return p.location(n);
    }

    /**
     * glGetShader/glGetProgram queries. Compile and link status read as success: the real compile happens on the render thread at first use
     * (loading threads have no context), and a failure there is logged and leaves the program unused, as a refused program did in 1.7.10.
     */
    public static int query(int object, int pname) {
        Shader s = SHADERS.get(object);
        Program p = PROGRAMS.get(object);
        return switch (pname) {
            case COMPILE_STATUS, LINK_STATUS, VALIDATE_STATUS -> 1;
            case DELETE_STATUS -> 0;
            case SHADER_TYPE -> s != null ? s.type : 0;
            case SHADER_SOURCE_LENGTH -> s != null ? s.source.length() + 1 : 0;
            case ATTACHED_SHADERS -> p != null ? p.shaders.size() : 0;
            case INFO_LOG_LENGTH -> p != null && !p.log.isEmpty() ? p.log.length() + 1 : 0;
            default -> 0;
        };
    }

    public static String infoLog(int object) {
        Program p = PROGRAMS.get(object);
        return p != null ? p.log : "";
    }

    // ---- uniforms (on the program legacy code bound, as GL sets them)

    static void uniform(int location, float[] f, int components) {
        Program p = current;
        if (p != null && location >= 0) p.values.put(location, new Uniform(f, null, components, 0, false));
    }

    static void uniform(int location, int[] i, int components) {
        Program p = current;
        if (p != null && location >= 0) p.values.put(location, new Uniform(null, i, components, 0, false));
    }

    static void uniformMatrix(int location, boolean transpose, FloatBuffer data, int size) {
        Program p = current;
        if (p == null || location < 0 || data == null) return;
        float[] f = new float[data.remaining()];
        data.duplicate().get(f);
        p.values.put(location, new Uniform(f, null, size * size, size, transpose));
    }

    static float[] floats(FloatBuffer b) {
        float[] f = new float[b == null ? 0 : b.remaining()];
        if (b != null) b.duplicate().get(f);
        return f;
    }

    static int[] ints(IntBuffer b) {
        int[] i = new int[b == null ? 0 : b.remaining()];
        if (b != null) b.duplicate().get(i);
        return i;
    }

    // ---- the render side

    /**
     * The program legacy code bound, ready to draw with in the given vertex layout (translated and linked on first use), or null for none or
     * one that failed.
     */
    public static Linked active(int layout) {
        Program p = current;
        if (p == null || !com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) return null;
        return realize(p, layout);
    }

    /** GL_CURRENT_PROGRAM as legacy code sees it: the id of the program it bound, 0 for none. */
    public static int currentId() {
        Program p = current;
        return p == null ? 0 : p.id;
    }

    /** Whether legacy code has a program bound at all (before it is realized). */
    public static boolean bound() {
        return current != null;
    }

    private static Linked realize(Program p, int layout) {
        int linked = p.linked;
        if (p.realizedAt != linked) {
            // relinked (or first use): every layout is linked again from the current sources
            p.realizedAt = linked;
            p.failed = false;
            for (int i = 0; i < p.layouts.length; i++) {
                if (p.layouts[i] != null) GL20C.glDeleteProgram(p.layouts[i].real);
                p.layouts[i] = null;
            }
        }
        if (p.failed) return null;
        Linked l = p.layouts[layout];
        if (l != null) return l;
        int real = link(p, LAYOUTS[layout]);
        if (real == 0) {
            p.failed = true;
            return null;
        }
        return p.layouts[layout] = new Linked(p, real);
    }

    private static int link(Program p, int[] locations) {
        List<Shader> vertex = new ArrayList<>(), fragment = new ArrayList<>();
        for (Shader s : p.linkedSources) {
            if (s.type == LegacyGlsl.VERTEX) vertex.add(s);
            else if (s.type == LegacyGlsl.FRAGMENT) fragment.add(s);
            // geometry and tessellation stages of 1.7.10 mods were ARB/EXT extensions on GLSL 1.20: not translated, the stage is left out
        }
        if (vertex.isEmpty() && fragment.isEmpty()) return 0;
        Map<String, String> renames = new HashMap<>();
        List<Integer> compiled = new ArrayList<>();
        int program = GL20C.glCreateProgram();
        boolean ok = true;
        StringBuilder log = new StringBuilder();
        try {
            if (vertex.isEmpty()) ok = compile(program, LegacyGlsl.DEFAULT_VERTEX, LegacyGlsl.VERTEX, renames, compiled, log);
            for (Shader s : vertex) ok &= compile(program, s.source, LegacyGlsl.VERTEX, renames, compiled, log);
            if (fragment.isEmpty()) ok &= compile(program, LegacyGlsl.DEFAULT_FRAGMENT, LegacyGlsl.FRAGMENT, renames, compiled, log);
            for (Shader s : fragment) ok &= compile(program, s.source, LegacyGlsl.FRAGMENT, renames, compiled, log);
            if (ok) {
                for (int i = 0; i < LegacyGlsl.ATTRIBUTES.length; i++) GL20C.glBindAttribLocation(program, locations[i], LegacyGlsl.ATTRIBUTES[i]);
                GL30C.glBindFragDataLocation(program, 0, LegacyGlsl.FRAG_OUT);
                GL20C.glLinkProgram(program);
                if (GL20C.glGetProgrami(program, LINK_STATUS) == 0) {
                    ok = false;
                    log.append("link: ").append(GL20C.glGetProgramInfoLog(program)).append('\n');
                }
            }
        } finally {
            for (int s : compiled) {
                GL20C.glDetachShader(program, s);
                GL20C.glDeleteShader(s);
            }
        }
        p.log = log.toString();
        if (!ok) {
            GL20C.glDeleteProgram(program);
            String key = Integer.toHexString(p.log.hashCode());
            if (LOGGED.add(key)) LOG.warn("A legacy shader program could not be translated for the core profile; it draws as without a program:\n{}", p.log);
            return 0;
        }
        p.renames = Map.copyOf(renames);
        return program;
    }

    private static boolean compile(int program, String source, int type, Map<String, String> renames, List<Integer> compiled, StringBuilder log) {
        LegacyGlsl.Result r = LegacyGlsl.translate(source, type);
        renames.putAll(r.renames());
        int shader = GL20C.glCreateShader(type);
        GL20C.glShaderSource(shader, r.source());
        GL20C.glCompileShader(shader);
        compiled.add(shader);
        GL20C.glAttachShader(program, shader);
        if (GL20C.glGetShaderi(shader, COMPILE_STATUS) != 0) return true;
        log.append(type == LegacyGlsl.VERTEX ? "vertex" : "fragment").append(": ").append(GL20C.glGetShaderInfoLog(shader)).append('\n');
        String[] lines = r.source().split("\n");
        // the translated source with line numbers, as far as it is short enough to read
        for (int i = 0; i < Math.min(lines.length, 400); i++) log.append(String.format("%4d  %s%n", i + 1, lines[i]));
        return false;
    }

    /**
     * Binds the real program and sets its uniforms: the fixed-function matrices the translation turned into uniforms, the fog, and every value
     * legacy code set. The caller draws, then calls {@link #unbind}.
     */
    public static void bind(Linked l, org.joml.Matrix4f modelView, org.joml.Matrix4f projection, org.joml.Matrix4f texture, float alphaRef) {
        Program p = l.program;
        GL20C.glUseProgram(l.real);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer m = stack.mallocFloat(16);
            int loc = l.location("lc_ModelViewMat");
            if (loc >= 0) GL20C.glUniformMatrix4fv(loc, false, modelView.get(m));
            loc = l.location("lc_ProjMat");
            if (loc >= 0) GL20C.glUniformMatrix4fv(loc, false, projection.get(m));
            loc = l.location("lc_TextureMat");
            if (loc >= 0) {
                FloatBuffer all = stack.mallocFloat(16 * LegacyGlsl.TEX_UNITS);
                org.joml.Matrix4f id = new org.joml.Matrix4f();
                for (int i = 0; i < LegacyGlsl.TEX_UNITS; i++) (i == 0 && texture != null ? texture : i == 1 ? LIGHTMAP_MATRIX : id).get(16 * i, all);
                GL20C.glUniformMatrix4fv(loc, false, all);
            }
            loc = l.location("lc_AlphaRef");
            if (loc >= 0) GL20C.glUniform1f(loc, alphaRef);
            float[] fog = com.mojang.blaze3d.systems.RenderSystem.getShaderFogColor();
            loc = l.location("lc_Fog.color");
            if (loc >= 0) GL20C.glUniform4f(loc, fog[0], fog[1], fog[2], fog[3]);
            float start = com.mojang.blaze3d.systems.RenderSystem.getShaderFogStart(), end = com.mojang.blaze3d.systems.RenderSystem.getShaderFogEnd();
            loc = l.location("lc_Fog.start");
            if (loc >= 0) GL20C.glUniform1f(loc, start);
            loc = l.location("lc_Fog.end");
            if (loc >= 0) GL20C.glUniform1f(loc, end);
            loc = l.location("lc_Fog.scale");
            if (loc >= 0) GL20C.glUniform1f(loc, end > start ? 1.0F / (end - start) : 0.0F);
            for (Map.Entry<Integer, Uniform> e : p.values.entrySet()) {
                int index = e.getKey();
                if (index >= p.names.size()) continue;
                int real = l.location(p.names.get(index));
                if (real < 0) continue;
                upload(real, e.getValue(), stack);
            }
        }
    }

    /** 1.7.10's lightmap texture matrix (unit 1): lightmap coordinates 0..240 to texture space, the centre of each texel. */
    private static final org.joml.Matrix4f LIGHTMAP_MATRIX = new org.joml.Matrix4f().translation(8.0F / 256.0F, 8.0F / 256.0F, 8.0F / 256.0F)
            .scale(1.0F / 256.0F);

    private static void upload(int loc, Uniform u, MemoryStack stack) {
        if (u.matrix() > 0) {
            FloatBuffer b = stack.floats(u.f());
            switch (u.matrix()) {
                case 2 -> GL20C.glUniformMatrix2fv(loc, u.transpose(), b);
                case 3 -> GL20C.glUniformMatrix3fv(loc, u.transpose(), b);
                default -> GL20C.glUniformMatrix4fv(loc, u.transpose(), b);
            }
        } else if (u.f() != null) {
            FloatBuffer b = stack.floats(u.f());
            switch (u.components()) {
                case 1 -> GL20C.glUniform1fv(loc, b);
                case 2 -> GL20C.glUniform2fv(loc, b);
                case 3 -> GL20C.glUniform3fv(loc, b);
                default -> GL20C.glUniform4fv(loc, b);
            }
        } else {
            IntBuffer b = stack.ints(u.i());
            switch (u.components()) {
                case 1 -> GL20C.glUniform1iv(loc, b);
                case 2 -> GL20C.glUniform2iv(loc, b);
                case 3 -> GL20C.glUniform3iv(loc, b);
                default -> GL20C.glUniform4iv(loc, b);
            }
        }
    }

    /** Leaves the program: the modern shader cache is reset, so the next modern shader binds itself again. */
    public static void unbind() {
        var any = net.minecraft.client.renderer.GameRenderer.getPositionTexShader();
        if (any != null) any.clear();
        else GL20C.glUseProgram(0);
    }
}

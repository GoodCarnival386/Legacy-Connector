package org.kylebeep.legacyconnector.core.glsl;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.shaders.AbstractUniform;
import java.io.IOException;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * A program of {@code shaders/program/<name>.json} a legacy mod draws things of the world with ({@code ShaderManager.useShader()} around a
 * Tessellator draw): its vertex stage reads the fixed-function matrices ({@code gl_ModelViewMatrix}), which the game's own class for these files knows nothing of, and the
 * draw between {@code useShader} and {@code endShader} has to go through it. Such a file becomes one of the {@link LegacyPrograms}; a post-processing program (it brings its
 * own {@code ProjMat}) stays with the game's class.
 */
public final class JsonProgram {
    private static final Pattern FIXED_FUNCTION = Pattern.compile("\\b(gl_(Vertex|Color|Normal|NormalMatrix|MultiTexCoord\\d|ModelView\\w*|Projection\\w*|TextureMatrix)|ftransform)\\b");

    /** Reads a text file of the resources ({@code midnight}, {@code shaders/program/rift.vsh}); throws when it is not there. */
    public interface Files {
        String read(String namespace, String path) throws IOException;
    }

    private final int id;
    private final boolean cull;
    private final JsonBlend blend;
    private final List<String> samplers = new ArrayList<>();
    private final Map<String, Value> uniforms = new LinkedHashMap<>();

    private JsonProgram(int id, JsonObject json) {
        this.id = id;
        this.cull = !json.has("cull") || json.get("cull").getAsBoolean();
        this.blend = JsonBlend.of(json);
        for (JsonElement s : list(json, "samplers")) samplers.add(s.getAsJsonObject().get("name").getAsString());
        for (JsonElement u : list(json, "uniforms")) {
            JsonObject o = u.getAsJsonObject();
            Value v = new Value(o.get("name").getAsString(), o.get("type").getAsString(), o.get("count").getAsInt(), list(o, "values"));
            uniforms.put(v.name, v);
        }
    }

    private static JsonArray list(JsonObject o, String key) {
        return o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
    }

    /** The program of that name, or null when its vertex stage reads nothing of the fixed-function state (or programs are switched off). */
    public static JsonProgram load(Files files, String name) throws IOException {
        if (!LegacyPrograms.enabled()) return null;
        JsonObject json = JsonParser.parseString(read(files, name, ".json")).getAsJsonObject();
        String vertex = read(files, json.get("vertex").getAsString(), ".vsh");
        if (!FIXED_FUNCTION.matcher(vertex.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ")).find()) return null;
        String fragment = read(files, json.get("fragment").getAsString(), ".fsh");
        int program = LegacyPrograms.createProgram();
        for (int type : new int[] {LegacyPrograms.VERTEX_SHADER, LegacyPrograms.FRAGMENT_SHADER}) {
            int shader = LegacyPrograms.createShader(type);
            LegacyPrograms.shaderSource(shader, type == LegacyPrograms.VERTEX_SHADER ? vertex : fragment);
            LegacyPrograms.compileShader(shader);
            LegacyPrograms.attach(program, shader);
        }
        LegacyPrograms.link(program);
        return new JsonProgram(program, json);
    }

    private static String read(Files files, String name, String ending) throws IOException {
        int colon = name.indexOf(':');
        return files.read(colon < 0 ? "minecraft" : name.substring(0, colon), "shaders/program/" + name.substring(colon + 1) + ending);
    }

    public int id() {
        return id;
    }

    /** Whether the file asks for face culling (it does unless it says no). */
    public boolean cull() {
        return cull;
    }

    /** Sets the blending the file asks for (off when it asks for none), before the program is bound. */
    public void blend(JsonBlend.Gl gl) {
        blend.apply(gl);
    }

    /** The samplers in the file's order: the n-th reads texture unit n. */
    public List<String> samplers() {
        return samplers;
    }

    public AbstractUniform uniform(String name) {
        return uniforms.get(name);
    }

    /** Binds the program and hands it its samplers' units and the values set so far. */
    public void use() {
        LegacyPrograms.use(id);
        for (int i = 0; i < samplers.size(); i++) LegacyPrograms.uniformI(LegacyPrograms.uniformLocation(id, samplers.get(i)), 1, i);
        for (Value v : uniforms.values()) v.upload();
    }

    public void end() {
        LegacyPrograms.use(0);
    }

    public void delete() {
        LegacyPrograms.deleteProgram(id);
    }

    /** A uniform of the file: keeps what the mod sets until the program is used; the file's type and count decide what is sent (ShaderUniform.upload). */
    private final class Value extends AbstractUniform {
        final String name;
        private final boolean whole;
        /** The side of a matrix, 0 for a number or vector. */
        private final int matrix;
        private final int count;
        private final float[] floats = new float[16];
        private final int[] ints = new int[4];

        Value(String name, String type, int count, JsonArray values) {
            this.name = name;
            this.whole = type.equals("int");
            this.matrix = !type.startsWith("matrix") ? 0 : type.endsWith("2x2") ? 2 : type.endsWith("3x3") ? 3 : 4;
            this.count = count;
            for (int i = 0; i < Math.min(count, 16) && values.size() > 0; i++) {
                float v = values.get(values.size() == 1 ? 0 : Math.min(i, values.size() - 1)).getAsFloat();
                floats[i] = v;
                if (i < 4) ints[i] = (int) v;
            }
        }

        void upload() {
            int location = LegacyPrograms.uniformLocation(id, name);
            if (location < 0) return;
            if (matrix > 0) LegacyPrograms.uniformMatrix(location, matrix, true, FloatBuffer.wrap(floats, 0, matrix * matrix));
            else if (count < 1 || count > 4) return;
            else if (whole) LegacyPrograms.uniformI(location, count, java.util.Arrays.copyOf(ints, count));
            else LegacyPrograms.uniformF(location, count, java.util.Arrays.copyOf(floats, count));
        }

        private void put(float... values) {
            System.arraycopy(values, 0, floats, 0, Math.min(values.length, floats.length));
        }

        private void put(int... values) {
            System.arraycopy(values, 0, ints, 0, values.length);
        }

        @Override public void set(float x) { put(x); }
        @Override public void set(float x, float y) { put(x, y); }
        @Override public void set(float x, float y, float z) { put(x, y, z); }
        @Override public void set(float x, float y, float z, float w) { put(x, y, z, w); }
        @Override public void setSafe(float x, float y, float z, float w) { put(x, y, z, w); }
        @Override public void set(int x) { put(x); }
        @Override public void set(int x, int y) { put(x, y); }
        @Override public void set(int x, int y, int z) { put(x, y, z); }
        @Override public void set(int x, int y, int z, int w) { put(x, y, z, w); }
        @Override public void setSafe(int x, int y, int z, int w) { put(x, y, z, w); }
        @Override public void set(float[] values) { put(values); }

        @Override public void setMat4x4(float m00, float m01, float m02, float m03, float m10, float m11, float m12, float m13, float m20, float m21, float m22, float m23,
                float m30, float m31, float m32, float m33) {
            put(m00, m01, m02, m03, m10, m11, m12, m13, m20, m21, m22, m23, m30, m31, m32, m33);
        }
    }
}

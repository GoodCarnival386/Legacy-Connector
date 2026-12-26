package org.kylebeep.legacyconnector.core.glsl;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A program file whose vertex stage reads the fixed-function matrices is one of the layer's programs, so the draw after useShader goes through it. */
class JsonProgramTest {
    private static final Map<String, String> FILES = Map.of(
            "testmod:shaders/program/rift.json", "{\"vertex\":\"testmod:rift\",\"fragment\":\"testmod:rift\",\"attributes\":[\"Position\"],\"samplers\":[{\"name\":\"Noise\"}],"
                    + "\"uniforms\":[{\"name\":\"Time\",\"type\":\"float\",\"count\":1,\"values\":[0]},{\"name\":\"Mode\",\"type\":\"int\",\"count\":1,\"values\":[7]},"
                    + "{\"name\":\"points[1]\",\"type\":\"float\",\"count\":2,\"values\":[0,0]}]}",
            "testmod:shaders/program/rift.vsh", "#version 120\nattribute vec4 Position;\nvarying vec4 seen;\nvoid main() { seen = gl_ModelViewMatrix * Position; gl_Position = gl_ProjectionMatrix * seen; }\n",
            "testmod:shaders/program/rift.fsh", "#version 120\nuniform vec2 points[2];\nuniform float Time;\nuniform int Mode;\nuniform sampler2D Noise;\nvarying vec4 seen;\n"
                    + "void main() { gl_FragColor = texture2D(Noise, points[1] + seen.xy * Time) * float(Mode); }\n",
            "minecraft:shaders/program/post.json", "{\"vertex\":\"post\",\"fragment\":\"post\"}",
            "minecraft:shaders/program/post.vsh", "#version 120\nattribute vec4 Position;\nuniform mat4 ProjMat;\n// not gl_ModelViewMatrix\nvoid main() { gl_Position = ProjMat * Position; }\n");

    private static String read(String namespace, String path) throws IOException {
        String text = FILES.get(namespace + ":" + path);
        if (text == null) throw new FileNotFoundException(path);
        return text;
    }

    private static void current(LegacyPrograms.Program p) throws ReflectiveOperationException {
        var field = LegacyPrograms.class.getDeclaredField("current");
        field.setAccessible(true);
        field.set(null, p);
    }

    @Test
    void aPostProcessingProgramStaysWithTheGame() throws IOException {
        assertNull(JsonProgram.load(JsonProgramTest::read, "post"));
    }

    @Test
    void aWorldProgramTranslatesAndGetsItsUnitsAndValues() throws Exception {
        JsonProgram p = JsonProgram.load(JsonProgramTest::read, "testmod:rift");
        assertNotNull(p);
        assertEquals(List.of("Noise"), p.samplers());
        assertTrue(p.cull());
        assertNull(p.uniform("Absent"));
        LegacyPrograms.Program program = LegacyPrograms.program(p.id());
        assertTrue(program.usable(), "the two stages translate and link");
        assertFalse(program.translated.vertex().contains("gl_ModelViewMatrix"));
        p.uniform("Time").set(2.5F);
        p.uniform("points[1]").set(0.25F, 0.75F);
        current(program);
        try {
            p.use();
            assertEquals(0, program.values.get(LegacyPrograms.uniformLocation(p.id(), "Noise")).i[0]);
            assertEquals(2.5F, program.values.get(LegacyPrograms.uniformLocation(p.id(), "Time")).f[0]);
            assertArrayEquals(new float[] {0.25F, 0.75F}, program.values.get(LegacyPrograms.uniformLocation(p.id(), "points[1]")).f);
            assertEquals(7, program.values.get(LegacyPrograms.uniformLocation(p.id(), "Mode")).i[0], "the file's own value until the mod sets one");
            p.uniform("Mode").setSafe(3, 0, 0, 0);
            p.use();
            assertEquals(3, program.values.get(LegacyPrograms.uniformLocation(p.id(), "Mode")).i[0]);
        } finally {
            current(null);
            p.delete();
        }
    }

    private static JsonBlend blend(String json) {
        return JsonBlend.of(com.google.gson.JsonParser.parseString(json).getAsJsonObject());
    }

    /** {@code JsonBlendingMode}: what a file asks for, and only the calls a change needs. */
    @Test
    void theBlendOfTheFileIsSet() {
        var calls = new java.util.ArrayList<String>();
        var gl = new JsonBlend.Gl() {
            @Override
            public void blend(boolean on) {
                calls.add("blend " + on);
            }

            @Override
            public void equation(int equation) {
                calls.add("equation " + equation);
            }

            @Override
            public void function(int src, int dst) {
                calls.add(src + " " + dst);
            }

            @Override
            public void functions(int src, int dst, int srcAlpha, int dstAlpha) {
                calls.add(src + " " + dst + " " + srcAlpha + " " + dstAlpha);
            }
        };
        JsonBlend.forget();
        try {
            blend("{\"blend\":{\"func\":\"add\",\"srcrgb\":\"srcalpha\",\"dstrgb\":\"1-srcalpha\"}}").apply(gl);
            assertEquals(List.of("blend true", "equation 32774", "770 771"), calls);
            calls.clear();
            blend("{\"blend\":{\"srcrgb\":\"src_alpha\",\"dstrgb\":\"one_minus_src_alpha\"}}").apply(gl);
            assertEquals(List.of(), calls, "the same mode");
            blend("{\"blend\":{\"func\":\"reverse_subtract\",\"srcrgb\":\"one\",\"dstrgb\":\"one\",\"dstalpha\":\"zero\"}}").apply(gl);
            assertEquals(List.of("equation 32779", "1 1 1 0"), calls);
            calls.clear();
            blend("{}").apply(gl);
            blend("{\"blend\":{\"func\":\"add\",\"srcrgb\":\"one\",\"dstrgb\":\"zero\"}}").apply(gl);
            assertEquals(List.of("blend false"), calls);
        } finally {
            JsonBlend.forget();
        }
    }
}

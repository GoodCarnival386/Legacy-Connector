package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class LegacyGlslTest {
    /** Fixed-function built-ins the core profile does not have: none may survive a translation. */
    private static final Pattern REMOVED = Pattern.compile("\\bgl_(Vertex|Color|MultiTexCoord\\d|Normal|ModelView\\w*|Projection\\w*|TextureMatrix|NormalMatrix"
            + "|FrontColor|BackColor|TexCoord|FragColor|FragData|FogFragCoord|Fog|LightSource|FrontMaterial)\\b|\\btexture2D\\s*\\(|\\bvarying\\b|\\battribute\\b|\\bftransform\\b");

    private static String code(String translated) {
        // the code without comments: comments keep the original words
        return translated.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    @Test
    void vertexShaderUsesAttributesAndMatrixUniforms() {
        String src = "#version 120\nvarying vec2 uv;\nvoid main() {\n    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;\n"
                + "    uv = vec2(gl_MultiTexCoord0);\n    gl_FrontColor = gl_Color;\n    vec3 n = gl_NormalMatrix * gl_Normal;\n}\n";
        String out = LegacyGlsl.translate(src, LegacyGlsl.VERTEX).source();
        assertTrue(out.startsWith("#version 150\n"), out);
        assertFalse(REMOVED.matcher(code(out)).find(), out);
        assertTrue(out.contains("out vec2 uv;"), out);
        assertTrue(out.contains("(lc_ProjMat * lc_ModelViewMat) * vec4(lc_Position, 1.0)"), out);
        assertTrue(out.contains("vec2(vec4(lc_UV0, 0.0, 1.0))"), out);
        assertTrue(out.contains("in vec3 lc_Position;"), out);
        assertEquals(1, count(out, "#version"));
    }

    @Test
    void fragmentShaderGetsOutputAndTextureLookups() {
        String src = "#version 120\nuniform sampler2D tex;\nvarying vec2 uv;\nvoid main() {\n    vec4 c = texture2D(tex, uv) * gl_Color;\n"
                + "    gl_FragColor = vec4(c.rgb, texture2DProj(tex, vec3(uv, 1.0)).a);\n}\n";
        String out = LegacyGlsl.translate(src, LegacyGlsl.FRAGMENT).source();
        assertFalse(REMOVED.matcher(code(out)).find(), out);
        assertTrue(out.contains("in vec2 uv;"), out);
        assertTrue(out.contains("texture(tex, uv) * lc_FrontColor"), out);
        assertTrue(out.contains("lc_FragData[0] = "), out);
        assertTrue(out.contains("textureProj(tex"), out);
        assertTrue(out.contains("in vec4 lc_FrontColor;"), out);
        assertTrue(out.contains("out vec4 lc_FragData[4];"), out);
        // the shader's main runs inside the alpha test
        assertTrue(out.contains("void lc_main()"), out);
        assertTrue(out.contains("lc_main();\n    if (lc_AlphaRef >= 0.0"), out);
        // a fragment stage reads only the varyings it uses
        assertFalse(out.contains("in vec4 lc_BackColor;"), out);
    }

    @Test
    void identifiersThatBecameKeywordsAreRenamed() {
        String src = "uniform sampler2D texture;\nfloat round(float x) { return floor(x + 0.5); }\nvoid main() {\n"
                + "    gl_FragColor = texture2D(texture, gl_TexCoord[0].st) * round(0.7);\n}\n";
        LegacyGlsl.Result r = LegacyGlsl.translate(src, LegacyGlsl.FRAGMENT);
        String out = r.source();
        assertTrue(out.contains("uniform sampler2D lc_r_texture;"), out);
        assertTrue(out.contains("texture(lc_r_texture, lc_TexCoord[0].st)"), out);
        assertTrue(out.contains("float lc_r_round(float x)"), out);
        assertEquals("lc_r_texture", r.renames().get("texture"));
        assertTrue(out.contains("in vec4 lc_TexCoord[4];"), out);
    }

    @Test
    void builtInTextureFunctionIsNotRenamed() {
        // a shader for old and new GLSL picks the lookup with a macro: texture is the built-in there, not a name of its own
        String src = "uniform sampler2D tex;\n#if __VERSION__ < 130\n#define TEXTURE2D texture2D\n#else\n#define TEXTURE2D texture\n#endif\n"
                + "void main() {\n    gl_FragColor = TEXTURE2D(tex, gl_TexCoord[0].st);\n}\n";
        LegacyGlsl.Result r = LegacyGlsl.translate(src, LegacyGlsl.FRAGMENT);
        assertTrue(r.source().contains("#define TEXTURE2D texture\n"), r.source());
        assertFalse(r.source().contains("lc_r_texture"), r.source());
    }

    @Test
    void builtInOfNewerVersionIsKeptWhenNotDefinedByTheShader() {
        // a shader that calls round() through an extension does not define it: the call stays the built-in
        String out = LegacyGlsl.translate("#extension GL_EXT_gpu_shader4 : require\nvoid main() { gl_FragColor = vec4(round(0.4)); }\n",
                LegacyGlsl.FRAGMENT).source();
        assertTrue(out.contains("vec4(round(0.4))"), out);
        assertTrue(out.startsWith("#version 150\n#extension GL_EXT_gpu_shader4 : enable\n"), out);
    }

    @Test
    void commentsAndNumbersAreLeftAlone() {
        String out = LegacyGlsl.translate("// gl_Vertex in a comment\n/* texture2D( */\nvoid main() { gl_Position = vec4(1.0e5, 0x1F, 2.5, 1.0); }\n",
                LegacyGlsl.VERTEX).source();
        assertTrue(out.contains("// gl_Vertex in a comment"), out);
        assertTrue(out.contains("/* texture2D( */"), out);
        assertTrue(out.contains("vec4(1.0e5, 0x1F, 2.5, 1.0)"), out);
    }

    @Test
    void ftransformAndTexCoordRedeclarationAndNewerSources() {
        String v = LegacyGlsl.translate("varying vec4 gl_TexCoord[2];\nvoid main() { gl_Position = ftransform(); gl_TexCoord[0] = gl_TextureMatrix[0] * gl_MultiTexCoord0; }\n",
                LegacyGlsl.VERTEX).source();
        assertTrue(v.contains("gl_Position = lc_ftransform();"), v);
        assertTrue(v.contains("vec4 lc_ftransform()"), v);
        assertEquals(1, count(v, "lc_TexCoord["  + LegacyGlsl.TEX_UNITS + "]"), v);
        assertTrue(v.contains("lc_TexCoord[0] = lc_TextureMat[0] * vec4(lc_UV0, 0.0, 1.0)"), v);
        assertTrue(LegacyGlsl.translate("void main() { gl_TexCoord[1] = gl_MultiTexCoord1; gl_Position = vec4(0.0); }", LegacyGlsl.VERTEX).source()
                .contains("lc_TexCoord[1] = vec4(vec2(lc_UV2), 0.0, 1.0)"));
        // a 1.30 source already has these keywords: a "flat" qualifier stays one
        String f = LegacyGlsl.translate("#version 130\nflat in int id;\nout vec4 color;\nvoid main() { color = vec4(float(id)); }\n", LegacyGlsl.FRAGMENT).source();
        assertTrue(f.contains("flat in int id;"), f);
    }

    @Test
    void defaultStagesTranslate() {
        assertFalse(REMOVED.matcher(code(LegacyGlsl.translate(LegacyGlsl.DEFAULT_VERTEX, LegacyGlsl.VERTEX).source())).find());
        assertFalse(REMOVED.matcher(code(LegacyGlsl.translate(LegacyGlsl.DEFAULT_FRAGMENT, LegacyGlsl.FRAGMENT).source())).find());
    }

    /**
     * Compiles and links translated shaders with the real driver: every {@code name.vert}/{@code name.frag} pair in the folder named by
     * {@code -Dlegacyconnector.glslDir=...} (a hidden window; skipped without the property).
     */
    @Test
    void compilesWithTheDriver() throws Exception {
        String dir = org.kylepitcock.legacyconnector.core.flags.Flags.GLSL_DIR.get();
        if (dir == null) return;
        List<String> failures = GlslDriverCheck.run(Path.of(dir));
        if (Files.isDirectory(Path.of(dir))) assertTrue(failures.isEmpty(), String.join("\n\n", failures));
    }

    private static int count(String s, String part) {
        int n = 0;
        for (int i = s.indexOf(part); i >= 0; i = s.indexOf(part, i + 1)) n++;
        return n;
    }

    /** The driver check, apart so the class loads without LWJGL's natives when the check is not asked for. */
    static final class GlslDriverCheck {
        static List<String> run(Path dir) throws Exception {
            List<String> failures = new ArrayList<>();
            org.lwjgl.glfw.GLFW.glfwInit();
            org.lwjgl.glfw.GLFW.glfwDefaultWindowHints();
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_VISIBLE, org.lwjgl.glfw.GLFW.GLFW_FALSE);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR, 3);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR, 2);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE, org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE);
            org.lwjgl.glfw.GLFW.glfwWindowHint(org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT, org.lwjgl.glfw.GLFW.GLFW_TRUE);
            long window = org.lwjgl.glfw.GLFW.glfwCreateWindow(16, 16, "glsl check", 0, 0);
            if (window == 0) throw new IllegalStateException("no GL 3.2 core context");
            try {
                org.lwjgl.glfw.GLFW.glfwMakeContextCurrent(window);
                org.lwjgl.opengl.GL.createCapabilities();
                try (var files = Files.list(dir)) {
                    for (Path vert : files.filter(p -> p.toString().endsWith(".vert")).sorted().toList()) {
                        Path frag = Path.of(vert.toString().replaceAll("\\.vert$", ".frag"));
                        if (!Files.exists(frag)) continue;
                        String error = link(Files.readString(vert), Files.readString(frag));
                        if (error != null) failures.add(vert.getFileName() + ": " + error);
                    }
                }
            } finally {
                org.lwjgl.glfw.GLFW.glfwDestroyWindow(window);
                org.lwjgl.glfw.GLFW.glfwTerminate();
            }
            return failures;
        }

        private static String link(String vertex, String fragment) {
            int program = org.lwjgl.opengl.GL20C.glCreateProgram();
            StringBuilder err = new StringBuilder();
            for (int stage = 0; stage < 2; stage++) {
                int type = stage == 0 ? LegacyGlsl.VERTEX : LegacyGlsl.FRAGMENT;
                String src = LegacyGlsl.translate(stage == 0 ? vertex : fragment, type).source();
                int sh = org.lwjgl.opengl.GL20C.glCreateShader(type);
                org.lwjgl.opengl.GL20C.glShaderSource(sh, src);
                org.lwjgl.opengl.GL20C.glCompileShader(sh);
                if (org.lwjgl.opengl.GL20C.glGetShaderi(sh, LegacyPrograms.COMPILE_STATUS) == 0)
                    err.append(stage == 0 ? "vertex: " : "fragment: ").append(org.lwjgl.opengl.GL20C.glGetShaderInfoLog(sh)).append('\n');
                org.lwjgl.opengl.GL20C.glAttachShader(program, sh);
            }
            if (err.isEmpty()) {
                for (int i = 0; i < LegacyGlsl.ATTRIBUTES.length; i++) org.lwjgl.opengl.GL20C.glBindAttribLocation(program, i, LegacyGlsl.ATTRIBUTES[i]);
                org.lwjgl.opengl.GL30C.glBindFragDataLocation(program, 0, LegacyGlsl.FRAG_OUT);
                org.lwjgl.opengl.GL20C.glLinkProgram(program);
                if (org.lwjgl.opengl.GL20C.glGetProgrami(program, LegacyPrograms.LINK_STATUS) == 0)
                    err.append("link: ").append(org.lwjgl.opengl.GL20C.glGetProgramInfoLog(program));
            }
            org.lwjgl.opengl.GL20C.glDeleteProgram(program);
            return err.isEmpty() ? null : err.toString();
        }
    }
}

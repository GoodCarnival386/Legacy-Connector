package org.kylepitcock.legacyconnector.compat.jdk;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Translates legacy GLSL (1.10/1.20, written for the fixed-function pipeline of a compatibility context) into GLSL 1.50 for the core
 * profile the modern game runs on. Generic: it knows the built-in variables, functions and qualifiers that version 1.50 core removed or
 * renamed, never a mod's shaders.
 *
 * <ul>
 *   <li>Vertex inputs ({@code gl_Vertex}, {@code gl_Color}, {@code gl_MultiTexCoord0}, {@code gl_Normal}) become the attributes {@link #ATTRIBUTES}
 *       in that order, the order of the vertex format the draw uses.</li>
 *   <li>Fixed-function matrices become the uniforms {@code lc_ModelViewMat}, {@code lc_ProjMat}, {@code lc_TextureMat[]}, set at every draw;
 *       derived ones (normal matrix, inverses, ftransform) are computed from them.</li>
 *   <li>Built-in varyings ({@code gl_FrontColor}/{@code gl_Color}, {@code gl_TexCoord[]}, {@code gl_FogFragCoord}) become declared ins and outs
 *       of the same size in both stages, so the stages always link.</li>
 *   <li>{@code gl_FragColor}/{@code gl_FragData[]} become an output bound to colour attachment 0, and the fixed-function alpha test (which ran after
 *       the fragment shader in a compatibility context) is kept: the shader's {@code main} runs inside one that discards below {@code lc_AlphaRef}; {@code texture2D} and the other sampler-typed
 *       lookups become the overloaded {@code texture} family; {@code attribute}/{@code varying} become {@code in}/{@code out}.</li>
 *   <li>Lighting, material and fog state become uniform structs of the same shape (lighting reads as zero, fog is set from the game's fog).</li>
 *   <li>User identifiers that 1.50 made keywords or built-ins (a sampler named {@code texture}, a hand-written {@code round}) are renamed;
 *       {@link Result#renames} maps the original uniform names to the new ones for uniform lookups.</li>
 * </ul>
 */
public final class LegacyGlsl {
    public static final int VERTEX = 0x8B31, FRAGMENT = 0x8B30;
    /** The vertex attributes of a translated vertex shader (lc_UV2 is the lightmap coordinate, an integer pair as in the modern block format). */
    public static final String[] ATTRIBUTES = {"lc_Position", "lc_UV0", "lc_Color", "lc_Normal", "lc_UV2"};
    /** Output of a translated fragment shader (an array: gl_FragData[n] is colour attachment n). */
    public static final String FRAG_OUT = "lc_FragData";
    public static final int TEX_UNITS = 4;

    /** A translated stage: the source, and user identifiers renamed (old name to new name). */
    public record Result(String source, Map<String, String> renames) {}

    /** Identifiers 1.50 reserves as keywords that 1.20 code could use as names. */
    private static final Set<String> KEYWORDS_150 = Set.of("texture", "sample", "smooth", "flat", "noperspective", "layout", "patch",
            "subroutine", "precise", "inverse");
    /**
     * Names 1.50 gave built-in functions that legacy shaders used as plain names ({@code uniform sampler2D texture;}): renamed only where the shader
     * declares or defines that name itself. A shader written for both (a {@code #define TEXTURE2D texture} under {@code __VERSION__ >= 130})
     * means the built-in.
     */
    private static final Set<String> FUNCTIONS_150 = Set.of("texture", "inverse");
    /** Built-in functions added after 1.20: renamed only where the shader defines a function of that name itself. */
    private static final Set<String> BUILTINS_AFTER_120 = Set.of("round", "roundEven", "trunc", "sinh", "cosh", "tanh", "asinh", "acosh", "atanh",
            "isnan", "isinf", "determinant", "textureSize", "texelFetch", "textureLod", "textureProj", "textureGrad", "textureOffset",
            "modf", "floatBitsToInt", "intBitsToFloat", "packUnorm2x16", "unpackUnorm2x16", "fma", "frexp", "ldexp", "bitCount");
    /** Legacy sampler lookups and their 1.50 names. */
    private static final Map<String, String> LOOKUPS = Map.ofEntries(Map.entry("texture1D", "texture"), Map.entry("texture2D", "texture"),
            Map.entry("texture3D", "texture"), Map.entry("textureCube", "texture"), Map.entry("shadow1D", "lc_shadow"),
            Map.entry("shadow2D", "lc_shadow"), Map.entry("texture1DProj", "textureProj"), Map.entry("texture2DProj", "textureProj"),
            Map.entry("texture3DProj", "textureProj"), Map.entry("shadow2DProj", "lc_shadowProj"), Map.entry("texture1DLod", "textureLod"),
            Map.entry("texture2DLod", "textureLod"), Map.entry("texture3DLod", "textureLod"), Map.entry("textureCubeLod", "textureLod"),
            Map.entry("texture2DProjLod", "textureProjLod"), Map.entry("texture2DGrad", "textureGrad"), Map.entry("texture2DGradARB", "textureGrad"),
            Map.entry("texture2DLodEXT", "textureLod"), Map.entry("texture2DRect", "texture"), Map.entry("texture2DRectProj", "textureProj"),
            Map.entry("shadow2DLod", "lc_shadowLod"));

    private static final Pattern VERSION = Pattern.compile("(?m)^[ \\t]*#[ \\t]*version[ \\t]*(\\d*)[^\\n]*\\n?");
    /** A legacy shader may size the texture coordinate varyings itself; the translation declares them, so these go. */
    private static final Pattern TEXCOORD_REDECLARED = Pattern.compile("(?m)^[ \\t]*(?:varying|in|out)[ \\t]+vec4[ \\t]+gl_TexCoord[ \\t]*\\[[ \\t]*\\d*[ \\t]*\\][ \\t]*;");
    private static final Pattern EXTENSION = Pattern.compile("(?m)^[ \\t]*#[ \\t]*extension[ \\t]+(\\w+)[ \\t]*:[ \\t]*(\\w+)[^\\n]*\\n?");

    private LegacyGlsl() {}

    /** A pass-through vertex shader in legacy GLSL, for a program that brings only a fragment shader (the fixed-function vertex stage). */
    public static final String DEFAULT_VERTEX = "void main() {\n    gl_Position = ftransform();\n    gl_TexCoord[0] = gl_TextureMatrix[0] * gl_MultiTexCoord0;\n"
            + "    gl_FrontColor = gl_Color;\n    gl_FogFragCoord = length((gl_ModelViewMatrix * gl_Vertex).xyz);\n}\n";
    /** A fixed-function-like fragment shader in legacy GLSL, for a program that brings only a vertex shader. */
    public static final String DEFAULT_FRAGMENT = "uniform sampler2D lc_DefaultTexture;\nvoid main() {\n"
            + "    gl_FragColor = texture2D(lc_DefaultTexture, gl_TexCoord[0].st) * gl_Color;\n}\n";

    public static Result translate(String source, int type) {
        boolean vertex = type == VERTEX;
        String code = source.replace("\r\n", "\n").replace('\r', '\n');
        // directives that must come first, kept in front of the declarations added below
        StringBuilder extensions = new StringBuilder();
        Matcher ext = EXTENSION.matcher(code);
        StringBuffer rest = new StringBuffer();
        while (ext.find()) {
            String behaviour = "require".equals(ext.group(2)) ? "enable" : ext.group(2); // a missing extension must not fail the compile
            extensions.append("#extension ").append(ext.group(1)).append(" : ").append(behaviour).append('\n');
            ext.appendReplacement(rest, "\n");
        }
        ext.appendTail(rest);
        code = rest.toString();
        Matcher ver = VERSION.matcher(code);
        int version = 110;
        if (ver.find() && !ver.group(1).isEmpty()) version = Integer.parseInt(ver.group(1));
        code = VERSION.matcher(code).replaceAll("\n");
        code = TEXCOORD_REDECLARED.matcher(code).replaceAll("");
        // 1.30 and later already have these keywords and built-ins: their names are not the user's
        boolean legacy = version < 130;

        Set<String> defined = legacy ? definedFunctions(code) : Set.of();
        if (legacy) defined = withDeclaredNames(code, defined);
        Map<String, String> renames = new HashMap<>();
        Set<String> used = new LinkedHashSet<>();
        StringBuilder out = new StringBuilder(code.length() + 256);
        int n = code.length();
        for (int i = 0; i < n; ) {
            char c = code.charAt(i);
            if (c == '/' && i + 1 < n && code.charAt(i + 1) == '/') {
                int end = code.indexOf('\n', i);
                if (end < 0) end = n;
                out.append(code, i, end);
                i = end;
            } else if (c == '/' && i + 1 < n && code.charAt(i + 1) == '*') {
                int end = code.indexOf("*/", i + 2);
                end = end < 0 ? n : end + 2;
                out.append(code, i, end);
                i = end;
            } else if (Character.isJavaIdentifierStart(c) && c != '$') {
                int end = i + 1;
                while (end < n && (Character.isLetterOrDigit(code.charAt(end)) || code.charAt(end) == '_')) end++;
                String id = code.substring(i, end);
                boolean call = nextNonSpace(code, end) == '(';
                out.append(replace(id, call, vertex, legacy, defined, renames, used));
                i = end;
            } else if (Character.isDigit(c)) {
                // a number (also 1e5, 0x1F, 1.0f): copied whole so its letters are not read as identifiers
                int end = i + 1;
                while (end < n && (Character.isLetterOrDigit(code.charAt(end)) || code.charAt(end) == '.'
                        || ((code.charAt(end) == '+' || code.charAt(end) == '-') && (code.charAt(end - 1) == 'e' || code.charAt(end - 1) == 'E')))) end++;
                out.append(code, i, end);
                i = end;
            } else {
                out.append(c);
                i++;
            }
        }

        StringBuilder head = new StringBuilder(512);
        head.append("#version 150\n").append(extensions);
        declarations(head, vertex, used);
        head.append("#line 1\n");
        head.append(out);
        if (!vertex && used.contains("lc_main")) {
            // the fixed-function alpha test (GL_GREATER against the reference; off is a reference below 0)
            head.append("\nvoid main() {\n    lc_main();\n    if (lc_AlphaRef >= 0.0 && !(").append(FRAG_OUT).append("[0].a > lc_AlphaRef)) discard;\n}\n");
        }
        return new Result(head.toString(), Map.copyOf(renames));
    }

    private static char nextNonSpace(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i < s.length() ? s.charAt(i) : 0;
    }

    private static final Pattern FUNCTION_DEF = Pattern.compile("\\b(\\w+)\\s*\\(([^;{}()]*)\\)\\s*\\{");

    private static final Pattern DECLARED = Pattern.compile("\\b(?:float|int|bool|u?int|[biu]?vec[234]|mat[234](?:x[234])?|\\w*sampler\\w*)\\s+(\\w+)\\s*[;=\\[,)]");

    /** {@code defined} plus the names the shader declares as variables, parameters or uniforms. */
    private static Set<String> withDeclaredNames(String code, Set<String> defined) {
        Set<String> names = new java.util.HashSet<>(defined);
        Matcher m = DECLARED.matcher(code);
        while (m.find()) names.add(m.group(1));
        return names;
    }

    private static Set<String> definedFunctions(String code) {
        Set<String> names = new java.util.HashSet<>();
        Matcher m = FUNCTION_DEF.matcher(code);
        while (m.find()) names.add(m.group(1));
        return names;
    }

    private static String replace(String id, boolean call, boolean vertex, boolean legacy, Set<String> defined, Map<String, String> renames,
            Set<String> used) {
        if (legacy && ((KEYWORDS_150.contains(id) && !FUNCTIONS_150.contains(id)) || ((BUILTINS_AFTER_120.contains(id) || FUNCTIONS_150.contains(id)) && defined.contains(id)))) {
            String r = "lc_r_" + id;
            renames.put(id, r);
            return r;
        }
        if (call) {
            String lookup = LOOKUPS.get(id);
            if (lookup != null) {
                if (lookup.startsWith("lc_")) used.add(lookup);
                return lookup;
            }
            if ("ftransform".equals(id)) {
                used.add("lc_ModelViewMat");
                used.add("lc_ProjMat");
                used.add("lc_Position");
                return "lc_ftransform";
            }
        }
        switch (id) {
            case "attribute":
                return vertex ? "in" : "attribute";
            case "varying":
                return vertex ? "out" : "in";
            default:
                break;
        }
        if (!vertex && "main".equals(id)) {
            used.add("lc_main");
            return "lc_main";
        }
        if (!id.startsWith("gl_")) return id;
        String r = builtin(id, vertex);
        if (r == null) return id;
        java.util.regex.Matcher m = LC_NAME.matcher(r);
        while (m.find()) used.add(m.group());
        return r;
    }

    private static final Pattern LC_NAME = Pattern.compile("\\blc_\\w+");

    /** The replacement of a fixed-function built-in, or null for one the core profile still has (gl_Position, gl_FragCoord...). */
    private static String builtin(String id, boolean vertex) {
        return switch (id) {
            case "gl_Vertex" -> vertex ? "vec4(lc_Position, 1.0)" : null;
            case "gl_Color" -> vertex ? "lc_Color" : "lc_FrontColor";
            case "gl_SecondaryColor" -> vertex ? "vec4(0.0)" : "lc_FrontSecondaryColor";
            case "gl_MultiTexCoord0" -> vertex ? "vec4(lc_UV0, 0.0, 1.0)" : null;
            case "gl_MultiTexCoord1" -> vertex ? "vec4(vec2(lc_UV2), 0.0, 1.0)" : null;
            case "gl_MultiTexCoord2", "gl_MultiTexCoord3", "gl_MultiTexCoord4", "gl_MultiTexCoord5", "gl_MultiTexCoord6",
                 "gl_MultiTexCoord7" -> vertex ? "vec4(0.0, 0.0, 0.0, 1.0)" : null;
            case "gl_Normal" -> vertex ? "lc_Normal" : null;
            case "gl_FogCoord" -> vertex ? "0.0" : null;
            case "gl_ModelViewMatrix" -> "lc_ModelViewMat";
            case "gl_ProjectionMatrix" -> "lc_ProjMat";
            case "gl_ModelViewProjectionMatrix" -> "(lc_ProjMat * lc_ModelViewMat)";
            case "gl_TextureMatrix" -> "lc_TextureMat";
            case "gl_NormalMatrix" -> "transpose(inverse(mat3(lc_ModelViewMat)))";
            case "gl_ModelViewMatrixInverse" -> "inverse(lc_ModelViewMat)";
            case "gl_ProjectionMatrixInverse" -> "inverse(lc_ProjMat)";
            case "gl_ModelViewProjectionMatrixInverse" -> "inverse(lc_ProjMat * lc_ModelViewMat)";
            case "gl_ModelViewMatrixTranspose" -> "transpose(lc_ModelViewMat)";
            case "gl_ProjectionMatrixTranspose" -> "transpose(lc_ProjMat)";
            case "gl_ModelViewProjectionMatrixTranspose" -> "transpose(lc_ProjMat * lc_ModelViewMat)";
            case "gl_ModelViewMatrixInverseTranspose" -> "transpose(inverse(lc_ModelViewMat))";
            case "gl_FrontColor" -> "lc_FrontColor";
            case "gl_BackColor" -> "lc_BackColor";
            case "gl_FrontSecondaryColor" -> "lc_FrontSecondaryColor";
            case "gl_BackSecondaryColor" -> "lc_BackSecondaryColor";
            case "gl_TexCoord" -> "lc_TexCoord";
            case "gl_FogFragCoord" -> "lc_FogFragCoord";
            case "gl_ClipVertex" -> "lc_ClipVertex";
            case "gl_FragColor" -> vertex ? null : "lc_FragData[0]";
            case "gl_FragData" -> vertex ? null : "lc_FragData";
            case "gl_Fog" -> "lc_Fog";
            case "gl_LightSource" -> "lc_LightSource";
            case "gl_LightModel" -> "lc_LightModel";
            case "gl_FrontMaterial" -> "lc_FrontMaterial";
            case "gl_BackMaterial" -> "lc_BackMaterial";
            case "gl_FrontLightModelProduct" -> "lc_FrontLightModelProduct";
            case "gl_BackLightModelProduct" -> "lc_BackLightModelProduct";
            case "gl_FrontLightProduct" -> "lc_FrontLightProduct";
            case "gl_BackLightProduct" -> "lc_BackLightProduct";
            case "gl_TextureEnvColor" -> "lc_TextureEnvColor";
            case "gl_EyePlaneS", "gl_EyePlaneT", "gl_EyePlaneR", "gl_EyePlaneQ", "gl_ObjectPlaneS", "gl_ObjectPlaneT", "gl_ObjectPlaneR",
                 "gl_ObjectPlaneQ" -> "lc_TexGenPlane";
            case "gl_Point" -> "lc_Point";
            case "gl_DepthRange" -> null;
            default -> null;
        };
    }

    private static void declarations(StringBuilder h, boolean vertex, Set<String> used) {
        if (vertex) {
            h.append("in vec3 lc_Position;\nin vec2 lc_UV0;\nin vec4 lc_Color;\nin vec3 lc_Normal;\nin ivec2 lc_UV2;\n");
        }
        h.append("uniform mat4 lc_ModelViewMat;\nuniform mat4 lc_ProjMat;\nuniform mat4 lc_TextureMat[").append(TEX_UNITS).append("];\n");
        // the varyings: always written by the vertex stage, read by the fragment stage where used (same types and sizes, so they link)
        String[][] varyings = {{"vec4", "lc_FrontColor"}, {"vec4", "lc_BackColor"}, {"vec4", "lc_FrontSecondaryColor"},
                {"vec4", "lc_BackSecondaryColor"}, {"float", "lc_FogFragCoord"}};
        for (String[] v : varyings) {
            if (vertex) h.append("out ").append(v[0]).append(' ').append(v[1]).append(";\n");
            else if (used.contains(v[1])) h.append("in ").append(v[0]).append(' ').append(v[1]).append(";\n");
        }
        if (vertex) h.append("out vec4 lc_TexCoord[").append(TEX_UNITS).append("];\n");
        else if (used.contains("lc_TexCoord")) h.append("in vec4 lc_TexCoord[").append(TEX_UNITS).append("];\n");
        if (!vertex) h.append("out vec4 ").append(FRAG_OUT).append("[4];\nuniform float lc_AlphaRef;\n");
        if (used.contains("lc_ClipVertex")) h.append("vec4 lc_ClipVertex;\n");
        if (used.contains("lc_Fog")) h.append("struct lc_FogParameters { vec4 color; float density; float start; float end; float scale; };\n"
                + "uniform lc_FogParameters lc_Fog;\n");
        boolean light = used.contains("lc_LightSource") || used.contains("lc_LightModel") || used.contains("lc_FrontMaterial")
                || used.contains("lc_BackMaterial") || used.contains("lc_FrontLightModelProduct") || used.contains("lc_BackLightModelProduct")
                || used.contains("lc_FrontLightProduct") || used.contains("lc_BackLightProduct");
        if (light) {
            h.append("struct lc_LightSourceParameters { vec4 ambient; vec4 diffuse; vec4 specular; vec4 position; vec4 halfVector; vec3 spotDirection;"
                    + " float spotExponent; float spotCutoff; float spotCosCutoff; float constantAttenuation; float linearAttenuation; float quadraticAttenuation; };\n"
                    + "uniform lc_LightSourceParameters lc_LightSource[8];\n"
                    + "struct lc_LightModelParameters { vec4 ambient; };\nuniform lc_LightModelParameters lc_LightModel;\n"
                    + "struct lc_MaterialParameters { vec4 emission; vec4 ambient; vec4 diffuse; vec4 specular; float shininess; };\n"
                    + "uniform lc_MaterialParameters lc_FrontMaterial;\nuniform lc_MaterialParameters lc_BackMaterial;\n"
                    + "struct lc_LightModelProducts { vec4 sceneColor; };\n"
                    + "uniform lc_LightModelProducts lc_FrontLightModelProduct;\nuniform lc_LightModelProducts lc_BackLightModelProduct;\n"
                    + "struct lc_LightProducts { vec4 ambient; vec4 diffuse; vec4 specular; };\n"
                    + "uniform lc_LightProducts lc_FrontLightProduct[8];\nuniform lc_LightProducts lc_BackLightProduct[8];\n");
        }
        if (used.contains("lc_TextureEnvColor")) h.append("uniform vec4 lc_TextureEnvColor[").append(TEX_UNITS).append("];\n");
        if (used.contains("lc_TexGenPlane")) h.append("uniform vec4 lc_TexGenPlane[").append(TEX_UNITS).append("];\n");
        if (used.contains("lc_Point")) h.append("struct lc_PointParameters { float size; float sizeMin; float sizeMax; float fadeThresholdSize;"
                + " float distanceConstantAttenuation; float distanceLinearAttenuation; float distanceQuadraticAttenuation; };\nuniform lc_PointParameters lc_Point;\n");
        if (vertex && used.contains("lc_Position") && used.contains("lc_ProjMat") && used.contains("lc_ModelViewMat"))
            h.append("vec4 lc_ftransform() { return lc_ProjMat * lc_ModelViewMat * vec4(lc_Position, 1.0); }\n");
        // shadow lookups return a vec4 in 1.20 and a float in 1.50
        if (used.contains("lc_shadow")) h.append("vec4 lc_shadow(sampler1DShadow s, vec3 c) { return vec4(texture(s, c)); }\n"
                + "vec4 lc_shadow(sampler1DShadow s, vec3 c, float b) { return vec4(texture(s, c, b)); }\n"
                + "vec4 lc_shadow(sampler2DShadow s, vec3 c) { return vec4(texture(s, c)); }\n"
                + "vec4 lc_shadow(sampler2DShadow s, vec3 c, float b) { return vec4(texture(s, c, b)); }\n");
        if (used.contains("lc_shadowProj")) h.append("vec4 lc_shadowProj(sampler2DShadow s, vec4 c) { return vec4(textureProj(s, c)); }\n");
        if (used.contains("lc_shadowLod")) h.append("vec4 lc_shadowLod(sampler2DShadow s, vec3 c, float l) { return vec4(textureLod(s, c, l)); }\n");
    }
}

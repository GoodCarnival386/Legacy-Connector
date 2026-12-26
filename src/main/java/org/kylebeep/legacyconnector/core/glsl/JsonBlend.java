package org.kylebeep.legacyconnector.core.glsl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Locale;

/**
 * The {@code blend} of a program file: 1.7.10's and 1.12.2's {@code JsonBlendingMode} (the same in both), which {@code ShaderManager.useShader} applied before it
 * bound the program. A file without one asks for blending off. As there, a mode equal to the one applied last does nothing.
 */
public record JsonBlend(boolean opaque, boolean separate, int equation, int src, int dst, int srcAlpha, int dstAlpha) {
    /** The state calls of the game version the program belongs to. */
    public interface Gl {
        void blend(boolean on);

        void equation(int equation);

        void function(int src, int dst);

        void functions(int src, int dst, int srcAlpha, int dstAlpha);
    }

    private static final JsonBlend OFF = new JsonBlend(true, false, 32774, 1, 0, 1, 0);
    private static JsonBlend last;

    static JsonBlend of(JsonObject program) {
        if (!program.has("blend") || !program.get("blend").isJsonObject()) return OFF;
        JsonObject o = program.getAsJsonObject("blend");
        int equation = text(o, "func") ? equationOf(o.get("func").getAsString()) : 32774;
        int src = text(o, "srcrgb") ? factor(o.get("srcrgb").getAsString()) : 1;
        int dst = text(o, "dstrgb") ? factor(o.get("dstrgb").getAsString()) : 0;
        boolean separate = text(o, "srcalpha") || text(o, "dstalpha");
        int srcAlpha = text(o, "srcalpha") ? factor(o.get("srcalpha").getAsString()) : 1;
        int dstAlpha = text(o, "dstalpha") ? factor(o.get("dstalpha").getAsString()) : 0;
        boolean opaque = equation == 32774 && src == 1 && dst == 0 && srcAlpha == 1 && dstAlpha == 0;
        return opaque ? OFF : new JsonBlend(false, separate, equation, src, dst, srcAlpha, dstAlpha);
    }

    private static boolean text(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString();
    }

    void apply(Gl gl) {
        if (equals(last)) return;
        if (last == null || opaque != last.opaque) {
            last = this;
            gl.blend(!opaque);
            if (opaque) return;
        }
        gl.equation(equation);
        if (separate) gl.functions(src, dst, srcAlpha, dstAlpha);
        else gl.function(src, dst);
    }

    /** One of the game's own programs was used, which sets its blending itself: the next mode is applied whatever it is. */
    public static void forget() {
        last = null;
    }

    private static int equationOf(String name) {
        return switch (name.trim().toLowerCase(Locale.ROOT)) {
            case "subtract" -> 32778;
            case "reversesubtract", "reverse_subtract" -> 32779;
            case "min" -> 32775;
            case "max" -> 32776;
            default -> 32774;
        };
    }

    private static int factor(String name) {
        return switch (name.trim().toLowerCase(Locale.ROOT).replace("_", "").replace("one", "1").replace("zero", "0").replace("minus", "-")) {
            case "0" -> 0;
            case "1" -> 1;
            case "srccolor" -> 768;
            case "1-srccolor" -> 769;
            case "dstcolor" -> 774;
            case "1-dstcolor" -> 775;
            case "srcalpha" -> 770;
            case "1-srcalpha" -> 771;
            case "dstalpha" -> 772;
            case "1-dstalpha" -> 773;
            default -> -1;
        };
    }
}

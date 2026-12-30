package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.HashMap;
import java.util.Map;

/** The texture environment as legacy code set it per texture unit, for {@code glGetTexEnv}; what of it is drawn: see {@link ConstantMix}. Render thread only. */
public final class TexEnv {
    private static final int ENV = 0x2300, FILTER_CONTROL = 0x8500, POINT_SPRITE = 0x8861;
    private static final Map<Long, float[]> SET = new HashMap<>();

    private TexEnv() {}

    private static long key(int target, int pname) {
        return (long) RenderContext.activeUnit() << 40 | (long) target << 20 | pname;
    }

    public static void note(int target, int pname, float... value) {
        if (com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) SET.put(key(target, pname), value);
    }

    /** The value set last, else the one GL starts with; empty for a name the target does not have. */
    public static float[] get(int target, int pname) {
        float[] set = SET.get(key(target, pname));
        return set != null ? set.clone() : initial(target, pname);
    }

    /** Table 6.17 of the OpenGL 2.1 specification. */
    private static float[] initial(int target, int pname) {
        if (target == FILTER_CONTROL) return pname == 0x8501 ? new float[] {0} : new float[0]; // GL_TEXTURE_LOD_BIAS
        if (target == POINT_SPRITE) return pname == 0x8862 ? new float[] {0} : new float[0]; // GL_COORD_REPLACE
        if (target != ENV) return new float[0];
        return switch (pname) {
            case 0x2200, 0x8571, 0x8572 -> new float[] {0x2100}; // the mode, and what GL_COMBINE does with colour and alpha: GL_MODULATE
            case 0x2201 -> new float[4]; // GL_TEXTURE_ENV_COLOR
            case 0x8580, 0x8588 -> new float[] {0x1702}; // source 0: GL_TEXTURE
            case 0x8581, 0x8589 -> new float[] {0x8578}; // source 1: GL_PREVIOUS
            case 0x8582, 0x858A -> new float[] {0x8576}; // source 2: GL_CONSTANT
            case 0x8590, 0x8591 -> new float[] {0x0300}; // operands 0 and 1 of the colour: GL_SRC_COLOR
            case 0x8592, 0x8598, 0x8599, 0x859A -> new float[] {0x0302}; // the others: GL_SRC_ALPHA
            case 0x8573, 0x0D1C -> new float[] {1}; // GL_RGB_SCALE, GL_ALPHA_SCALE
            default -> new float[0];
        };
    }
}

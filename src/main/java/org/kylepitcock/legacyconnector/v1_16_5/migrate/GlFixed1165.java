package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.FloatBuffer;
import org.lwjgl.opengl.GL11;

/**
 * 1.16 {@code GlStateManager} members of the fixed-function pipeline 1.17 replaced with shaders (round 10, blaze3d rows). Where 1.17 keeps the state
 * (fog, line width, texture bindings) the member answers or sets it; where 1.17's core profile has no such state (texture coordinate generation,
 * client-side vertex arrays, fixed-function lights) the call does nothing, as the other removed switches do ({@code Render1165.none}): what the mod
 * drew with them is drawn without that state, or (client arrays) not at all.
 */
public final class GlFixed1165 {
    private GlFixed1165() {}

    // ---- texture coordinate generation (no core-profile equivalent)

    public static void enableTexGen(TexGen1165 coord) {}

    public static void disableTexGen(TexGen1165 coord) {}

    public static void texGenMode(TexGen1165 coord, int mode) {}

    public static void texGenParam(TexGen1165 coord, int pname, FloatBuffer params) {}

    public static void texGenParam(TexGen1165 coord, int pname, int param) {}

    // ---- client-side vertex arrays and fixed-function lights (no core-profile equivalent)

    public static void vertexPointer(int size, int type, int stride, long pointer) {}

    public static void colorPointer(int size, int type, int stride, long pointer) {}

    public static void light(int light, int pname, FloatBuffer params) {}

    // ---- state 1.17 keeps

    /** 1.16 {@code GlStateManager.FOG}: the fog the game draws with now (1.17's shader fog is linear; "no fog" starts beyond every distance). */
    public static FogState1165 fog() {
        FogState1165 fog = new FogState1165();
        float start = RenderSystem.getShaderFogStart();
        float end = RenderSystem.getShaderFogEnd();
        fog.enable.setEnabled(start < Float.MAX_VALUE / 2.0F && start <= end);
        fog.start = start;
        fog.end = end;
        return fog;
    }

    /** 1.16 {@code _lineWidth(width)}: 1.17 draws lines with its line shaders, which take the width from {@code RenderSystem}. */
    public static void lineWidth(float width) {
        RenderSystem.lineWidth(width);
    }

    /** 1.16 {@code getActiveTextureName()}: the texture bound to the active unit. */
    public static int activeTextureName() {
        return GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
    }

    // ---- Forge 36's lightmap coordinates of the last multiTexCoord2f call

    private static float lastBrightnessX;
    private static float lastBrightnessY;

    /**
     * 1.16 {@code glMultiTexCoord2f(target, s, t)}: the fixed-function vertex attribute is gone (1.17 passes light per vertex); Forge 36 remembered the
     * coordinates set for the lightmap unit ({@code GL_TEXTURE1}) in {@code GlStateManager.lastBrightnessX/Y}, which mods read to restore them.
     */
    public static void multiTexCoord2f(int target, float s, float t) {
        if (target == 0x84C1) {
            lastBrightnessX = s;
            lastBrightnessY = t;
        }
    }

    /** Forge 36 {@code GlStateManager.lastBrightnessX}. */
    public static float lastBrightnessX() {
        return lastBrightnessX;
    }

    /** Forge 36 {@code GlStateManager.lastBrightnessY}. */
    public static float lastBrightnessY() {
        return lastBrightnessY;
    }
}

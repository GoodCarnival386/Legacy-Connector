package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * The rest of 1.16's fixed-function {@code RenderSystem} / {@code GlStateManager} calls (forward stage A1, 1.16.5 -> 1.17.1), next to the colour,
 * matrix and texture calls of {@code migrate/Render1165}:
 * <ul>
 *   <li><b>fog</b>: 1.17 made fog shader state. {@code fogStart}/{@code fogEnd}/{@code fog(GL_FOG_COLOR, ...)} set the shader fog; the fog equation
 *       ({@code fogMode}, {@code fogDensity}) and NVIDIA's eye-radial distance have no counterpart (the core shaders use linear fog): remembered, not applied;</li>
 *   <li><b>attribute stack</b> ({@code pushLightingAttributes}, {@code pushTextureAttributes}, {@code popAttributes}): {@code glPushAttrib} does not exist in
 *       the core profile. The state a 1.16 mod changes between push and pop that 1.21.1 still has is saved and restored: shader colour, shader fog
 *       (start, end, colour) and the blend, depth test and cull switches;</li>
 *   <li>{@code assertThread(check)}, {@code isInInitPhase()}, {@code blendColor}, {@code drawArrays}, {@code glBindBuffer(target, supplier)} and the
 *       texture coordinate generation of the end portal (gone with fixed function: the end portal is a shader since 1.17).</li>
 * </ul>
 */
public final class GlState1165 {
    private GlState1165() {}

    private static final int GL_FOG_COLOR = 0x0B66;
    private static final int GL_FOG_START = 0x0B63;
    private static final int GL_FOG_END = 0x0B64;

    /** The fog equation last asked for ({@code GL_LINEAR} by default); kept so code that reads it back sees its own value. */
    private static int fogMode = FogMode1165.LINEAR.value;
    private static float fogDensity = 1.0F;

    // ------------------------------------------------------------------ fog

    public static void fogStart(float start) {
        RenderSystem.setShaderFogStart(start);
    }

    public static void fogEnd(float end) {
        RenderSystem.setShaderFogEnd(end);
    }

    /** {@code fogDensity(d)}: exponential fog has no shader counterpart; remembered only. */
    public static void fogDensity(float density) {
        fogDensity = density;
    }

    public static void fogMode(int mode) {
        fogMode = mode;
    }

    public static void fogMode(FogMode1165 mode) {
        if (mode != null) fogMode = mode.value;
    }

    /** {@code fog(pname, params)}: the fog colour (and start/end given this way) become shader fog; other parameters had no state to keep. */
    public static void fog(int pname, float[] params) {
        if (params == null || params.length == 0) return;
        switch (pname) {
            case GL_FOG_COLOR -> {
                if (params.length >= 4) RenderSystem.setShaderFogColor(params[0], params[1], params[2], params[3]);
                else if (params.length >= 3) RenderSystem.setShaderFogColor(params[0], params[1], params[2]);
            }
            case GL_FOG_START -> RenderSystem.setShaderFogStart(params[0]);
            case GL_FOG_END -> RenderSystem.setShaderFogEnd(params[0]);
            default -> {
            }
        }
    }

    /** {@code RenderSystem.fog(pname, r, g, b, a)}: 1.16 passed the fog colour as four floats. */
    public static void fog(int pname, float r, float g, float b, float a) {
        fog(pname, new float[] {r, g, b, a});
    }

    /** {@code fogi(pname, value)}: integer fog parameters (the mode, NVIDIA's distance mode); nothing in the core profile reads them. */
    public static void fogi(int pname, int value) {
        if (pname == 0x0B65) fogMode = value; // GL_FOG_MODE
    }

    /** {@code setupNvFogDistance()}: NVIDIA's eye-radial fog distance extension; the core shaders compute their own distance. */
    public static void setupNvFogDistance() {
    }

    static int fogModeForTest() {
        return fogMode;
    }

    static float fogDensityForTest() {
        return fogDensity;
    }

    // ------------------------------------------------------------------ attribute stack

    /** What {@link #pushAttributes()} saved. */
    private record Saved(float[] color, float fogStart, float fogEnd, float[] fogColor, boolean blend, boolean depth, boolean cull) {}

    private static final Deque<Saved> ATTRIBUTES = new ArrayDeque<>();

    /** {@code pushLightingAttributes()}, {@code pushTextureAttributes()} and {@code pushAttributes()}: save the state 1.21.1 still has. */
    public static void pushAttributes() {
        if (ATTRIBUTES.size() >= 64) return; // GL's stack is 16 deep; a mod that never pops must not grow this without bound
        ATTRIBUTES.push(new Saved(RenderSystem.getShaderColor().clone(), RenderSystem.getShaderFogStart(), RenderSystem.getShaderFogEnd(),
                RenderSystem.getShaderFogColor().clone(), GL11.glIsEnabled(GL11.GL_BLEND), GL11.glIsEnabled(GL11.GL_DEPTH_TEST),
                GL11.glIsEnabled(GL11.GL_CULL_FACE)));
    }

    /** {@code popAttributes()}: restore what the last push saved; an unmatched pop does nothing (GL would raise a stack underflow). */
    public static void popAttributes() {
        Saved s = ATTRIBUTES.poll();
        if (s == null) return;
        RenderSystem.setShaderColor(s.color[0], s.color[1], s.color[2], s.color[3]);
        RenderSystem.setShaderFogStart(s.fogStart);
        RenderSystem.setShaderFogEnd(s.fogEnd);
        RenderSystem.setShaderFogColor(s.fogColor[0], s.fogColor[1], s.fogColor[2], s.fogColor[3]);
        if (s.blend) RenderSystem.enableBlend();
        else RenderSystem.disableBlend();
        if (s.depth) RenderSystem.enableDepthTest();
        else RenderSystem.disableDepthTest();
        if (s.cull) RenderSystem.enableCull();
        else RenderSystem.disableCull();
    }

    // ------------------------------------------------------------------ threads

    /** {@code assertThread(check)}: 1.16's guard took the check to run ({@code RenderSystem::isOnRenderThread} and the like). */
    public static void assertThread(Supplier<Boolean> check) {
        if (check != null && !Boolean.TRUE.equals(check.get())) {
            throw new IllegalStateException("Rendersystem called from wrong thread");
        }
    }

    /** {@code isOnGameThread()}: the client's game thread is its render thread. */
    public static boolean isOnGameThread() {
        return RenderSystem.isOnRenderThread();
    }

    public static boolean isOnGameThreadOrInit() {
        return RenderSystem.isOnRenderThreadOrInit();
    }

    private static final java.lang.reflect.Field IN_INIT = inInitField();

    private static java.lang.reflect.Field inInitField() {
        try {
            java.lang.reflect.Field f = RenderSystem.class.getDeclaredField("isInInit");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** {@code isInInitPhase()}: true between the game's {@code beginInitialization} and {@code finishInitialization}, as in 1.16. */
    public static boolean isInInitPhase() {
        if (IN_INIT == null) return false;
        try {
            return IN_INIT.getBoolean(null);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ smaller calls

    public static void blendColor(float r, float g, float b, float a) {
        GL14.glBlendColor(r, g, b, a);
    }

    public static void drawArrays(int mode, int first, int count) {
        GL11.glDrawArrays(mode, first, count);
    }

    public static void glBindBuffer(int target, Supplier<Integer> buffer) {
        GlStateManager._glBindBuffer(target, buffer.get());
    }

    /** {@code GlStateManager._multMatrix(buffer)}: sixteen floats in column order, multiplied onto the current matrix as {@code multMatrix} does. */
    public static void multMatrix(java.nio.FloatBuffer matrix) {
        org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165.multMatrix(new org.joml.Matrix4f().set(matrix));
    }

    /** {@code setupEndPortalTexGen()}, {@code mulTextureByProjModelView()}: fixed-function texture coordinate generation, gone with 1.17's shaders. */
    public static void noTexGen() {
    }
}

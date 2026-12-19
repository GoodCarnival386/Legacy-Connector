package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.Deque;
import net.neoforged.neoforge.client.GlStateBackup;
import org.joml.Vector3f;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.Render1165;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

/**
 * 1.16's attribute stack ({@code RenderSystem.pushLightingAttributes}/{@code pushTextureAttributes}/{@code popAttributes}) without {@code glPushAttrib},
 * which the core profile does not have. 1.16.5's {@code GlStateManager} pushed {@code GL_ENABLE_BIT | GL_LIGHTING_BIT} (8256) and
 * {@code GL_ENABLE_BIT | GL_TEXTURE_BIT} (270336); a pop restores what the matching push saved, and only that: state outside those groups that a mod
 * changes between push and pop (the colour, the fog range, the blend function, the depth mask, the viewport) stays changed, as in 1.16. What the groups
 * hold that 1.21.1 still has:
 * <ul>
 *   <li>{@code GL_ENABLE_BIT}: the blend, depth test, cull, scissor test, polygon offset (fill and line), colour logic and stencil test switches, and
 *       fog on or off (1.16's {@code disableFog}, which the layer turns into 1.17's "no fog", see {@code Render1165.noFog});</li>
 *   <li>{@code GL_LIGHTING_BIT}: the two light directions (1.16's fixed-function lights, the shader lights since 1.17) and the colours and directions a
 *       mod gave them with {@code glLight} ({@code GameLights});</li>
 *   <li>{@code GL_TEXTURE_BIT}: the active texture unit, the texture bound to each unit and the shader textures (1.16's {@code TextureManager.bind} is
 *       shader texture 0 in the layer).</li>
 * </ul>
 * Fixed-function members of the groups (lighting switches, material, shade model, texture environment and generation) have no 1.21.1 state. The state is
 * read from and written through {@code GlStateManager} (NeoForge's {@code GlStateBackup} for the switches it caches), so its cache stays true.
 */
public final class GlAttributes1165 {
    private GlAttributes1165() {}

    static final int LIGHTING_BIT = 0x40;
    static final int ENABLE_BIT = 0x2000;
    static final int TEXTURE_BIT = 0x40000;
    /** The texture units {@code GlStateManager} and {@code RenderSystem} track (12 in 1.21.1). */
    static final int UNITS = 12;
    /** Pushes past this depth are dropped, as GL drops a push that overflows its stack (GL's own is at least 16 deep). */
    static final int MAX_DEPTH = 64;

    /** The state the attribute groups cover; {@link #LIVE} reads and writes the game's, a test gives its own. */
    interface Gl {
        GlStateBackup switches();

        void switches(GlStateBackup switches);

        boolean stencilTest();

        void stencilTest(boolean on);

        boolean fogOff();

        void fogOff(boolean off);

        /** The two light directions, or null before any lighting was set up. */
        Vector3f[] lights();

        void lights(Vector3f first, Vector3f second);

        int activeUnit();

        void activeUnit(int unit);

        int boundTexture(int unit);

        void bindTexture(int unit, int texture);

        int shaderTexture(int slot);

        void shaderTexture(int slot, int texture);
    }

    /** What one push saved: the push's groups and their state. */
    private record Saved(int mask, GlStateBackup switches, boolean stencilTest, boolean fogOff, Vector3f[] lights,
            org.kylepitcock.legacyconnector.core.glsl.GameLights.State lightColors, int activeUnit, int[] bound, int[] shaderTextures) {}

    private static final Deque<Saved> STACK = new ArrayDeque<>();
    static Gl gl = new Live();

    static void push(int mask) {
        if (STACK.size() >= MAX_DEPTH) return;
        GlStateBackup switches = null;
        boolean stencil = false;
        boolean fogOff = false;
        if ((mask & ENABLE_BIT) != 0) {
            switches = gl.switches();
            stencil = gl.stencilTest();
            fogOff = gl.fogOff();
        }
        Vector3f[] lights = null;
        org.kylepitcock.legacyconnector.core.glsl.GameLights.State colors = null;
        if ((mask & LIGHTING_BIT) != 0) {
            Vector3f[] now = gl.lights();
            if (now != null && now[0] != null && now[1] != null) lights = new Vector3f[] {new Vector3f(now[0]), new Vector3f(now[1])};
            colors = org.kylepitcock.legacyconnector.core.glsl.GameLights.save();
        }
        int active = 0;
        int[] bound = null;
        int[] shader = null;
        if ((mask & TEXTURE_BIT) != 0) {
            active = gl.activeUnit();
            bound = new int[UNITS];
            shader = new int[UNITS];
            for (int i = 0; i < UNITS; i++) {
                bound[i] = gl.boundTexture(i);
                shader[i] = gl.shaderTexture(i);
            }
        }
        STACK.push(new Saved(mask, switches, stencil, fogOff, lights, colors, active, bound, shader));
    }

    static void pop() {
        Saved s = STACK.poll();
        if (s == null) return;
        if ((s.mask & ENABLE_BIT) != 0) {
            // only the switches: the rest of the backup (blend function, depth mask, ...) is put back as it is now, which changes nothing
            GlStateBackup now = gl.switches();
            now.blendEnabled = s.switches.blendEnabled;
            now.depthEnabled = s.switches.depthEnabled;
            now.cullEnabled = s.switches.cullEnabled;
            now.polyOffsetFillEnabled = s.switches.polyOffsetFillEnabled;
            now.polyOffsetLineEnabled = s.switches.polyOffsetLineEnabled;
            now.colorLogicEnabled = s.switches.colorLogicEnabled;
            now.scissorEnabled = s.switches.scissorEnabled;
            gl.switches(now);
            if (gl.stencilTest() != s.stencilTest) gl.stencilTest(s.stencilTest);
            if (gl.fogOff() != s.fogOff) gl.fogOff(s.fogOff);
        }
        if ((s.mask & LIGHTING_BIT) != 0) {
            if (s.lights != null) gl.lights(s.lights[0], s.lights[1]);
            // the light colours and directions a mod set (after the directions: setting those puts the game's colours back)
            org.kylepitcock.legacyconnector.core.glsl.GameLights.restore(s.lightColors);
        }
        if ((s.mask & TEXTURE_BIT) != 0) {
            for (int i = 0; i < UNITS; i++) {
                if (gl.boundTexture(i) != s.bound[i]) gl.bindTexture(i, s.bound[i]);
                if (gl.shaderTexture(i) != s.shaderTextures[i]) gl.shaderTexture(i, s.shaderTextures[i]);
            }
            gl.activeUnit(s.activeUnit);
        }
    }

    static int depth() {
        return STACK.size();
    }

    static void clear() {
        STACK.clear();
    }

    /** The game's state, through {@code GlStateManager} and {@code RenderSystem} (render thread only, as 1.16's calls were). */
    private static final class Live implements Gl {
        @Override
        public GlStateBackup switches() {
            GlStateBackup b = new GlStateBackup();
            RenderSystem.backupGlState(b);
            return b;
        }

        @Override
        public void switches(GlStateBackup switches) {
            RenderSystem.restoreGlState(switches);
        }

        @Override
        public boolean stencilTest() {
            return GL11.glIsEnabled(GL11.GL_STENCIL_TEST); // GlStateManager does not track this switch
        }

        @Override
        public void stencilTest(boolean on) {
            if (on) GL11.glEnable(GL11.GL_STENCIL_TEST);
            else GL11.glDisable(GL11.GL_STENCIL_TEST);
        }

        @Override
        public boolean fogOff() {
            return Render1165.fogOff();
        }

        @Override
        public void fogOff(boolean off) {
            if (off) Render1165.noFog();
            else Render1165.enableFog();
        }

        @Override
        public Vector3f[] lights() {
            return RenderSystem.shaderLightDirections;
        }

        @Override
        public void lights(Vector3f first, Vector3f second) {
            RenderSystem.setShaderLights(first, second);
        }

        @Override
        public int activeUnit() {
            return GlStateManager._getActiveTexture() - GL13.GL_TEXTURE0;
        }

        @Override
        public void activeUnit(int unit) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
        }

        @Override
        public int boundTexture(int unit) {
            return GlStateManager.TEXTURES[unit].binding;
        }

        @Override
        public void bindTexture(int unit, int texture) {
            GlStateManager._activeTexture(GL13.GL_TEXTURE0 + unit);
            GlStateManager._bindTexture(texture);
        }

        @Override
        public int shaderTexture(int slot) {
            return RenderSystem.getShaderTexture(slot);
        }

        @Override
        public void shaderTexture(int slot, int texture) {
            RenderSystem.setShaderTexture(slot, texture);
        }
    }
}

package legacyconnector.v1_7_10.net.minecraft.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import org.kylepitcock.legacyconnector.v1_7_10.client.RenderContext;

/** 1.7.10 OpenGlHelper: texture units, separate blending, and the lightmap coordinates used as vertex light. */
public class OpenGlHelper {
    public static int defaultTexUnit = 33984;
    public static int lightmapTexUnit = 33985;
    public static float lastBrightnessX;
    public static float lastBrightnessY;
    /**
     * True as on every machine 1.7.10 ran on: mods assume it (DragonAPI's shader registry returned null otherwise and its mods
     * failed to load). Shader programs are the layer's own (GlCompat): translated to the core profile and drawn with while bound.
     */
    public static boolean shadersSupported = true;
    public static boolean openGL21 = false;
    public static boolean framebufferSupported = true;
    public static boolean anisotropicFilteringSupported = true;

    /** The unit later GL_TEXTURE_2D switches and binds apply to (emulated, see RenderContext.setActiveTexture). */
    public static void setActiveTexture(int unit) {
        if (org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.on) org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.op("OGH.setActiveTexture", unit);
        if (org.kylepitcock.legacyconnector.v1_7_10.client.DisplayLists.recording() && org.kylepitcock.legacyconnector.v1_7_10.client.DisplayLists.record(() -> setActiveTexture(unit))) return;
        RenderContext.setActiveTexture(unit);
    }

    public static void setClientActiveTexture(int unit) {
    }

    /** Legacy code sets the lightmap (block, sky) coordinates for full-bright or custom lighting. */
    public static void setLightmapTextureCoords(int unit, float blockLight, float skyLight) {
        if (unit == lightmapTexUnit) {
            lastBrightnessX = blockLight;
            lastBrightnessY = skyLight;
            // The lightmap texture matrix clamped the coordinates to 0..240 (16 steps of 16): the idiom 61680 (0xF0F0, the spider eyes light)
            // is block light 15. Packed as it is, the value is a negative short in the vertex's light attribute and the shader's clamp
            // reads it as the darkest light, so every glow layer written that way drew black (invisible when added).
            int block = Math.max(0, Math.min(240, (int) blockLight)), sky = Math.max(0, Math.min(240, (int) skyLight));
            RenderContext.setForcedLight(block | sky << 16);
        }
    }

    public static void glBlendFunc(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
        if (org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.on) org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.op("OGH.glBlendFunc", srcRgb, dstRgb, srcAlpha, dstAlpha);
        RenderContext.setBlendFunc(RenderContext.packBlend(srcRgb, srcAlpha), RenderContext.packBlend(dstRgb, dstAlpha));
        RenderContext.mcc$beforeGlChange(0x0BE1); // GL_BLEND_SRC
        RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
    }

    public static boolean isFramebufferEnabled() {
        return true;
    }

    /** Whether framebuffers are available (always on a modern GL context). */
    public static boolean func_153193_b() {
        return true;
    }

    // ------------------------------------------------------------------ GLSL programs (GL 2.0; 1.7.10 fell back to the ARB extension)
    // The same programs as the GL20/ARB entry points (GlCompat): ids of the layer's own, the sources kept, and the program translated to the core
    // profile and drawn with while it is bound (LegacyProgramDraw). Raw legacy GLSL does not compile on the core profile, and a driver program
    // the emulated pipeline never binds left its uniforms set on no program (GL_INVALID_OPERATION every frame). Any thread (no GL call here).

    public static int glCreateProgram() {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glCreateProgram();
    }

    public static int glCreateShader(int type) {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glCreateShader(type);
    }

    /** The source is the buffer's remaining bytes (1.7.10's ShaderLoader passes the file's bytes). */
    public static void glShaderSource(int shader, java.nio.ByteBuffer source) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glShaderSource(shader, source);
    }

    public static void glCompileShader(int shader) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glCompileShader(shader);
    }

    public static void glAttachShader(int program, int shader) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glAttachShader(program, shader);
    }

    public static void glLinkProgram(int program) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glLinkProgram(program);
    }

    public static int glGetShaderi(int shader, int pname) {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glGetShaderi(shader, pname);
    }

    public static String glGetShaderInfoLog(int shader, int maxLength) {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glGetShaderInfoLog(shader, maxLength);
    }

    public static int glGetProgrami(int program, int pname) {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glGetProgrami(program, pname);
    }

    public static String glGetProgramInfoLog(int program, int maxLength) {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glGetProgramInfoLog(program, maxLength);
    }

    public static void glDeleteProgram(int program) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glDeleteProgram(program);
    }

    public static void glDeleteShader(int shader) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glDeleteShader(shader);
    }

    /** The uniform's location in the program (-1 for no program; setting -1 is ignored, as in GL). */
    public static int glGetUniformLocation(int program, CharSequence name) {
        return org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glGetUniformLocation(program, name);
    }

    /**
     * Binds a legacy program: geometry legacy code draws while it is bound is drawn with its translated shaders (LegacyProgramDraw), the rest of
     * the pipeline stays the modern renderer's.
     */
    public static void glUseProgram(int program) {
        if (org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.on) org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.op("OGH.glUseProgram", program);
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glUseProgram(program);
    }

    /** Sets a 4x4 matrix uniform of the bound program (ignored for the location -1, as in GL). */
    public static void glUniformMatrix4(int location, boolean transpose, java.nio.FloatBuffer matrices) {
        org.kylepitcock.legacyconnector.compat.jdk.GlCompat.glUniformMatrix4(location, transpose, matrices);
    }

    // ------------------------------------------------------------------ framebuffer objects (GL 3.0 on every modern context)

    public static int func_153165_e() {
        return RenderSystem.isOnRenderThread() ? com.mojang.blaze3d.platform.GlStateManager.glGenFramebuffers() : -1;
    }

    public static int func_153185_f() {
        return RenderSystem.isOnRenderThread() ? com.mojang.blaze3d.platform.GlStateManager.glGenRenderbuffers() : -1;
    }

    public static int func_153167_i(int target) {
        return RenderSystem.isOnRenderThread() ? com.mojang.blaze3d.platform.GlStateManager.glCheckFramebufferStatus(target) : -1;
    }

    /**
     * Binds a framebuffer. Framebuffer 0 was the screen in 1.7.10; the modern game draws into its main render target instead, so
     * a mod "returning to the screen" gets that target.
     */
    public static void func_153171_g(int target, int framebuffer) {
        if (org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.on) org.kylepitcock.legacyconnector.client.renderoracle.RenderTrace.op("OGH.func_153171_g", target, framebuffer);
        if (!RenderSystem.isOnRenderThread()) return;
        RenderContext.mcc$beforeTargetChange();
        if (framebuffer == 0) {
            var main = net.minecraft.client.Minecraft.getInstance().getMainRenderTarget();
            if (main != null) framebuffer = main.frameBufferId;
        }
        com.mojang.blaze3d.platform.GlStateManager._glBindFramebuffer(target, framebuffer);
    }

    public static void func_153174_h(int framebuffer) {
        if (RenderSystem.isOnRenderThread()) com.mojang.blaze3d.platform.GlStateManager._glDeleteFramebuffers(framebuffer);
    }

    public static void func_153176_h(int target, int renderbuffer) {
        if (RenderSystem.isOnRenderThread()) com.mojang.blaze3d.platform.GlStateManager._glBindRenderbuffer(target, renderbuffer);
    }

    public static void func_153184_g(int renderbuffer) {
        if (RenderSystem.isOnRenderThread()) com.mojang.blaze3d.platform.GlStateManager._glDeleteRenderbuffers(renderbuffer);
    }

    public static void func_153186_a(int target, int internalFormat, int width, int height) {
        if (RenderSystem.isOnRenderThread()) com.mojang.blaze3d.platform.GlStateManager._glRenderbufferStorage(target, internalFormat, width, height);
    }

    public static void func_153188_a(int target, int attachment, int textureTarget, int texture, int level) {
        if (RenderSystem.isOnRenderThread()) com.mojang.blaze3d.platform.GlStateManager._glFramebufferTexture2D(target, attachment, textureTarget, texture, level);
    }

    public static void func_153190_b(int target, int attachment, int renderbufferTarget, int renderbuffer) {
        if (RenderSystem.isOnRenderThread()) {
            com.mojang.blaze3d.platform.GlStateManager._glFramebufferRenderbuffer(target, attachment, renderbufferTarget, renderbuffer);
        }
    }
}

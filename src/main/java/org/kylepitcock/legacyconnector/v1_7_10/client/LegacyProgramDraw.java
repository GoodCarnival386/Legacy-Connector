package org.kylepitcock.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import org.joml.Matrix4f;
import org.kylepitcock.legacyconnector.compat.jdk.LegacyPrograms;

/**
 * Draws legacy geometry with the legacy shader program bound at the time ({@link LegacyPrograms#active()}), as 1.7.10 and 1.12.2 did: the
 * vertices go to the GPU right away with the program's translated shaders, the fixed-function matrices it reads set from the emulated GL
 * matrices, the textures legacy code bound (unit 0 and the other units its sampler uniforms name), and the emulated blend, depth and colour-mask state. Used by {@link LegacyVertices}
 * (Tessellator, glBegin, 1.12.2 buffers) and by the framebuffers' full-screen draw (post-processing passes).
 *
 * <p>Render thread only. Geometry drawn without a bound program goes the usual way (batched into the modern render types).</p>
 */
public final class LegacyProgramDraw {
    private static ByteBufferBuilder bytes;
    private static VertexBuffer buffer;

    private LegacyProgramDraw() {}

    /** The modern format the translated vertex shaders read: position, UV0, colour, normal (LegacyGlsl.ATTRIBUTES, same order). */
    private static final VertexFormat FORMAT = DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL;

    /**
     * A legacy draw while a program is bound: true when it was drawn here. Lines and points are left to the usual path (they have no
     * counterpart that a program's fragment stage could shade the same way).
     */
    static boolean draw(RenderContext.State st, LegacyVertices.Snapshot s) {
        if (!LegacyPrograms.bound()) return false;
        LegacyPrograms.Linked program = LegacyPrograms.active(LegacyPrograms.LAYOUT_TESSELLATOR);
        if (program == null) return false;
        int mode = s.mode();
        if (mode == LegacyVertices.GL_LINES || mode == LegacyVertices.GL_LINE_LOOP || mode == LegacyVertices.GL_LINE_STRIP
                || mode == LegacyVertices.GL_POINTS) return false;
        List<double[]> v = s.vertices();
        int n = v.size();
        if (n < 3) return true;
        int current = RenderContext.argbQuiet(st);
        BufferBuilder b = begin();
        switch (mode) {
            case LegacyVertices.GL_QUADS -> {
                for (int i = 0; i + 3 < n; i += 4) quad(b, s, current, v.get(i), v.get(i + 1), v.get(i + 2), v.get(i + 3));
            }
            case LegacyVertices.GL_TRIANGLES -> {
                for (int i = 0; i + 2 < n; i += 3) quad(b, s, current, v.get(i), v.get(i + 1), v.get(i + 2), v.get(i + 2));
            }
            case LegacyVertices.GL_TRIANGLE_FAN, LegacyVertices.GL_POLYGON -> {
                for (int i = 1; i + 1 < n; i++) quad(b, s, current, v.get(0), v.get(i), v.get(i + 1), v.get(i + 1));
            }
            case LegacyVertices.GL_TRIANGLE_STRIP -> {
                for (int i = 0; i + 2 < n; i++) {
                    if ((i & 1) == 0) quad(b, s, current, v.get(i), v.get(i + 1), v.get(i + 2), v.get(i + 2));
                    else quad(b, s, current, v.get(i + 1), v.get(i), v.get(i + 2), v.get(i + 2));
                }
            }
            case LegacyVertices.GL_QUAD_STRIP -> {
                for (int i = 0; i + 3 < n; i += 2) quad(b, s, current, v.get(i), v.get(i + 1), v.get(i + 3), v.get(i + 2));
            }
            default -> {
            }
        }
        MeshData mesh = b.build();
        if (mesh == null) return true;
        // what the context batched so far was drawn before this in 1.7.10 and 1.12: drawn now (a post-processing pass reads the target the
        // geometry before it went to; left batched it landed on top of the pass at the end of the frame)
        RenderContext.mcc$beforeTargetChange();
        Matrix4f modelView = modelView(st), projection = projection(st);
        int texture = boundTexture();
        submit(program, mesh, modelView, projection, st.textureMatrix, texture, alphaRef(st), st.blend, st.blendSrc, st.blendDst, st.depthTest, st.depthFunc,
                st.depthWrite, st.colorWrite);
        return true;
    }

    /**
     * Draws a texture over a w x h target with the bound program, the way 1.7.10's {@code Framebuffer.framebufferRender} did: an orthographic
     * projection of the window, the quad pushed to z -2000, UVs over the used part of the texture, no blending, no depth, alpha not written.
     * False when no program is bound (the caller draws the plain way).
     */
    public static boolean fullscreen(int textureId, int width, int height, float uMax, float vMax) {
        if (!LegacyPrograms.bound()) return false;
        LegacyPrograms.Linked program = LegacyPrograms.active(LegacyPrograms.LAYOUT_TESSELLATOR);
        if (program == null) return false;
        BufferBuilder b = begin();
        b.addVertex(0, height, 0).setUv(0, 0).setColor(-1).setNormal(0, 0, 1);
        b.addVertex(width, height, 0).setUv(uMax, 0).setColor(-1).setNormal(0, 0, 1);
        b.addVertex(width, 0, 0).setUv(uMax, vMax).setColor(-1).setNormal(0, 0, 1);
        b.addVertex(0, 0, 0).setUv(0, vMax).setColor(-1).setNormal(0, 0, 1);
        MeshData mesh = b.build();
        if (mesh == null) return true;
        Matrix4f projection = new Matrix4f().setOrtho(0, width, height, 0, 1000, 3000);
        Matrix4f modelView = new Matrix4f().translation(0, 0, -2000);
        RenderSystem.viewport(0, 0, width, height);
        submit(program, mesh, modelView, projection, null, textureId, -1.0F, false, 770, 771, false, 515, false, 0x7);
        return true;
    }

    private static BufferBuilder begin() {
        if (bytes == null) bytes = new ByteBufferBuilder(1 << 16);
        return new BufferBuilder(bytes, VertexFormat.Mode.QUADS, FORMAT);
    }

    private static void quad(BufferBuilder b, LegacyVertices.Snapshot s, int current, double[] a, double[] c1, double[] c2, double[] c3) {
        vertex(b, s, current, a);
        vertex(b, s, current, c1);
        vertex(b, s, current, c2);
        vertex(b, s, current, c3);
    }

    private static void vertex(BufferBuilder b, LegacyVertices.Snapshot s, int current, double[] v) {
        // corners with a colour of their own keep it, the others take the current colour (1.7.10: glColor unless the Tessellator set one)
        int argb = v.length > 7 && v[7] != 0 ? (int) (long) v[5] : current;
        float nx = s.nx(), ny = s.ny(), nz = s.nz();
        if (v.length > 9) {
            int packed = (int) v[9];
            if ((packed & 0x1000000) != 0) {
                nx = (byte) packed / 127.0F;
                ny = (byte) (packed >> 8) / 127.0F;
                nz = (byte) (packed >> 16) / 127.0F;
            }
        }
        b.addVertex((float) v[0], (float) v[1], (float) v[2]).setUv((float) v[3], (float) v[4]).setColor(argb).setNormal(nx, ny, nz);
    }

    /** gl_ModelViewMatrix as legacy code sees it: the context pose, with the camera the modern renderer keeps in its own model-view. */
    private static Matrix4f modelView(RenderContext.State st) {
        PoseStack pose = RenderContext.pose();
        Matrix4f m = pose == null ? new Matrix4f() : new Matrix4f(pose.last().pose());
        if (st.projection == null) m.mulLocal(RenderSystem.getModelViewMatrix());
        return m;
    }

    private static Matrix4f projection(RenderContext.State st) {
        return new Matrix4f(st.projection != null ? st.projection : RenderSystem.getProjectionMatrix());
    }

    private static int boundTexture() {
        GlStateManager._activeTexture(33984);
        var tex = RenderContext.bindMainTextureToGl();
        return tex == null ? -1 : tex.getId();
    }

    /**
     * The fixed-function alpha test the program's output still went through: the reference for GL_GREATER (and GL_GEQUAL, the same to within
     * one step), -1 when it was off or always passed; other functions are rare in mods and drawn as off.
     */
    private static float alphaRef(RenderContext.State st) {
        if (!st.alphaTest) return -1.0F;
        return st.alphaFunc == 516 || st.alphaFunc == 518 ? st.alphaRef : -1.0F;
    }

    private static void submit(LegacyPrograms.Linked program, MeshData mesh, Matrix4f modelView, Matrix4f projection, Matrix4f texture, int textureId, float alphaRef,
            boolean blend, int blendSrc, int blendDst, boolean depthTest, int depthFunc, boolean depthWrite, int colorWrite) {
        if (buffer == null) buffer = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        if (blend) {
            RenderSystem.enableBlend();
            RenderContext.applyBlend(blendSrc, blendDst);
        } else {
            RenderSystem.disableBlend();
        }
        if (depthTest) {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(depthFunc);
        } else {
            RenderSystem.disableDepthTest();
        }
        RenderSystem.depthMask(depthWrite);
        RenderSystem.colorMask((colorWrite & 1) != 0, (colorWrite & 2) != 0, (colorWrite & 4) != 0, (colorWrite & 8) != 0);
        RenderSystem.disableCull();
        if (textureId >= 0) {
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(textureId);
        }
        int extra = bindUnitTextures();
        try {
            buffer.bind();
            buffer.upload(mesh);
            LegacyPrograms.bind(program, modelView, projection, texture, alphaRef);
            buffer.draw();
        } finally {
            VertexBuffer.unbind();
            LegacyPrograms.unbind();
            // the state the modern render types expect to find
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515);
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(true, true, true, true);
            RenderSystem.enableCull();
            if (extra != 0) GlStateManager._activeTexture(33984);
        }
    }

    /**
     * Binds the textures legacy code bound on units 1-11 (a post-processing pass's depth and colour inputs) on those units for the draw, as GL had
     * them bound; the modern renderer binds its own on its next draw. Names that are no texture (deleted since) are left out: binding one is an
     * error on the core profile. Returns how many units were bound.
     */
    private static int bindUnitTextures() {
        int n = 0;
        // GlStateManager tracks 12 units (its cache must follow every bind); 1.7.10/1.12 mods' passes use far fewer
        for (int unit = 1; unit < 12; unit++) {
            int tex = RenderContext.unitTexture(unit);
            if (tex == 0 || !org.lwjgl.opengl.GL11C.glIsTexture(tex)) continue;
            GlStateManager._activeTexture(33984 + unit);
            GlStateManager._bindTexture(tex);
            n++;
        }
        return n;
    }
}

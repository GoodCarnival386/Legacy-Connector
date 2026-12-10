package legacyconnector.v1_7_10.net.minecraft.client.shader;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

/**
 * 1.7.10 framebuffer, backed by a modern {@link RenderTarget}: a mod's own framebuffer is a {@link TextureTarget} of its size, and
 * {@link #mcc$main()} ({@code Minecraft.getFramebuffer()}) is the game's main target. The public ids (framebuffer object, colour texture,
 * depth buffer) are the real GL ids, so legacy code that binds them itself ({@code OpenGlHelper.func_153171_g}) reaches the right target.
 * {@link #framebufferRender} draws the colour texture over the bound target; with a legacy shader program bound it draws through that program
 * (post-processing passes, see LegacyProgramDraw).
 */
public class Framebuffer {
    private static Framebuffer main;

    public int framebufferTextureWidth;
    public int framebufferTextureHeight;
    public int framebufferWidth;
    public int framebufferHeight;
    public boolean useDepth = true;
    public int framebufferObject = -1;
    public int framebufferTexture = -1;
    public int depthBuffer = -1;
    public float[] framebufferColor = {1.0F, 1.0F, 1.0F, 0.0F};
    public int framebufferFilter = 9728;
    private RenderTarget mcc$target;
    private final boolean mcc$isMain;

    public Framebuffer() {
        this.mcc$isMain = false;
    }

    public Framebuffer(int width, int height, boolean useDepth) {
        this.useDepth = useDepth;
        this.mcc$isMain = false;
        createBindFramebuffer(width, height);
    }

    private Framebuffer(RenderTarget target) {
        this.useDepth = target.useDepth;
        this.mcc$isMain = true;
        this.mcc$target = target;
        mcc$sync();
    }

    /** The game's main framebuffer ({@code Minecraft.getFramebuffer()}). */
    public static synchronized Framebuffer mcc$main() {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        if (main == null || main.mcc$target != target) main = new Framebuffer(target);
        main.mcc$sync();
        return main;
    }

    /** The modern target (null before it was created). */
    public RenderTarget mcc$target() {
        return mcc$target;
    }

    private void mcc$sync() {
        if (mcc$target == null) return;
        framebufferWidth = mcc$target.viewWidth;
        framebufferHeight = mcc$target.viewHeight;
        framebufferTextureWidth = mcc$target.width;
        framebufferTextureHeight = mcc$target.height;
        framebufferObject = mcc$target.frameBufferId;
        framebufferTexture = mcc$target.getColorTextureId();
        depthBuffer = useDepth ? mcc$target.getDepthTextureId() : -1;
        framebufferFilter = mcc$target.filterMode;
    }

    private static boolean renderThread() {
        return RenderSystem.isOnRenderThread();
    }

    /** Creates (or resizes) the target; like 1.7.10 it leaves no framebuffer of its own bound (binding "0" is the main target here). */
    public void createBindFramebuffer(int width, int height) {
        framebufferWidth = framebufferTextureWidth = width;
        framebufferHeight = framebufferTextureHeight = height;
        if (mcc$isMain || !renderThread() || width <= 0 || height <= 0) return;
        // through Object: an implicit TextureTarget -> RenderTarget upcast makes the verifier load both client classes to check the subtype (a
        // dedicated server refuses that when it loads this class); a checkcast is only resolved when it runs
        if (mcc$target == null) mcc$target = (RenderTarget) (Object) new TextureTarget(width, height, useDepth, Minecraft.ON_OSX);
        else if (mcc$target.width != width || mcc$target.height != height) mcc$target.resize(width, height, Minecraft.ON_OSX);
        mcc$target.setClearColor(framebufferColor[0], framebufferColor[1], framebufferColor[2], framebufferColor[3]);
        mcc$sync();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
    }

    public void createFramebuffer(int width, int height) {
        createBindFramebuffer(width, height);
    }

    public void deleteFramebuffer() {
        if (mcc$isMain || mcc$target == null || !renderThread()) return;
        mcc$target.destroyBuffers();
        mcc$target = null;
        framebufferObject = framebufferTexture = depthBuffer = -1;
    }

    public void checkFramebufferComplete() {
        if (mcc$target != null && renderThread()) mcc$target.checkStatus();
    }

    public void setFramebufferFilter(int filter) {
        framebufferFilter = filter;
        if (mcc$target != null && renderThread()) mcc$target.setFilterMode(filter);
    }

    public void bindFramebufferTexture() {
        if (mcc$target != null && renderThread()) GlStateManager._bindTexture(mcc$target.getColorTextureId());
    }

    public void unbindFramebufferTexture() {
        if (renderThread()) GlStateManager._bindTexture(0);
    }

    public void bindFramebuffer(boolean setViewport) {
        if (mcc$target != null && renderThread()) mcc$target.bindWrite(setViewport);
    }

    public void unbindFramebuffer() {
        if (!renderThread()) return;
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    public void setFramebufferColor(float r, float g, float b, float a) {
        framebufferColor = new float[] {r, g, b, a};
        if (mcc$target != null) mcc$target.setClearColor(r, g, b, a);
    }

    public void framebufferClear() {
        if (mcc$target == null || !renderThread()) return;
        mcc$target.setClearColor(framebufferColor[0], framebufferColor[1], framebufferColor[2], framebufferColor[3]);
        mcc$target.clear(Minecraft.ON_OSX);
    }

    /**
     * Draws the colour texture over the bound framebuffer (1.7.10 drew it to whatever was bound). A framebuffer drawn onto itself is a draw to
     * the window: legacy code binds "framebuffer 0" for the window, which here is the main target, so the game's final draw of the main target
     * to the screen arrives as one.
     */
    public void framebufferRender(int width, int height) {
        if (mcc$target == null || !renderThread()) return;
        float u = framebufferTextureWidth > 0 ? (float) framebufferWidth / framebufferTextureWidth : 1.0F;
        float v = framebufferTextureHeight > 0 ? (float) framebufferHeight / framebufferTextureHeight : 1.0F;
        if (GlStateManager._getInteger(0x8CA6) == mcc$target.frameBufferId) GlStateManager._glBindFramebuffer(36160, 0); // GL_DRAW_FRAMEBUFFER_BINDING
        if (org.kylepitcock.legacyconnector.v1_7_10.client.LegacyProgramDraw.fullscreen(mcc$target.getColorTextureId(), width, height, u, v)) return;
        mcc$target.blitToScreen(width, height, true);
    }
}

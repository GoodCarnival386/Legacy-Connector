package org.kylebeep.legacyconnector.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

/**
 * The depth buffer of a legacy {@code Framebuffer} by its number. {@code depthBuffer} was a renderbuffer up to 1.12.2, and mods hang the game's on a framebuffer of
 * their own ({@code glFramebufferRenderbuffer}) to draw a glow or an outline behind what is in front of it; it is a texture today, so the driver refused the call and
 * the mod drew without depth, or into a framebuffer that is not complete. The number stays that of the texture (a few mods read it as one), and the renderbuffer
 * calls know it: attaching hangs the texture there, binding binds nothing.
 *
 * <p>Renderbuffers and textures are numbered apart, so a mod's own renderbuffer could have the same number. The low numbers of renderbuffers are taken before the
 * first of these numbers is given out: what a mod makes after that is out of the way of the game's textures, and what it made before is a renderbuffer already.
 */
public final class SharedDepth {
    private SharedDepth() {}

    private static final int TAKEN = 16384;
    private static final Set<Integer> GIVEN = ConcurrentHashMap.newKeySet();
    private static int last = -1;
    private static boolean taken;

    /** A legacy framebuffer's {@code depthBuffer} for this depth texture. */
    public static int number(int texture) {
        if (texture > 0 && (texture != last || !taken)) {
            GIVEN.add(texture);
            last = texture;
            if (!taken && RenderSystem.isOnRenderThread()) {
                taken = true;
                GL30C.glGenRenderbuffers(new int[TAKEN]);
            }
        }
        return texture;
    }

    private static boolean texture(int number) {
        return number > 0 && GIVEN.contains(number) && !GL30C.glIsRenderbuffer(number) && GL11C.glIsTexture(number);
    }

    /** {@code glBindRenderbuffer} of a legacy mod, on the render thread. */
    public static void bind(int target, int renderbuffer) {
        GL30C.glBindRenderbuffer(target, texture(renderbuffer) ? 0 : renderbuffer);
    }

    /** {@code glFramebufferRenderbuffer} of a legacy mod, on the render thread. */
    public static void attach(int target, int attachment, int renderbufferTarget, int renderbuffer) {
        if (!texture(renderbuffer)) {
            GL30C.glFramebufferRenderbuffer(target, attachment, renderbufferTarget, renderbuffer);
            return;
        }
        var main = Minecraft.getInstance().getMainRenderTarget();
        if (attachment == GL30C.GL_DEPTH_ATTACHMENT || renderbuffer != main.getDepthTextureId() || main.isStencilEnabled()) {
            GL30C.glFramebufferTexture2D(target, attachment, GL11C.GL_TEXTURE_2D, renderbuffer, 0);
            return;
        }
        // the game's as a stencil too, as a mod may once MinecraftForgeClient.getStencilBits has answered 8; the main target gets one when it is needed
        boolean depthToo = attachment == GL30C.GL_DEPTH_STENCIL_ATTACHMENT
                || GL30C.glGetFramebufferAttachmentParameteri(target, GL30C.GL_DEPTH_ATTACHMENT, GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE) == GL11C.GL_TEXTURE
                && GL30C.glGetFramebufferAttachmentParameteri(target, GL30C.GL_DEPTH_ATTACHMENT, GL30C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME) == renderbuffer;
        int draw = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING), read = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING), old = main.frameBufferId;
        int bound = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D);
        main.enableStencil(); // makes its framebuffer and both textures anew
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, draw == old ? main.frameBufferId : draw);
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, read == old ? main.frameBufferId : read);
        if (GL11C.glIsTexture(bound)) GlStateManager._bindTexture(bound);
        int now = number(main.getDepthTextureId());
        GL30C.glFramebufferTexture2D(target, GL30C.GL_STENCIL_ATTACHMENT, GL11C.GL_TEXTURE_2D, now, 0);
        if (depthToo) GL30C.glFramebufferTexture2D(target, GL30C.GL_DEPTH_ATTACHMENT, GL11C.GL_TEXTURE_2D, now, 0);
    }
}

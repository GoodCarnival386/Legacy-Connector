package legacyconnector.v1_7_10.net.minecraft.client.renderer.texture;

/** Base of textures with an OpenGL texture of their own: the texture is created on first use and deleted by {@link #deleteGlTexture}. */
public abstract class AbstractTexture implements ITextureObject {
    protected int glTextureId = -1;

    @Override
    public int getGlTextureId() {
        if (glTextureId == -1) {
            if (!com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) return 0; // no GL context here: a native call aborts the JVM
            glTextureId = org.kylebeep.legacyconnector.v1_7_10.client.TextureNames.next();
        }
        return glTextureId;
    }

    public void deleteGlTexture() {
        if (glTextureId != -1 && com.mojang.blaze3d.systems.RenderSystem.isOnRenderThread()) {
            org.kylebeep.legacyconnector.v1_7_10.client.TextureNames.delete(glTextureId);
            glTextureId = -1;
        }
    }
}

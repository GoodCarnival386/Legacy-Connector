package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 husk renderer: the zombie, a sixteenth bigger, with the husk's texture. */
public class RenderHusk extends RenderZombie {
    private static final ResourceLocation HUSK_TEXTURES = new ResourceLocation("textures/entity/zombie/husk.png");

    public RenderHusk(RenderManager renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    protected void preRenderCallback(EntityZombie entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(1.0625F, 1.0625F, 1.0625F);
        super.preRenderCallback(entitylivingbaseIn, partialTickTime);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityZombie entity) {
        return HUSK_TEXTURES;
    }
}

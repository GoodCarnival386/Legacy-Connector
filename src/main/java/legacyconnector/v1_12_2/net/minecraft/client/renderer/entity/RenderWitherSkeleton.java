package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.AbstractSkeleton;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 wither skeleton renderer: the skeleton's, a fifth bigger. */
public class RenderWitherSkeleton extends RenderSkeleton {
    private static final ResourceLocation WITHER_SKELETON_TEXTURES = new ResourceLocation("textures/entity/skeleton/wither_skeleton.png");

    public RenderWitherSkeleton(RenderManager p_i47188_1_) {
        super(p_i47188_1_);
    }

    @Override
    protected ResourceLocation getEntityTexture(AbstractSkeleton entity) {
        return WITHER_SKELETON_TEXTURES;
    }

    @Override
    protected void preRenderCallback(AbstractSkeleton entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(1.2F, 1.2F, 1.2F);
    }
}

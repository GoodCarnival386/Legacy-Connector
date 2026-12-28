package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 elder guardian renderer: the guardian's, 2.35 times as big, with its own picture. */
public class RenderElderGuardian extends RenderGuardian {
    private static final ResourceLocation GUARDIAN_ELDER_TEXTURE = new ResourceLocation("textures/entity/guardian_elder.png");

    public RenderElderGuardian(RenderManager renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    protected void preRenderCallback(EntityGuardian entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(2.35F, 2.35F, 2.35F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityGuardian entity) {
        return GUARDIAN_ELDER_TEXTURE;
    }
}

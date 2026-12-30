package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelMagmaCube;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMagmaCube;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 magma cube renderer: stretched as it hops, in its size. */
public class RenderMagmaCube extends RenderLiving<EntityMagmaCube> {
    private static final ResourceLocation MAGMA_CUBE_TEXTURES = new ResourceLocation("textures/entity/slime/magmacube.png");

    public RenderMagmaCube(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelMagmaCube(), 0.25F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityMagmaCube entity) {
        return MAGMA_CUBE_TEXTURES;
    }

    @Override
    protected void preRenderCallback(EntityMagmaCube entitylivingbaseIn, float partialTickTime) {
        int size = entitylivingbaseIn.getSlimeSize();
        float prev = EntityMagmaCube.mcc$get$prevSquishFactor(entitylivingbaseIn);
        float squish = (prev + (EntityMagmaCube.mcc$get$squishFactor(entitylivingbaseIn) - prev) * partialTickTime) / ((float) size * 0.5F + 1.0F);
        float f = 1.0F / (squish + 1.0F);
        GlStateManager.scale(f * (float) size, 1.0F / f * (float) size, f * (float) size);
    }
}

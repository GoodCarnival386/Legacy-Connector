package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelIllager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityVindicator;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHandSide;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 vindicator renderer: its axe shows while it attacks. */
public class RenderVindicator extends RenderLiving<EntityMob> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/illager/vindicator.png");

    public RenderVindicator(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelIllager(0.0F, 0.0F, 64, 64), 0.5F);
        addLayer(new LayerHeldItem(this) {
            @Override
            public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                    float headPitch, float scale) {
                if (((EntityVindicator) entity).isAggressive()) {
                    super.doRenderLayer(entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
                }
            }

            @Override
            protected void translateToHand(EnumHandSide handSide) {
                ((ModelIllager) livingEntityRenderer.getMainModel()).getArm(handSide).postRender(0.0625F);
            }
        });
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityMob entity) {
        return TEXTURE;
    }

    @Override
    protected void preRenderCallback(EntityMob entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(0.9375F, 0.9375F, 0.9375F);
    }

    /** Kept for what was built against the class before it took every monster, as the original does. */
    protected ResourceLocation getEntityTexture(EntityVindicator entity) {
        return getEntityTexture((EntityMob) entity);
    }

    /** See above. */
    protected void preRenderCallback(EntityVindicator entity, float partialTickTime) {
        preRenderCallback((EntityMob) entity, partialTickTime);
    }
}

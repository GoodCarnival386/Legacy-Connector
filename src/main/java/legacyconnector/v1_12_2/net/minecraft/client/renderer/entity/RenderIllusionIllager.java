package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelIllager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityIllusionIllager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHandSide;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;

/** 1.12.2 illusioner renderer: the illager with its hat; invisible, it is drawn at the four wavering places of its images. */
public class RenderIllusionIllager extends RenderLiving<EntityMob> {
    private static final ResourceLocation ILLUSIONIST = new ResourceLocation("textures/entity/illager/illusionist.png");

    public RenderIllusionIllager(RenderManager p_i47477_1_) {
        super(p_i47477_1_, new ModelIllager(0.0F, 0.0F, 64, 64), 0.5F);
        addLayer(new LayerHeldItem(this) {
            @Override
            public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                    float headPitch, float scale) {
                if (((EntityIllusionIllager) entity).isSpellcasting() || ((EntityIllusionIllager) entity).isAggressive()) {
                    super.doRenderLayer(entity, limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch, scale);
                }
            }

            @Override
            protected void translateToHand(EnumHandSide handSide) {
                ((ModelIllager) livingEntityRenderer.getMainModel()).getArm(handSide).postRender(0.0625F);
            }
        });
        ((ModelIllager) getMainModel()).hat.showModel = true;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityMob entity) {
        return ILLUSIONIST;
    }

    @Override
    protected void preRenderCallback(EntityMob entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public void doRender(EntityMob entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (!entity.isInvisible()) {
            super.doRender(entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        Vec3d[] images = ((EntityIllusionIllager) entity).getRenderLocations(partialTicks);
        float age = handleRotationFloat(entity, partialTicks);
        for (int i = 0; i < images.length; ++i) {
            super.doRender(entity, x + images[i].x + (double) MathHelper.cos((float) i + age * 0.5F) * 0.025D,
                    y + images[i].y + (double) MathHelper.cos((float) i + age * 0.75F) * 0.0125D,
                    z + images[i].z + (double) MathHelper.cos((float) i + age * 0.7F) * 0.025D, entityYaw, partialTicks);
        }
    }

    @Override
    public void renderName(EntityMob entity, double x, double y, double z) {
        super.renderName(entity, x, y, z);
    }

    @Override
    protected boolean isVisible(EntityMob entitylivingbaseIn) {
        return true;
    }
}

package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelEnderMite;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityEndermite;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 endermite renderer; a dying one ends on its back. */
public class RenderEndermite extends RenderLiving<EntityEndermite> {
    private static final ResourceLocation ENDERMITE_TEXTURES = new ResourceLocation("textures/entity/endermite.png");

    public RenderEndermite(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelEnderMite(), 0.3F);
    }

    @Override
    protected float getDeathMaxRotation(EntityEndermite entityLivingBaseIn) {
        return 180.0F;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityEndermite entity) {
        return ENDERMITE_TEXTURES;
    }
}

package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelSilverfish;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySilverfish;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 silverfish renderer; a dying one ends on its back. */
public class RenderSilverfish extends RenderLiving<EntitySilverfish> {
    private static final ResourceLocation SILVERFISH_TEXTURES = new ResourceLocation("textures/entity/silverfish.png");

    public RenderSilverfish(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelSilverfish(), 0.3F);
    }

    @Override
    protected float getDeathMaxRotation(EntitySilverfish entityLivingBaseIn) {
        return 180.0F;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySilverfish entity) {
        return SILVERFISH_TEXTURES;
    }
}

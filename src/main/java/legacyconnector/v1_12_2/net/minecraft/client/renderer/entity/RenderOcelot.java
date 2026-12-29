package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelOcelot;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 ocelot renderer: the wild one and the three tame coats, a tame one a fifth smaller. The game draws its own cats itself. */
public class RenderOcelot extends RenderLiving<EntityOcelot> {
    private static final ResourceLocation BLACK_OCELOT_TEXTURES = new ResourceLocation("textures/entity/cat/black.png");
    private static final ResourceLocation RED_OCELOT_TEXTURES = new ResourceLocation("textures/entity/cat/red.png");
    private static final ResourceLocation SIAMESE_OCELOT_TEXTURES = new ResourceLocation("textures/entity/cat/siamese.png");
    private static final ResourceLocation OCELOT_TEXTURES = new ResourceLocation("textures/entity/cat/ocelot.png");

    public RenderOcelot(RenderManager p_i47199_1_) {
        super(p_i47199_1_, new ModelOcelot(), 0.4F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityOcelot entity) {
        return switch (entity.getTameSkin()) {
            case 1 -> BLACK_OCELOT_TEXTURES;
            case 2 -> RED_OCELOT_TEXTURES;
            case 3 -> SIAMESE_OCELOT_TEXTURES;
            default -> OCELOT_TEXTURES;
        };
    }

    @Override
    protected void preRenderCallback(EntityOcelot entitylivingbaseIn, float partialTickTime) {
        super.preRenderCallback(entitylivingbaseIn, partialTickTime);
        if (entitylivingbaseIn.isTamed()) GlStateManager.scale(0.8F, 0.8F, 0.8F);
    }
}

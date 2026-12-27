package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** Pig renderer (also the base of mod pigs). */
public class RenderPig extends RenderLiving {
    private static final ResourceLocation pigTextures = new ResourceLocation("textures/entity/pig/pig.png");

    private static final ResourceLocation saddledPigTextures = new ResourceLocation("textures/entity/pig/pig_saddle.png");

    public RenderPig(ModelBase model, ModelBase saddle, float shadowSize) {
        super(model, shadowSize);
        setRenderPassModel(saddle);
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig pig) {
        return pigTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig pig ? getEntityTexture(pig) : pigTextures;
    }

    /** The saddle, over the pig that wears one. */
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig pig, int pass, float partialTicks) {
        if (pass != 0 || !pig.getSaddled()) return -1;
        bindTexture(saddledPigTextures);
        return 1;
    }

    @Override
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, int pass, float partialTicks) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig pig ? shouldRenderPass(pig, pass, partialTicks) : -1;
    }
}

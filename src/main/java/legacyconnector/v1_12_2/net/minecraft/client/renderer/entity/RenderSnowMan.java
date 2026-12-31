package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelSnowMan;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerSnowmanHead;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntitySnowman;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 snow golem renderer. */
public class RenderSnowMan extends RenderLiving<EntitySnowman> {
    private static final ResourceLocation SNOW_MAN_TEXTURES = new ResourceLocation("textures/entity/snowman.png");

    public RenderSnowMan(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelSnowMan(), 0.5F);
        addLayer(new LayerSnowmanHead(this));
    }

    @Override
    public ModelSnowMan getMainModel() {
        return (ModelSnowMan) super.getMainModel();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySnowman entity) {
        return SNOW_MAN_TEXTURES;
    }
}

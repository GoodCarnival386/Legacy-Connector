package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelPig;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerSaddle;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 pig renderer. */
public class RenderPig extends RenderLiving<EntityPig> {
    private static final ResourceLocation PIG_TEXTURES = new ResourceLocation("textures/entity/pig/pig.png");
    private static final ResourceLocation TEXTURE = PIG_TEXTURES; // the name here before; nothing is drawn from it

    public RenderPig(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelPig(), 0.7F);
        addLayer(new LayerSaddle(this));
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityPig entity) {
        return PIG_TEXTURES;
    }
}

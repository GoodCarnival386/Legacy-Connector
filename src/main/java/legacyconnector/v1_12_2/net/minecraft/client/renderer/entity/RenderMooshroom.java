package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelCow;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerMooshroomMushroom;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMooshroom;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 mooshroom renderer: the cow with red mushrooms on its back and head. */
public class RenderMooshroom extends RenderLiving<EntityMooshroom> {
    private static final ResourceLocation MOOSHROOM_TEXTURES = new ResourceLocation("textures/entity/cow/mooshroom.png");

    public RenderMooshroom(RenderManager p_i47200_1_) {
        super(p_i47200_1_, new ModelCow(), 0.7F);
        addLayer(new LayerMooshroomMushroom(this));
    }

    @Override
    public ModelCow getMainModel() {
        return (ModelCow) super.getMainModel();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityMooshroom entity) {
        return MOOSHROOM_TEXTURES;
    }
}

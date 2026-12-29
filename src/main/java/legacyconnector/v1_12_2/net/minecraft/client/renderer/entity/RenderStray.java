package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerStrayClothing;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.AbstractSkeleton;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 stray renderer: the skeleton under a layer of rags. */
public class RenderStray extends RenderSkeleton {
    private static final ResourceLocation STRAY_SKELETON_TEXTURES = new ResourceLocation("textures/entity/skeleton/stray.png");

    public RenderStray(RenderManager p_i47191_1_) {
        super(p_i47191_1_);
        addLayer(new LayerStrayClothing(this));
    }

    @Override
    protected ResourceLocation getEntityTexture(AbstractSkeleton entity) {
        return STRAY_SKELETON_TEXTURES;
    }
}

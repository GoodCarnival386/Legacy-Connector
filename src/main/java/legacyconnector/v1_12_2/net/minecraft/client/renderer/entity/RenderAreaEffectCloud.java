package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityAreaEffectCloud;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 lingering cloud renderer: draws nothing, the cloud is its particles. */
public class RenderAreaEffectCloud extends Render<EntityAreaEffectCloud> {
    public RenderAreaEffectCloud(RenderManager manager) {
        super(manager);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityAreaEffectCloud entity) {
        return null;
    }
}

package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelWitch;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerHeldItemWitch;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityWitch;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 witch renderer. */
public class RenderWitch extends RenderLiving<EntityWitch> {
    private static final ResourceLocation WITCH_TEXTURES = new ResourceLocation("textures/entity/witch.png");

    public RenderWitch(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelWitch(0.0F), 0.5F);
        addLayer(new LayerHeldItemWitch(this));
    }

    @Override
    public ModelWitch getMainModel() {
        return (ModelWitch) super.getMainModel();
    }

    /** Holding something, she lifts it to her nose. */
    @Override
    public void doRender(EntityWitch entity, double x, double y, double z, float entityYaw, float partialTicks) {
        ((ModelWitch) mainModel).holdingItem = !entity.getHeldItemMainhand().isEmpty();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    public void transformHeldFull3DItemLayer() {
        GlStateManager.translate(0.0F, 0.1875F, 0.0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityWitch entity) {
        return WITCH_TEXTURES;
    }

    @Override
    protected void preRenderCallback(EntityWitch entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(0.9375F, 0.9375F, 0.9375F);
    }
}

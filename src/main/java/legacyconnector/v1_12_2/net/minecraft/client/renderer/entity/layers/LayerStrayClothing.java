package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelSkeleton;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityStray;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 stray layer: the rags over its bones. */
public class LayerStrayClothing implements LayerRenderer<EntityStray> {
    private static final ResourceLocation STRAY_CLOTHES_TEXTURES = new ResourceLocation("textures/entity/skeleton/stray_overlay.png");
    private final ModelSkeleton layerModel = new ModelSkeleton(0.25F, true);
    private final RenderLivingBase<?> renderer;

    public LayerStrayClothing(RenderLivingBase<?> renderer) {
        this.renderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityStray entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        layerModel.setModelAttributes(renderer.getMainModel());
        layerModel.setLivingAnimations(entity, limbSwing, limbSwingAmount, partialTicks);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        renderer.bindTexture(STRAY_CLOTHES_TEXTURES);
        layerModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}

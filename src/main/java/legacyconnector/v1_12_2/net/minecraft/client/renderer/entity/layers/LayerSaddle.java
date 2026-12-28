package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelPig;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderPig;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 pig layer: the saddle. */
public class LayerSaddle implements LayerRenderer<EntityPig> {
    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/entity/pig/pig_saddle.png");
    private final ModelPig pigModel = new ModelPig(0.5F);
    private final RenderPig pigRenderer;

    public LayerSaddle(RenderPig renderer) {
        this.pigRenderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityPig entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        if (!entity.getSaddled()) return;
        pigRenderer.bindTexture(TEXTURE);
        pigModel.setModelAttributes(pigRenderer.getMainModel());
        pigModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}

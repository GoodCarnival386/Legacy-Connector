package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelLlama;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderLlama;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 llama layer: the carpet on its back. */
public class LayerLlamaDecor implements LayerRenderer<EntityLlama> {
    private static final ResourceLocation[] LLAMA_DECOR_TEXTURES = new ResourceLocation[] {
            new ResourceLocation("textures/entity/llama/decor/decor_white.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_orange.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_magenta.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_light_blue.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_yellow.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_lime.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_pink.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_gray.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_silver.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_cyan.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_purple.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_blue.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_brown.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_green.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_red.png"),
            new ResourceLocation("textures/entity/llama/decor/decor_black.png")};
    private final ModelLlama model = new ModelLlama(0.5F);
    private final RenderLlama renderer;

    public LayerLlamaDecor(RenderLlama renderer) {
        this.renderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityLlama entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        if (!entity.hasColor()) return;
        renderer.bindTexture(LLAMA_DECOR_TEXTURES[entity.getColor().getMetadata()]);
        model.setModelAttributes(renderer.getMainModel());
        model.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}

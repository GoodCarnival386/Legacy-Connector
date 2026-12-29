package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelLlama;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerLlamaDecor;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityLlama;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 llama renderer: the four coat variants on the 1.12 llama model; vanilla llamas (modern entities) are drawn by the modern renderer. */
public class RenderLlama extends RenderLiving<EntityLlama> {
    private static final ResourceLocation[] LLAMA_TEXTURES = {
            new ResourceLocation("textures/entity/llama/creamy.png"),
            new ResourceLocation("textures/entity/llama/white.png"),
            new ResourceLocation("textures/entity/llama/brown.png"),
            new ResourceLocation("textures/entity/llama/gray.png")};

    public RenderLlama(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelLlama(0.0F), 0.7F);
        addLayer(new LayerLlamaDecor(this));
    }

    @Override
    protected boolean mcc$drawnByTheGame() {
        return getClass() == RenderLlama.class;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLlama entity) {
        return LLAMA_TEXTURES[Math.floorMod(entity.getVariant(), LLAMA_TEXTURES.length)];
    }
}

package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderWolf;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityWolf;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 wolf layer: the dyed collar of a tame wolf. */
public class LayerWolfCollar implements LayerRenderer<EntityWolf> {
    private static final ResourceLocation WOLF_COLLAR = new ResourceLocation("textures/entity/wolf/wolf_collar.png");
    private final RenderWolf wolfRenderer;

    public LayerWolfCollar(RenderWolf renderer) {
        this.wolfRenderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityWolf entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        if (!entity.isTamed() || entity.isInvisible()) return;
        wolfRenderer.bindTexture(WOLF_COLLAR);
        float[] color = entity.getCollarColor().getColorComponentValues();
        GlStateManager.color(color[0], color[1], color[2]);
        wolfRenderer.getMainModel().render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
    }

    @Override
    public boolean shouldCombineTextures() {
        return true;
    }
}

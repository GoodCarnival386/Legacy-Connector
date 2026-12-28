package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelWither;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.RenderWither;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 wither layer: the drifting blue armour below half its health. */
public class LayerWitherAura implements LayerRenderer<EntityWither> {
    private static final ResourceLocation WITHER_ARMOR = new ResourceLocation("textures/entity/wither/wither_armor.png");
    private final ModelWither witherModel = new ModelWither(0.5F);
    private final RenderWither witherRenderer;

    public LayerWitherAura(RenderWither renderer) {
        this.witherRenderer = renderer;
    }

    @Override
    public void doRenderLayer(EntityWither entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        if (!entity.isArmored()) return;
        GlStateManager.depthMask(!entity.isInvisible());
        witherRenderer.bindTexture(WITHER_ARMOR);
        GlStateManager.matrixMode(5890);
        GlStateManager.loadIdentity();
        float age = (float) Entity.mcc$get$ticksExisted(entity) + partialTicks;
        GlStateManager.translate(MathHelper.cos(age * 0.02F) * 3.0F, age * 0.01F, 0.0F);
        GlStateManager.matrixMode(5888);
        GlStateManager.enableBlend();
        GlStateManager.color(0.5F, 0.5F, 0.5F, 1.0F);
        GlStateManager.disableLighting();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        witherModel.setLivingAnimations(entity, limbSwing, limbSwingAmount, partialTicks);
        witherModel.setModelAttributes(witherRenderer.getMainModel());
        Minecraft.mcc$get$entityRenderer(Minecraft.getMinecraft()).setupFogColor(true);
        witherModel.render(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, scale);
        Minecraft.mcc$get$entityRenderer(Minecraft.getMinecraft()).setupFogColor(false);
        GlStateManager.matrixMode(5890);
        GlStateManager.loadIdentity();
        GlStateManager.matrixMode(5888);
        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}

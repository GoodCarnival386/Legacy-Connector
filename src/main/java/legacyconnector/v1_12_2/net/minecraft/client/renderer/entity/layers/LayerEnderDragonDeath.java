package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;

/** 1.12.2 dragon layer: the beams of light that break out of a dying dragon. */
public class LayerEnderDragonDeath implements LayerRenderer<EntityDragon> {
    @Override
    public void doRenderLayer(EntityDragon entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
            float headPitch, float scale) {
        int dying = EntityDragon.mcc$get$deathTicks(entity);
        if (dying <= 0) return;
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        RenderHelper.disableStandardItemLighting();
        float done = ((float) dying + partialTicks) / 200.0F;
        float fading = done > 0.8F ? (done - 0.8F) / 0.2F : 0.0F;
        Random random = new Random(432L);
        GlStateManager.disableTexture2D();
        GlStateManager.shadeModel(7425);
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        GlStateManager.disableAlpha();
        GlStateManager.enableCull();
        GlStateManager.depthMask(false);
        GlStateManager.pushMatrix();
        GlStateManager.translate(0.0F, -1.0F, -2.0F);
        for (int i = 0; (float) i < (done + done * done) / 2.0F * 60.0F; ++i) {
            GlStateManager.rotate(random.nextFloat() * 360.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(random.nextFloat() * 360.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(random.nextFloat() * 360.0F, 0.0F, 0.0F, 1.0F);
            GlStateManager.rotate(random.nextFloat() * 360.0F, 1.0F, 0.0F, 0.0F);
            GlStateManager.rotate(random.nextFloat() * 360.0F, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(random.nextFloat() * 360.0F + done * 90.0F, 0.0F, 0.0F, 1.0F);
            float length = random.nextFloat() * 20.0F + 5.0F + fading * 10.0F;
            float width = random.nextFloat() * 2.0F + 1.0F + fading * 2.0F;
            buffer.begin(6, DefaultVertexFormats.POSITION_COLOR);
            buffer.pos(0.0D, 0.0D, 0.0D).color(255, 255, 255, (int) (255.0F * (1.0F - fading))).endVertex();
            buffer.pos(-0.866D * (double) width, (double) length, (double) (-0.5F * width)).color(255, 0, 255, 0).endVertex();
            buffer.pos(0.866D * (double) width, (double) length, (double) (-0.5F * width)).color(255, 0, 255, 0).endVertex();
            buffer.pos(0.0D, (double) length, (double) (1.0F * width)).color(255, 0, 255, 0).endVertex();
            buffer.pos(-0.866D * (double) width, (double) length, (double) (-0.5F * width)).color(255, 0, 255, 0).endVertex();
            tessellator.draw();
        }
        GlStateManager.popMatrix();
        GlStateManager.depthMask(true);
        GlStateManager.disableCull();
        GlStateManager.disableBlend();
        GlStateManager.shadeModel(7424);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        RenderHelper.enableStandardItemLighting();
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}

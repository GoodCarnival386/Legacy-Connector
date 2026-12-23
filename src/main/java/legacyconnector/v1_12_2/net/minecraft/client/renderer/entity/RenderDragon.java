package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;

/**
 * 1.12.2 dragon renderer. Mods use its crystal beam (texture and {@link #renderCrystalBeams}) for the beams of their own bosses. The dragon
 * itself is drawn by the modern renderer; the legacy dragon model is not there, so a mod's own subclass of the dragon is not drawn by this class.
 */
public class RenderDragon extends RenderLiving<EntityDragon> {
    public static final ResourceLocation ENDERCRYSTAL_BEAM_TEXTURES = new ResourceLocation("textures/entity/endercrystal/endercrystal_beam.png");
    private static final ResourceLocation DRAGON_TEXTURES = new ResourceLocation("textures/entity/enderdragon/dragon.png");

    public RenderDragon(RenderManager renderManagerIn) {
        super(renderManagerIn, null, 0.5F);
    }

    @Override
    public void doRender(EntityDragon entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof org.kylepitcock.legacyconnector.v1_12_2.entity.Host1122)) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        if (mainModel != null) super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** The beam from a crystal to what it heals: an eight-sided tube of the bound texture, moving with the ticks. */
    public static void renderCrystalBeams(double x, double y, double z, float partialTicks, double fromX, double fromY, double fromZ, int ticks,
            double toX, double toY, double toZ) {
        float dx = (float) (toX - fromX);
        float dy = (float) (toY - 1.0D - fromY);
        float dz = (float) (toZ - fromZ);
        float flat = (float) Math.sqrt(dx * dx + dz * dz);
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 2.0F, (float) z);
        GlStateManager.rotate((float) -Math.atan2(dz, dx) * (180F / (float) Math.PI) - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate((float) -Math.atan2(flat, dy) * (180F / (float) Math.PI) - 90.0F, 1.0F, 0.0F, 0.0F);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableCull();
        GlStateManager.shadeModel(7425);
        float start = 0.0F - ((float) ticks + partialTicks) * 0.01F;
        float end = length / 32.0F - ((float) ticks + partialTicks) * 0.01F;
        buffer.begin(5, DefaultVertexFormats.POSITION_TEX_COLOR);
        for (int j = 0; j <= 8; ++j) {
            float angle = (float) (j % 8) * ((float) Math.PI * 2F) / 8.0F;
            float sin = (float) Math.sin(angle) * 0.75F;
            float cos = (float) Math.cos(angle) * 0.75F;
            float u = (float) (j % 8) / 8.0F;
            buffer.pos(sin * 0.2F, cos * 0.2F, 0.0D).tex(u, start).color(0, 0, 0, 255).endVertex();
            buffer.pos(sin, cos, length).tex(u, end).color(255, 255, 255, 255).endVertex();
        }
        tessellator.draw();
        GlStateManager.enableCull();
        GlStateManager.shadeModel(7424);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.popMatrix();
    }

    @Override
    public ResourceLocation getEntityTexture(EntityDragon entity) {
        return DRAGON_TEXTURES;
    }
}

package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityXPOrb;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 experience orb renderer (mods subclass it for their own orbs: The Betweenlands' false XP orbs); the orb's quad with its size-indexed icon. */
public class RenderXPOrb extends Render<EntityXPOrb> {
    private static final ResourceLocation EXPERIENCE_ORB_TEXTURES = new ResourceLocation("textures/entity/experience_orb.png");

    public RenderXPOrb(RenderManager renderManagerIn) {
        super(renderManagerIn);
        this.shadowSize = 0.15F;
        this.shadowOpaque = 0.75F;
    }

    @Override
    public void doRender(EntityXPOrb entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (renderOutlines) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        bindEntityTexture(entity);
        RenderHelper.enableStandardItemLighting();
        int icon = entity.getTextureByXP();
        int light = entity.getBrightnessForRender();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, (float) (light % 65536), (float) (light / 65536));
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        float pulse = ((float) EntityXPOrb.mcc$get$xpColor(entity) + partialTicks) / 2.0F;
        int red = (int) ((MathHelper.sin(pulse) + 1.0F) * 0.5F * 255.0F);
        int blue = (int) ((MathHelper.sin(pulse + 4.1887903F) + 1.0F) * 0.1F * 255.0F);
        GlStateManager.translate(0.0F, 0.1F, 0.0F);
        GlStateManager.scale(0.3F, 0.3F, 0.3F);
        int column = icon % 4 * 16;
        int row = icon / 4 * 16;
        mcc$face(entity, (double) ((float) column / 64.0F), (double) ((float) (column + 16) / 64.0F), (double) ((float) row / 64.0F),
                (double) ((float) (row + 16) / 64.0F), red, 255, blue, 128);
        GlStateManager.disableBlend();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityXPOrb entity) {
        return EXPERIENCE_ORB_TEXTURES;
    }
}

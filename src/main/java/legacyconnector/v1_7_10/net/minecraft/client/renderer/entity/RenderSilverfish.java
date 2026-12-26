package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelSilverfish;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySilverfish;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** 1.7.10's silverfish renderer (also the base of mod silverfish): rolls over 180 degrees when it dies. */
public class RenderSilverfish extends RenderLiving {
    private static final ResourceLocation silverfishTextures = new ResourceLocation("textures/entity/silverfish.png");

    public RenderSilverfish() {
        super(new ModelSilverfish(), 0.3F);
    }

    protected float getDeathMaxRotation(EntitySilverfish silverfish) {
        return 180.0F;
    }

    @Override
    protected float getDeathMaxRotation(EntityLivingBase entity) {
        return 180.0F;
    }

    protected int shouldRenderPass(EntitySilverfish silverfish, int pass, float partialTicks) {
        return -1;
    }

    protected ResourceLocation getEntityTexture(EntitySilverfish silverfish) {
        return silverfishTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof EntitySilverfish s ? getEntityTexture(s) : silverfishTextures;
    }

    public void doRender(EntitySilverfish silverfish, double x, double y, double z, float yaw, float partialTicks) {
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) silverfish, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntitySilverfish silverfish) doRender(silverfish, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    @Override
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, int pass, float partialTicks) {
        if (entity instanceof EntitySilverfish silverfish) return shouldRenderPass(silverfish, pass, partialTicks);
        return super.shouldRenderPass(entity, pass, partialTicks);
    }
}

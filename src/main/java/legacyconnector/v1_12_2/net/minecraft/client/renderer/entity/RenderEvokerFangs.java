package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelEvokerFangs;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityEvokerFangs;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 evoker fangs renderer: the jaws closing over the bite, sinking into the ground at its end. */
public class RenderEvokerFangs extends Render<EntityEvokerFangs> {
    private static final ResourceLocation EVOKER_ILLAGER_FANGS = new ResourceLocation("textures/entity/illager/fangs.png");
    private final ModelEvokerFangs model = new ModelEvokerFangs();

    public RenderEvokerFangs(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityEvokerFangs entity, double x, double y, double z, float entityYaw, float partialTicks) {
        float progress = entity.getAnimationProgress(partialTicks);
        if (progress == 0.0F) return;
        float size = 2.0F;
        if (progress > 0.9F) size = (float) ((double) size * ((1.0D - (double) progress) / 0.10000000149011612D));
        float yaw = Entity.mcc$get$rotationYaw(entity);
        GlStateManager.pushMatrix();
        GlStateManager.disableCull();
        GlStateManager.enableAlpha();
        bindEntityTexture(entity);
        GlStateManager.translate((float) x, (float) y, (float) z);
        GlStateManager.rotate(90.0F - yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.scale(-size, -size, size);
        GlStateManager.translate(0.0F, -0.626F, 0.0F);
        model.render(entity, progress, 0.0F, 0.0F, yaw, Entity.mcc$get$rotationPitch(entity), 0.03125F);
        GlStateManager.popMatrix();
        GlStateManager.enableCull();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityEvokerFangs entity) {
        return EVOKER_ILLAGER_FANGS;
    }
}

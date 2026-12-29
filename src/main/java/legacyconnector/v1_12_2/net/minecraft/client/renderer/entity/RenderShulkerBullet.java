package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelShulkerBullet;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityShulkerBullet;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 shulker bullet renderer: the tumbling spark inside a translucent, bigger one. */
public class RenderShulkerBullet extends Render<EntityShulkerBullet> {
    private static final ResourceLocation SHULKER_SPARK_TEXTURE = new ResourceLocation("textures/entity/shulker/spark.png");
    private final ModelShulkerBullet model = new ModelShulkerBullet();

    public RenderShulkerBullet(RenderManager manager) {
        super(manager);
    }

    private float rotLerp(float from, float to, float partialTicks) {
        float f = to - from;
        while (f < -180.0F) f += 360.0F;
        while (f >= 180.0F) f -= 360.0F;
        return from + partialTicks * f;
    }

    @Override
    public void doRender(EntityShulkerBullet entity, double x, double y, double z, float entityYaw, float partialTicks) {
        GlStateManager.pushMatrix();
        float yaw = rotLerp(Entity.mcc$get$prevRotationYaw(entity), Entity.mcc$get$rotationYaw(entity), partialTicks);
        float pitch = Entity.mcc$get$prevRotationPitch(entity) + (Entity.mcc$get$rotationPitch(entity) - Entity.mcc$get$prevRotationPitch(entity)) * partialTicks;
        float age = (float) Entity.mcc$get$ticksExisted(entity) + partialTicks;
        GlStateManager.translate((float) x, (float) y + 0.15F, (float) z);
        GlStateManager.rotate(MathHelper.sin(age * 0.1F) * 180.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(MathHelper.cos(age * 0.1F) * 180.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(MathHelper.sin(age * 0.15F) * 360.0F, 0.0F, 0.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        bindEntityTexture(entity);
        model.render(entity, 0.0F, 0.0F, 0.0F, yaw, pitch, 0.03125F);
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 0.5F);
        GlStateManager.scale(1.5F, 1.5F, 1.5F);
        model.render(entity, 0.0F, 0.0F, 0.0F, yaw, pitch, 0.03125F);
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityShulkerBullet entity) {
        return SHULKER_SPARK_TEXTURE;
    }
}

package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelSquid;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySquid;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 squid renderer: tilted along its swim, the tentacles by their angle. The game's own squid is read from its fields of today. */
public class RenderSquid extends RenderLiving<EntitySquid> {
    private static final ResourceLocation SQUID_TEXTURES = new ResourceLocation("textures/entity/squid.png");

    public RenderSquid(RenderManager p_i47192_1_) {
        super(p_i47192_1_, new ModelSquid(), 0.7F);
    }

    private static net.minecraft.world.entity.animal.Squid mcc$modern(EntitySquid squid) {
        return squid.mcc$entity instanceof net.minecraft.world.entity.animal.Squid s ? s : null;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntitySquid entity) {
        return SQUID_TEXTURES;
    }

    @Override
    protected void applyRotations(EntitySquid entityLiving, float ageInTicks, float rotationYaw, float partialTicks) {
        var m = mcc$modern(entityLiving);
        float pitchBefore = m != null ? m.xBodyRotO : entityLiving.prevSquidPitch, pitch = m != null ? m.xBodyRot : entityLiving.squidPitch;
        float yawBefore = m != null ? m.zBodyRotO : entityLiving.prevSquidYaw, yaw = m != null ? m.zBodyRot : entityLiving.squidYaw;
        GlStateManager.translate(0.0F, 0.5F, 0.0F);
        GlStateManager.rotate(180.0F - rotationYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(pitchBefore + (pitch - pitchBefore) * partialTicks, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(yawBefore + (yaw - yawBefore) * partialTicks, 0.0F, 1.0F, 0.0F);
        GlStateManager.translate(0.0F, -1.2F, 0.0F);
    }

    @Override
    protected float handleRotationFloat(EntitySquid livingBase, float partialTicks) {
        var m = mcc$modern(livingBase);
        float before = m != null ? m.oldTentacleAngle : livingBase.lastTentacleAngle, now = m != null ? m.tentacleAngle : livingBase.tentacleAngle;
        return before + (now - before) * partialTicks;
    }
}

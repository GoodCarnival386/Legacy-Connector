package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelLlamaSpit;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityLlamaSpit;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 llama spit renderer. */
public class RenderLlamaSpit extends Render<EntityLlamaSpit> {
    private static final ResourceLocation LLAMA_SPIT_TEXTURE = new ResourceLocation("textures/entity/llama/spit.png");
    private final ModelLlamaSpit model = new ModelLlamaSpit();

    public RenderLlamaSpit(RenderManager p_i47202_1_) {
        super(p_i47202_1_);
    }

    @Override
    public void doRender(EntityLlamaSpit entity, double x, double y, double z, float entityYaw, float partialTicks) {
        float yaw = Entity.mcc$get$prevRotationYaw(entity);
        float pitch = Entity.mcc$get$prevRotationPitch(entity);
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + 0.15F, (float) z);
        GlStateManager.rotate(yaw + (Entity.mcc$get$rotationYaw(entity) - yaw) * partialTicks - 90.0F, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(pitch + (Entity.mcc$get$rotationPitch(entity) - pitch) * partialTicks, 0.0F, 0.0F, 1.0F);
        bindEntityTexture(entity);
        if (renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(entity));
        }
        model.render(entity, partialTicks, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
        if (renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLlamaSpit entity) {
        return LLAMA_SPIT_TEXTURE;
    }
}

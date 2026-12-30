package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.culling.ICamera;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityEnderCrystal;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 ender crystal renderer: the turning, bobbing crystal, on its base if it shows one, and its beam. */
public class RenderEnderCrystal extends Render<EntityEnderCrystal> {
    private static final ResourceLocation ENDER_CRYSTAL_TEXTURES = new ResourceLocation("textures/entity/endercrystal/endercrystal.png");
    private final ModelBase modelEnderCrystal = new ModelEnderCrystal(0.0F, true);
    private final ModelBase modelEnderCrystalNoBase = new ModelEnderCrystal(0.0F, false);

    public RenderEnderCrystal(RenderManager renderManagerIn) {
        super(renderManagerIn);
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(EntityEnderCrystal entity, double x, double y, double z, float entityYaw, float partialTicks) {
        int ticks = EntityEnderCrystal.mcc$get$innerRotation(entity);
        float age = (float) ticks + partialTicks;
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y, (float) z);
        bindTexture(ENDER_CRYSTAL_TEXTURES);
        float up = MathHelper.sin(age * 0.2F) / 2.0F + 0.5F;
        up = up * up + up;
        if (renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(entity));
        }
        (entity.shouldShowBottom() ? modelEnderCrystal : modelEnderCrystalNoBase).render(entity, 0.0F, age * 3.0F, up * 0.2F, 0.0F, 0.0F, 0.0625F);
        if (renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.popMatrix();
        BlockPos target = entity.getBeamTarget();
        if (target != null) {
            bindTexture(RenderDragon.ENDERCRYSTAL_BEAM_TEXTURES);
            float toX = (float) target.getX() + 0.5F;
            float toY = (float) target.getY() + 0.5F;
            float toZ = (float) target.getZ() + 0.5F;
            double posX = Entity.mcc$get$posX(entity), posY = Entity.mcc$get$posY(entity), posZ = Entity.mcc$get$posZ(entity);
            RenderDragon.renderCrystalBeams(x + ((double) toX - posX), y - 0.3D + (double) (up * 0.4F) + ((double) toY - posY), z + ((double) toZ - posZ),
                    partialTicks, (double) toX, (double) toY, (double) toZ, ticks, posX, posY, posZ);
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityEnderCrystal entity) {
        return ENDER_CRYSTAL_TEXTURES;
    }

    @Override
    public boolean shouldRender(EntityEnderCrystal livingEntity, ICamera camera, double camX, double camY, double camZ) {
        return super.shouldRender(livingEntity, camera, camX, camY, camZ) || livingEntity.getBeamTarget() != null;
    }
}

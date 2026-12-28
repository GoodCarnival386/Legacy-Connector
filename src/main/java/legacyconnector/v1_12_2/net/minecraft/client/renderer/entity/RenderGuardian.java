package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelGuardian;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.culling.ICamera;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;

/** 1.12.2 guardian renderer: the spiked model and the beam to what the guardian aims at, from purple to yellow as it charges. */
public class RenderGuardian extends RenderLiving<EntityGuardian> {
    private static final ResourceLocation GUARDIAN_TEXTURE = new ResourceLocation("textures/entity/guardian.png");
    private static final ResourceLocation GUARDIAN_BEAM_TEXTURE = new ResourceLocation("textures/entity/guardian_beam.png");

    public RenderGuardian(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelGuardian(), 0.5F);
    }

    @Override
    public boolean shouldRender(EntityGuardian livingEntity, ICamera camera, double camX, double camY, double camZ) {
        if (super.shouldRender(livingEntity, camera, camX, camY, camZ)) return true;
        EntityLivingBase target = livingEntity.hasTargetedEntity() ? livingEntity.getTargetedEntity() : null;
        if (target == null) return false;
        Vec3d to = getPosition(target, (double) Entity.mcc$get$height(target) * 0.5D, 1.0F);
        Vec3d from = getPosition(livingEntity, (double) livingEntity.getEyeHeight(), 1.0F);
        return camera == null || camera.isBoundingBoxInFrustum(new AxisAlignedBB(from.x, from.y, from.z, to.x, to.y, to.z));
    }

    private Vec3d getPosition(EntityLivingBase entity, double up, float partialTicks) {
        double x = Entity.mcc$get$lastTickPosX(entity), y = Entity.mcc$get$lastTickPosY(entity), z = Entity.mcc$get$lastTickPosZ(entity);
        return new Vec3d(x + (Entity.mcc$get$posX(entity) - x) * (double) partialTicks, up + y + (Entity.mcc$get$posY(entity) - y) * (double) partialTicks,
                z + (Entity.mcc$get$posZ(entity) - z) * (double) partialTicks);
    }

    @Override
    public void doRender(EntityGuardian entity, double x, double y, double z, float entityYaw, float partialTicks) {
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
        EntityLivingBase target = entity.getTargetedEntity();
        if (target == null) return;
        float charge = entity.getAttackAnimationScale(partialTicks);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        bindTexture(GUARDIAN_BEAM_TEXTURE);
        GlStateManager.glTexParameteri(3553, 10242, 10497);
        GlStateManager.glTexParameteri(3553, 10243, 10497);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.disableBlend();
        GlStateManager.depthMask(true);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240.0F, 240.0F);
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        float time = (float) Entity.mcc$get$world(entity).getTotalWorldTime() + partialTicks;
        float scroll = time * 0.5F % 1.0F;
        float eyes = entity.getEyeHeight();
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x, (float) y + eyes, (float) z);
        Vec3d way = getPosition(target, (double) Entity.mcc$get$height(target) * 0.5D, partialTicks).subtract(getPosition(entity, (double) eyes, partialTicks));
        double length = way.length() + 1.0D;
        way = way.normalize();
        float down = (float) Math.acos(way.y);
        float around = (float) Math.atan2(way.z, way.x);
        GlStateManager.rotate((((float) Math.PI / 2F) + -around) * (180F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(down * (180F / (float) Math.PI), 1.0F, 0.0F, 0.0F);
        double turn = (double) time * 0.05D * -1.5D;
        float strength = charge * charge;
        int red = 64 + (int) (strength * 191.0F);
        int green = 32 + (int) (strength * 191.0F);
        int blue = 128 - (int) (strength * 64.0F);
        double near = -1.0F + scroll;
        double far = length * 2.5D + near;
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
        // two crossed faces along the beam, then its end
        mcc$side(buffer, turn + Math.PI, turn, length, near, far, red, green, blue);
        mcc$side(buffer, turn + (Math.PI / 2D), turn + (Math.PI * 3D / 2D), length, near, far, red, green, blue);
        double end = Entity.mcc$get$ticksExisted(entity) % 2 == 0 ? 0.5D : 0.0D;
        mcc$corner(buffer, turn + (Math.PI * 3D / 4D), 0.282D, length, 0.5D, end + 0.5D, red, green, blue);
        mcc$corner(buffer, turn + (Math.PI / 4D), 0.282D, length, 1.0D, end + 0.5D, red, green, blue);
        mcc$corner(buffer, turn + (Math.PI * 7D / 4D), 0.282D, length, 1.0D, end, red, green, blue);
        mcc$corner(buffer, turn + (Math.PI * 5D / 4D), 0.282D, length, 0.5D, end, red, green, blue);
        tessellator.draw();
        GlStateManager.popMatrix();
    }

    private static void mcc$side(BufferBuilder buffer, double one, double other, double length, double near, double far, int red, int green, int blue) {
        mcc$corner(buffer, one, 0.2D, length, 0.4999D, far, red, green, blue);
        mcc$corner(buffer, one, 0.2D, 0.0D, 0.4999D, near, red, green, blue);
        mcc$corner(buffer, other, 0.2D, 0.0D, 0.0D, near, red, green, blue);
        mcc$corner(buffer, other, 0.2D, length, 0.0D, far, red, green, blue);
    }

    private static void mcc$corner(BufferBuilder buffer, double angle, double radius, double along, double u, double v, int red, int green, int blue) {
        buffer.pos(Math.cos(angle) * radius, along, Math.sin(angle) * radius).tex(u, v).color(red, green, blue, 255).endVertex();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityGuardian entity) {
        return GUARDIAN_TEXTURE;
    }
}

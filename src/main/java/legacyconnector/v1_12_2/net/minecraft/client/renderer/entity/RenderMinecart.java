package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelMinecart;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;

/**
 * 1.12.2 minecart renderer. Vanilla carts (modern entities) are drawn by the modern minecart renderer at the legacy matrix; mod carts are
 * drawn the 1.12 way: the cart model along the rail, shaking when hit, with its display block
 * ({@link #renderCartContents}) inside.
 */
public class RenderMinecart<T extends EntityMinecart> extends Render<T> {
    private static final ResourceLocation MINECART_TEXTURES = new ResourceLocation("textures/entity/minecart.png");
    protected ModelBase modelMinecart = new ModelMinecart();

    public RenderMinecart(RenderManager renderManagerIn) {
        super(renderManagerIn);
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(T entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (!(entity.mcc$entity instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122) && entity.mcc$entity != null) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            super.doRender(entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        GlStateManager.pushMatrix();
        bindEntityTexture(entity);
        // carts in one place do not flicker through each other
        long seed = (long) entity.getEntityId() * 493286711L;
        seed = seed * seed * 4392167121L + seed * 98761L;
        GlStateManager.translate((((float) (seed >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F, (((float) (seed >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F,
                (((float) (seed >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F);
        double atX = Entity.mcc$get$lastTickPosX(entity) + (Entity.mcc$get$posX(entity) - Entity.mcc$get$lastTickPosX(entity)) * (double) partialTicks;
        double atY = Entity.mcc$get$lastTickPosY(entity) + (Entity.mcc$get$posY(entity) - Entity.mcc$get$lastTickPosY(entity)) * (double) partialTicks;
        double atZ = Entity.mcc$get$lastTickPosZ(entity) + (Entity.mcc$get$posZ(entity) - Entity.mcc$get$lastTickPosZ(entity)) * (double) partialTicks;
        float yaw = entityYaw;
        float pitch = Entity.mcc$get$prevRotationPitch(entity) + (Entity.mcc$get$rotationPitch(entity) - Entity.mcc$get$prevRotationPitch(entity)) * partialTicks;
        Vec3d on = entity.getPos(atX, atY, atZ);
        if (on != null) {
            // on a rail it lies along it, between the points a third of a block ahead and behind
            Vec3d ahead = entity.getPosOffset(atX, atY, atZ, 0.30000001192092896D);
            Vec3d behind = entity.getPosOffset(atX, atY, atZ, -0.30000001192092896D);
            if (ahead == null) ahead = on;
            if (behind == null) behind = on;
            x += on.x - atX;
            y += (ahead.y + behind.y) / 2.0D - atY;
            z += on.z - atZ;
            Vec3d way = behind.add(-ahead.x, -ahead.y, -ahead.z);
            if (way.length() != 0.0D) {
                way = way.normalize();
                yaw = (float) (Math.atan2(way.z, way.x) * 180.0D / Math.PI);
                pitch = (float) (Math.atan(way.y) * 73.0D);
            }
        }
        GlStateManager.translate((float) x, (float) y + 0.375F, (float) z);
        GlStateManager.rotate(180.0F - yaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(-pitch, 0.0F, 0.0F, 1.0F);
        float roll = (float) entity.getRollingAmplitude() - partialTicks;
        float damage = Math.max(0.0F, entity.getDamage() - partialTicks);
        if (roll > 0.0F) GlStateManager.rotate(MathHelper.sin(roll) * roll * damage / 10.0F * (float) entity.getRollingDirection(), 1.0F, 0.0F, 0.0F);
        int offset = entity.getDisplayTileOffset();
        if (renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(entity));
        }
        IBlockState contents = entity.getDisplayTile();
        if (contents != null && contents.getRenderType() != EnumBlockRenderType.INVISIBLE) {
            GlStateManager.pushMatrix();
            bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.scale(0.75F, 0.75F, 0.75F);
            GlStateManager.translate(-0.5F, (float) (offset - 8) / 16.0F, 0.5F);
            renderCartContents(entity, partialTicks, contents);
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            bindEntityTexture(entity);
        }
        GlStateManager.scale(-1.0F, -1.0F, 1.0F);
        modelMinecart.render(entity, 0.0F, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
        GlStateManager.popMatrix();
        if (renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(T entity) {
        return MINECART_TEXTURES;
    }

    protected void renderCartContents(T p_188319_1_, float partialTicks, IBlockState p_188319_3_) {
        GlStateManager.pushMatrix();
        legacyconnector.v1_12_2.net.minecraft.client.renderer.BlockRendererDispatcher.mcc$instance().renderBlockBrightness(p_188319_3_, p_188319_1_.getBrightness());
        GlStateManager.popMatrix();
    }
}

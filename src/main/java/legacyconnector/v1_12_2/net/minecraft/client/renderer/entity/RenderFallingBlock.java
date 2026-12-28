package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BlockRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.TextureMap;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFallingBlock;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;

/** 1.12.2 falling block renderer: the block of its state in the light of where it is. The game's own is drawn by the game's renderer at the legacy matrix. */
public class RenderFallingBlock extends Render<EntityFallingBlock> {
    public RenderFallingBlock(RenderManager renderManagerIn) {
        super(renderManagerIn);
        this.shadowSize = 0.5F;
    }

    @Override
    public void doRender(EntityFallingBlock entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122)) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
        } else if (!mcc$draw(entity, x, y, z)) {
            return;
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** False when there is nothing to draw: no block with a model, or the block already stands there. */
    private boolean mcc$draw(EntityFallingBlock entity, double x, double y, double z) {
        IBlockState state = entity.getBlock();
        World world = entity.getWorldObj() != null ? entity.getWorldObj() : Minecraft.mcc$get$world(Minecraft.getMinecraft());
        if (state == null || state.getRenderType() != EnumBlockRenderType.MODEL || world == null) return false;
        double posX = Entity.mcc$get$posX(entity), posZ = Entity.mcc$get$posZ(entity);
        if (state == world.getBlockState(new BlockPos(posX, Entity.mcc$get$posY(entity), posZ))) return false;
        bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.disableLighting();
        if (renderOutlines) {
            GlStateManager.enableColorMaterial();
            GlStateManager.enableOutlineMode(getTeamColor(entity));
        }
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.BLOCK);
        BlockPos pos = new BlockPos(posX, entity.getEntityBoundingBox().maxY, posZ);
        GlStateManager.translate((float) (x - (double) pos.getX() - 0.5D), (float) (y - (double) pos.getY()), (float) (z - (double) pos.getZ() - 0.5D));
        BlockRendererDispatcher blocks = Minecraft.getMinecraft().getBlockRendererDispatcher();
        BlockPos origin = entity.getOrigin();
        blocks.getBlockModelRenderer().renderModel(world, blocks.getModelForState(state), state, pos, buffer, false,
                MathHelper.getPositionRandom(origin == null ? pos : origin));
        tessellator.draw();
        if (renderOutlines) {
            GlStateManager.disableOutlineMode();
            GlStateManager.disableColorMaterial();
        }
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
        return true;
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityFallingBlock entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}

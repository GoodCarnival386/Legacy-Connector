package legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelChest;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityEnderChest;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's ender chest renderer (read from its bytecode), also of a mod's ender chest that binds none of its own. */
public class TileEntityEnderChestRenderer extends TileEntitySpecialRenderer {
    private static final ResourceLocation field_147520_b = new ResourceLocation("textures/entity/chest/ender.png");
    private ModelChest field_147521_c = new ModelChest();

    public void renderTileEntityAt(TileEntityEnderChest chest, double x, double y, double z, float partialTicks) {
        int meta = chest.hasWorldObj() ? chest.getBlockMetadata() : 0;
        bindTexture(field_147520_b);
        GL11.glPushMatrix();
        GL11.glEnable(32826); // GL_RESCALE_NORMAL
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glTranslatef((float) x, (float) y + 1.0F, (float) z + 1.0F);
        GL11.glScalef(1.0F, -1.0F, -1.0F);
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        GL11.glRotatef(TileEntityChestRenderer.mcc$turn(meta), 0.0F, 1.0F, 0.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        field_147521_c.chestLid.rotateAngleX = TileEntityChestRenderer.mcc$lid(chest.prevLidAngle + (chest.field_145972_a - chest.prevLidAngle) * partialTicks);
        field_147521_c.renderAll();
        GL11.glDisable(32826);
        GL11.glPopMatrix();
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        renderTileEntityAt((TileEntityEnderChest) te, x, y, z, partialTicks);
    }
}

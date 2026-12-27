package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBook;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityEnchantmentTable;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's renderer of the book over an enchantment table (read from its bytecode), also of a mod's table that binds none of its own. */
public class RenderEnchantmentTable extends TileEntitySpecialRenderer {
    private static final ResourceLocation field_147540_b = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private ModelBook field_147541_c = new ModelBook();

    public void renderTileEntityAt(TileEntityEnchantmentTable table, double x, double y, double z, float partialTicks) {
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x + 0.5F, (float) y + 0.75F, (float) z + 0.5F);
        float time = table.tickCount + partialTicks;
        GL11.glTranslatef(0.0F, 0.1F + MathHelper.sin(time * 0.1F) * 0.01F, 0.0F);
        float turn = table.bookRotation - table.bookRotationPrev;
        while (turn >= (float) Math.PI) turn -= (float) Math.PI * 2.0F;
        while (turn < -(float) Math.PI) turn += (float) Math.PI * 2.0F;
        float yaw = table.bookRotationPrev + turn * partialTicks;
        GL11.glRotatef(-yaw * 180.0F / (float) Math.PI, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(80.0F, 0.0F, 0.0F, 1.0F);
        bindTexture(field_147540_b);
        float flip = table.pageFlipPrev + (table.pageFlip - table.pageFlipPrev) * partialTicks;
        float spread = table.bookSpreadPrev + (table.bookSpread - table.bookSpreadPrev) * partialTicks;
        GL11.glEnable(GL11.GL_CULL_FACE);
        field_147541_c.render(null, time, mcc$page(flip + 0.25F), mcc$page(flip + 0.75F), spread, 0.0F, 0.0625F);
        GL11.glPopMatrix();
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partialTicks) {
        renderTileEntityAt((TileEntityEnchantmentTable) te, x, y, z, partialTicks);
    }

    /** How far a page is turned (0 to 1) at a place in the flipping. */
    private static float mcc$page(float at) {
        return Math.max(0.0F, Math.min(1.0F, (at - (float) Math.floor(at)) * 1.6F - 0.3F));
    }
}

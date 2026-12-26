package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBook;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityEnchantmentTable;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2's renderer of the book over an enchantment table (read from its bytecode), also of a mod's table that binds none of its own. */
public class TileEntityEnchantmentTableRenderer extends TileEntitySpecialRenderer<TileEntityEnchantmentTable> {
    private static final ResourceLocation TEXTURE_BOOK = new ResourceLocation("textures/entity/enchanting_table_book.png");
    private final ModelBook modelBook = new ModelBook();

    @Override
    public void render(TileEntityEnchantmentTable te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        GlStateManager.pushMatrix();
        GlStateManager.translate((float) x + 0.5F, (float) y + 0.75F, (float) z + 0.5F);
        float time = te.tickCount + partialTicks;
        GlStateManager.translate(0.0F, 0.1F + MathHelper.sin(time * 0.1F) * 0.01F, 0.0F);
        float turn = te.bookRotation - te.bookRotationPrev;
        while (turn >= (float) Math.PI) turn -= (float) Math.PI * 2F;
        while (turn < -(float) Math.PI) turn += (float) Math.PI * 2F;
        float yaw = te.bookRotationPrev + turn * partialTicks;
        GlStateManager.rotate(-yaw * (180F / (float) Math.PI), 0.0F, 1.0F, 0.0F);
        GlStateManager.rotate(80.0F, 0.0F, 0.0F, 1.0F);
        bindTexture(TEXTURE_BOOK);
        float flip = te.pageFlipPrev + (te.pageFlip - te.pageFlipPrev) * partialTicks;
        float spread = te.bookSpreadPrev + (te.bookSpread - te.bookSpreadPrev) * partialTicks;
        GlStateManager.enableCull();
        modelBook.render(null, time, mcc$page(flip + 0.25F), mcc$page(flip + 0.75F), spread, 0.0F, 0.0625F);
        GlStateManager.popMatrix();
    }

    /** How far a page is turned (0 to 1) at a place in the flipping. */
    private static float mcc$page(float at) {
        return MathHelper.clamp((at - MathHelper.floor((double) at)) * 1.6F - 0.3F, 0.0F, 1.0F);
    }
}

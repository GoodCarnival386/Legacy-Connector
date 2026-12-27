package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBed;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBed;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2's bed renderer (read from its bytecode), also of a mod's bed that binds none of its own: each half by its block, both without a world. */
public class TileEntityBedRenderer extends TileEntitySpecialRenderer<TileEntityBed> {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[EnumDyeColor.values().length];
    private ModelBed model = new ModelBed();
    private int version = model.getModelVersion();

    static {
        for (EnumDyeColor color : EnumDyeColor.values()) {
            // the game's file of the colour 1.12.2 called silver is named light_gray
            String name = color == EnumDyeColor.SILVER ? "light_gray" : color.getDyeColorName();
            TEXTURES[color.getMetadata()] = new ResourceLocation("textures/entity/bed/" + name + ".png");
        }
    }

    @Override
    public void render(TileEntityBed te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (version != model.getModelVersion()) {
            model = new ModelBed();
            version = model.getModelVersion();
        }
        boolean placed = te != null && te.getWorld() != null;
        boolean head = !placed || te.isHeadPiece();
        EnumDyeColor color = te != null ? te.getColor() : EnumDyeColor.RED;
        int facing = placed ? te.getBlockMetadata() & 3 : 0;
        if (destroyStage >= 0) {
            bindTexture(DESTROY_STAGES[destroyStage]);
            GlStateManager.matrixMode(5890);
            GlStateManager.pushMatrix();
            GlStateManager.scale(4.0F, 4.0F, 1.0F);
            GlStateManager.translate(0.0625F, 0.0625F, 0.0625F);
            GlStateManager.matrixMode(5888);
        } else {
            bindTexture(TEXTURES[color.getMetadata()]);
        }
        if (placed) {
            renderPiece(head, x, y, z, facing, alpha);
        } else {
            GlStateManager.pushMatrix();
            renderPiece(true, x, y, z, facing, alpha);
            renderPiece(false, x, y, z - 1.0D, facing, alpha);
            GlStateManager.popMatrix();
        }
        if (destroyStage >= 0) {
            GlStateManager.matrixMode(5890);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(5888);
        }
    }

    private void renderPiece(boolean head, double x, double y, double z, int facing, float alpha) {
        model.preparePiece(head);
        GlStateManager.pushMatrix();
        float turn = 0.0F, dx = 0.0F, dz = 0.0F;
        if (facing == EnumFacing.SOUTH.getHorizontalIndex()) {
            turn = 180.0F;
            dx = 1.0F;
            dz = 1.0F;
        } else if (facing == EnumFacing.WEST.getHorizontalIndex()) {
            turn = -90.0F;
            dz = 1.0F;
        } else if (facing == EnumFacing.EAST.getHorizontalIndex()) {
            turn = 90.0F;
            dx = 1.0F;
        }
        GlStateManager.translate((float) x + dx, (float) y + 0.5625F, (float) z + dz);
        GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
        GlStateManager.rotate(turn, 0.0F, 0.0F, 1.0F);
        GlStateManager.enableRescaleNormal();
        GlStateManager.pushMatrix();
        model.render();
        GlStateManager.popMatrix();
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        GlStateManager.popMatrix();
    }
}

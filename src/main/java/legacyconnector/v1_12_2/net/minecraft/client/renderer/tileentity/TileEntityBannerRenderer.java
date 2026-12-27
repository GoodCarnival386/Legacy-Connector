package legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelBanner;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.BannerTextures;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBanner;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2's banner renderer (read from its bytecode), also of a mod's banner that binds none of its own: the cloth waves, a wall banner has no pole. */
public class TileEntityBannerRenderer extends TileEntitySpecialRenderer<TileEntityBanner> {
    private final ModelBanner bannerModel = new ModelBanner();

    @Override
    public void render(TileEntityBanner te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        boolean placed = te.getWorld() != null;
        boolean standing = !placed || te.getBlockType() == Blocks.STANDING_BANNER;
        int meta = placed ? te.getBlockMetadata() : 0;
        long time = placed ? te.getWorld().getTotalWorldTime() : 0L;
        GlStateManager.pushMatrix();
        if (standing) {
            GlStateManager.translate((float) x + 0.5F, (float) y + 0.5F, (float) z + 0.5F);
            GlStateManager.rotate(-(meta * 360 / 16.0F), 0.0F, 1.0F, 0.0F);
        } else {
            float turn = switch (meta) {
                case 2 -> 180.0F;
                case 4 -> 90.0F;
                case 5 -> -90.0F;
                default -> 0.0F;
            };
            GlStateManager.translate((float) x + 0.5F, (float) y - 0.16666667F, (float) z + 0.5F);
            GlStateManager.rotate(-turn, 0.0F, 1.0F, 0.0F);
            GlStateManager.translate(0.0F, -0.3125F, -0.4375F);
        }
        bannerModel.bannerStand.showModel = standing;
        BlockPos pos = te.getPos();
        float wave = (pos == null ? 0 : pos.getX() * 7 + pos.getY() * 9 + pos.getZ() * 13) + (float) time + partialTicks;
        bannerModel.bannerSlate.rotateAngleX = (-0.0125F + 0.01F * MathHelper.cos(wave * (float) Math.PI * 0.02F)) * (float) Math.PI;
        GlStateManager.enableRescaleNormal();
        ResourceLocation texture = getBannerResourceLocation(te);
        if (texture != null) {
            bindTexture(texture);
            GlStateManager.pushMatrix();
            GlStateManager.scale(0.6666667F, -0.6666667F, -0.6666667F);
            bannerModel.renderBanner();
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        GlStateManager.popMatrix();
    }

    private ResourceLocation getBannerResourceLocation(TileEntityBanner te) {
        return BannerTextures.BANNER_DESIGNS.getResourceLocation(te.getPatternResourceLocation(), te.getPatternList(), te.getColorList());
    }
}

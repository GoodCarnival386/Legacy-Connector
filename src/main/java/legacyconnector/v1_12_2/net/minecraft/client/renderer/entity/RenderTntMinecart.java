package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartTNT;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** 1.12.2 renderer of TNT minecarts: once lit, the TNT flashes white and swells just before it goes off. */
public class RenderTntMinecart extends RenderMinecart<EntityMinecartTNT> {
    public RenderTntMinecart(RenderManager renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    protected void renderCartContents(EntityMinecartTNT cart, float partialTicks, IBlockState state) {
        int fuse = cart.getFuseTicks();
        float left = (float) fuse - partialTicks + 1.0F;
        if (fuse > -1 && left < 10.0F) {
            float f = MathHelper.clamp(1.0F - left / 10.0F, 0.0F, 1.0F);
            f = f * f;
            f = f * f;
            float size = 1.0F + f * 0.3F;
            GlStateManager.scale(size, size, size);
        }
        super.renderCartContents(cart, partialTicks, state);
        if (fuse > -1 && fuse / 5 % 2 == 0) {
            GlStateManager.disableTexture2D();
            GlStateManager.disableLighting();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.DST_ALPHA);
            GlStateManager.color(1.0F, 1.0F, 1.0F, (1.0F - left / 100.0F) * 0.8F);
            GlStateManager.pushMatrix();
            Minecraft.getMinecraft().getBlockRendererDispatcher().renderBlockBrightness(Blocks.TNT.getDefaultState(), 1.0F);
            GlStateManager.popMatrix();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.disableBlend();
            GlStateManager.enableLighting();
            GlStateManager.enableTexture2D();
        }
    }
}

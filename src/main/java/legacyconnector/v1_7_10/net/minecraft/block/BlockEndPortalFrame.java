package legacyconnector.v1_7_10.net.minecraft.block;

/** The end portal frame: metadata bits 0-1 direction, 4 the eye of ender; RenderBlocks draws it (render type 26). */
public class BlockEndPortalFrame extends Block {
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon iconEndPortalFrameTop, iconEndPortalFrameEye;

    public BlockEndPortalFrame(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockEndPortalFrame() {
        super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.rock);
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        if (side == 1) return iconEndPortalFrameTop != null ? iconEndPortalFrameTop : mcc$vanillaIcon("endframe_top");
        if (side == 0) return legacyconnector.v1_7_10.net.minecraft.init.Blocks.end_stone.getBlockTextureFromSide(side);
        return mcc$ownIcon() != null ? blockIcon : mcc$vanillaIcon("endframe_side");
    }

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        blockIcon = register.registerIcon(getTextureName() + "_side");
        iconEndPortalFrameTop = register.registerIcon(getTextureName() + "_top");
        iconEndPortalFrameEye = register.registerIcon(getTextureName() + "_eye");
    }

    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIconEndPortalFrameEye() {
        return iconEndPortalFrameEye != null ? iconEndPortalFrameEye : mcc$vanillaIcon("endframe_eye");
    }

    public static boolean isEnderEyeInserted(int meta) {
        return (meta & 4) != 0;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 26;
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.8125F, 1.0F);
    }

    // ------------------------------------------------------------------ what a mod's frame inherits

    /** The frame, and the eye standing out of it. */
    @Override
    public void addCollisionBoxesToList(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB mask, java.util.List list, legacyconnector.v1_7_10.net.minecraft.entity.Entity entity) {
        if (mcc$vanilla != null) {
            super.addCollisionBoxesToList(world, x, y, z, mask, list, entity);
            return;
        }
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.8125F, 1.0F);
        super.addCollisionBoxesToList(world, x, y, z, mask, list, entity);
        if (isEnderEyeInserted(world.getBlockMetadata(x, y, z))) {
            setBlockBounds(0.3125F, 0.8125F, 0.3125F, 0.6875F, 1.0F, 0.6875F);
            super.addCollisionBoxesToList(world, x, y, z, mask, list, entity);
        }
        setBlockBoundsForItemRender();
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return null;
    }

    @Override
    public void onBlockPlacedBy(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase placer, legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        if (mcc$vanilla != null) {
            super.onBlockPlacedBy(world, x, y, z, placer, stack);
            return;
        }
        int facing = ((legacyconnector.v1_7_10.net.minecraft.util.MathHelper.floor_double(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$rotationYaw(placer) * 4.0F / 360.0F + 0.5D) & 3) + 2) % 4;
        world.setBlockMetadataWithNotify(x, y, z, facing, 2);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return mcc$vanilla == null || super.hasComparatorInputOverride();
    }

    @Override
    public int getComparatorInputOverride(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, int side) {
        if (mcc$vanilla != null) return super.getComparatorInputOverride(world, x, y, z, side);
        return isEnderEyeInserted(world.getBlockMetadata(x, y, z)) ? 15 : 0;
    }
}

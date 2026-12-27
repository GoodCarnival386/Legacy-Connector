package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;

/** A block with sixteen dye colours in its metadata (wool, stained clay, carpet). */
public class BlockColored extends Block {
    public BlockColored(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockColored(Material material) {
        super(material);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabBlock);
    }

    /** Block metadata to dye metadata (and back): the two are mirrored. */
    public static int func_150032_b(int meta) {
        return ~meta & 15;
    }

    public static int func_150031_c(int meta) {
        return ~meta & 15;
    }

    /** The 1.4.7 names of the two conversions above. */
    public static int getBlockFromDye(int dye) {
        return ~dye & 15;
    }

    public static int getDyeFromBlock(int meta) {
        return ~meta & 15;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    /** Forge 1.7.10's {@code Block.recolourBlock} patch applies to wool only (stained clay and the rest answer false): a dye gun or paintbrush sets the colour. */
    @Override
    public boolean recolourBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z,
            legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection side, int colour) {
        if (this != legacyconnector.v1_7_10.net.minecraft.init.Blocks.wool) return false;
        int meta = world.getBlockMetadata(x, y, z);
        if (meta == colour || colour < 0 || colour > 15) return false;
        world.setBlockMetadataWithNotify(x, y, z, colour, 3);
        return true;
    }

    // ------------------------------------------------------------------ what a mod's coloured block inherits
    private legacyconnector.v1_7_10.net.minecraft.util.IIcon[] field_150033_a;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        field_150033_a = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[16];
        for (int i = 0; i < field_150033_a.length; ++i) {
            field_150033_a[i] = register.registerIcon(getTextureName() + "_" + legacyconnector.v1_7_10.net.minecraft.item.ItemDye.dyeIcons[func_150031_c(i)]);
        }
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        return mcc$vanilla != null || blockIndexInTexture >= 0 || field_150033_a == null ? super.getIcon(side, meta) : field_150033_a[meta % field_150033_a.length];
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.block.material.MapColor getMapColor(int meta) {
        return mcc$vanilla != null ? super.getMapColor(meta) : legacyconnector.v1_7_10.net.minecraft.block.material.MapColor.getMapColorForBlockColored(meta);
    }

    @Override
    public void getSubBlocks(legacyconnector.v1_7_10.net.minecraft.item.Item item, legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        if (mcc$vanilla != null) super.getSubBlocks(item, tab, list);
        else for (int meta = 0; meta < 16; ++meta) list.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, 1, meta));
    }
}

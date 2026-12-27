package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;

/** 1.7.10's stone bricks: plain, mossy, cracked and chiseled by metadata; each drops itself with its own metadata. */
public class BlockStoneBrick extends Block {
    /** The variant names (unlocalized-name suffixes). */
    public static final String[] field_150142_a = new String[] {"default", "mossy", "cracked", "chiseled"};
    /** The texture suffixes of the variants. */
    public static final String[] field_150141_b = new String[] {null, "mossy", "cracked", "carved"};

    public BlockStoneBrick(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockStoneBrick() {
        super(Material.rock);
        setCreativeTab(CreativeTabs.tabBlock);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    private legacyconnector.v1_7_10.net.minecraft.util.IIcon[] field_150143_M;

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        if (mcc$vanilla != null) {
            super.registerBlockIcons(register);
            return;
        }
        field_150143_M = new legacyconnector.v1_7_10.net.minecraft.util.IIcon[field_150141_b.length];
        for (int i = 0; i < field_150143_M.length; ++i) {
            field_150143_M[i] = register.registerIcon(field_150141_b[i] == null ? getTextureName() : getTextureName() + "_" + field_150141_b[i]);
        }
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        if (mcc$vanilla != null || blockIndexInTexture >= 0 || field_150143_M == null) return super.getIcon(side, meta);
        return field_150143_M[meta < 0 || meta >= field_150141_b.length ? 0 : meta];
    }

    @Override
    public void getSubBlocks(legacyconnector.v1_7_10.net.minecraft.item.Item item, legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        if (mcc$vanilla != null) super.getSubBlocks(item, tab, list);
        else for (int meta = 0; meta < 4; ++meta) list.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, 1, meta));
    }
}

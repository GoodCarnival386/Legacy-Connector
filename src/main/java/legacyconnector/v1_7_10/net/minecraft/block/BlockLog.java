package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/** Vanilla 1.7.10 log base: wood pillar; subclasses fill the side/top icon arrays in registerBlockIcons. */
public abstract class BlockLog extends BlockRotatedPillar {
    protected IIcon[] field_150167_a;
    protected IIcon[] field_150166_b;

    public BlockLog(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    @Override
    public void mcc$fillMissingVanillaIcons() {
        if (mcc$vanilla == null) return;
        String[] woods = mcc$vanilla.legacyName().endsWith("log2") ? new String[] {"acacia", "big_oak"} : new String[] {"oak", "spruce", "birch", "jungle"};
        String[] sides = new String[woods.length], tops = new String[woods.length];
        for (int i = 0; i < woods.length; i++) {
            sides[i] = "log_" + woods[i];
            tops[i] = "log_" + woods[i] + "_top";
        }
        field_150167_a = mcc$fillIcons(field_150167_a, sides);
        field_150166_b = mcc$fillIcons(field_150166_b, tops);
    }

    public BlockLog() {
        super(Material.wood);
        this.setHardness(2.0F);
        this.setStepSound(soundTypeWood);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabBlock);
    }

    @Override
    protected IIcon getSideIcon(int variant) {
        return field_150167_a == null || field_150167_a.length == 0 ? blockIcon : field_150167_a[variant % field_150167_a.length];
    }

    @Override
    protected IIcon getTopIcon(int variant) {
        return field_150166_b == null || field_150166_b.length == 0 ? field_150164_N : field_150166_b[variant % field_150166_b.length];
    }

    public static int func_150165_c(int meta) {
        return meta & 3;
    }

    @Override
    public boolean isWood(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    public boolean canSustainLeaves(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    /** 1.7.10: a broken log tells the leaves within four blocks to check for another log (a mod's log; vanilla logs and leaves do it natively). */
    @Override
    public void breakBlock(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, Block block, int meta) {
        super.breakBlock(world, x, y, z, block, meta);
        if (mcc$vanilla != null) return;
        int range = 4, reach = range + 1;
        if (!world.checkChunksExist(x - reach, y - reach, z - reach, x + reach, y + reach, z + reach)) return;
        for (int i = -range; i <= range; i++) {
            for (int j = -range; j <= range; j++) {
                for (int k = -range; k <= range; k++) {
                    Block b = world.getBlock(x + i, y + j, z + k);
                    if (b != null && b.isLeaves(world, x + i, y + j, z + k)) b.beginLeavesDecay(world, x + i, y + j, z + k);
                }
            }
        }
    }

    /** Up to 1.6.4 there was one log class with four woods; 1.7 moved them to {@link BlockOldLog}. */
    @Override
    public void getSubBlocks(legacyconnector.v1_7_10.net.minecraft.item.Item item, legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        if (!mcc$before17()) super.getSubBlocks(item, tab, list);
        else for (int meta = 0; meta < 4; ++meta) list.add(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(item, 1, meta));
    }

    /** The block itself; up to 1.6.4 the game's log, whatever log it was. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        if (mcc$before17()) return legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_7_10.net.minecraft.init.Blocks.log);
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(this);
    }
}

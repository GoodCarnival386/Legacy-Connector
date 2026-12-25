package legacyconnector.v1_7_10.net.minecraft.block;

/** The wooden slab (half or double) of the six wood types; mods build slabs of their own woods on it. */
public class BlockWoodSlab extends BlockSlab {
    public BlockWoodSlab(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockWoodSlab(boolean doubleSlab) {
        super(doubleSlab, legacyconnector.v1_7_10.net.minecraft.block.material.Material.wood);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabBlock);
    }

    /** A mod's wooden slab that names no item of its own drops the game's. */
    @Override
    public legacyconnector.v1_7_10.net.minecraft.item.Item getItemDropped(int meta, java.util.Random random, int fortune) {
        return mcc$vanilla != null ? super.getItemDropped(meta, random, fortune) : legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_slab);
    }

    @Override
    protected legacyconnector.v1_7_10.net.minecraft.item.ItemStack createStackedBlock(int meta) {
        return mcc$vanilla != null ? super.createStackedBlock(meta) : new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_slab), 2, meta & 7);
    }
}

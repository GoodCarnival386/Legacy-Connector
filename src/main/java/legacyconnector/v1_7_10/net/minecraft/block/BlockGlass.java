package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;

/** Glass: see-through, and the base of glass blocks that mods add. */
public class BlockGlass extends BlockBreakable {
    public BlockGlass(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockGlass(Material material, boolean ignoreSimilarity) {
        super("glass", material, ignoreSimilarity);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabBlock);
    }

    /** 1.7.10: silk touch takes it whole (the default answers no for a block that is not a full rendered cube). */
    @Override
    public boolean canSilkHarvest() {
        return true;
    }

    @Override
    public int quantityDropped(java.util.Random random) {
        return 0;
    }

    @Override
    public int getRenderBlockPass() {
        return 0;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }
}

package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;

/** Vanilla 1.7.10 glass/ice base: a named texture, not opaque, hides faces against itself. */
public class BlockBreakable extends Block {
    private boolean ignoreSimilarity;
    private String name;

    public BlockBreakable(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockBreakable(Material material) {
        super(material);
    }

    protected BlockBreakable(String textureName, Material material, boolean ignoreSimilarity) {
        super(material);
        this.ignoreSimilarity = ignoreSimilarity;
        this.name = textureName;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    /** Whether neighbouring blocks of this kind hide the faces between them (glass); read by the adapter's skipRendering. */
    public boolean mcc$hidesSimilarNeighbours() {
        return !ignoreSimilarity;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        if (!ignoreSimilarity && world.getBlock(x, y, z) == this) return false;
        return super.shouldSideBeRendered(world, x, y, z, side);
    }

    @Override
    public void registerBlockIcons(IIconRegister register) {
        this.blockIcon = register.registerIcon(name != null ? name : getTextureName());
    }
}

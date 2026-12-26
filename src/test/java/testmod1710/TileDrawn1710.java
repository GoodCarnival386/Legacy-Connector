package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;

/** A mod's blocks without a model of their own: one that its tile entity draws, one that nothing draws. */
public final class TileDrawn1710 {
    public static class Track extends Block {
        public Track() { super(Material.iron); }
        @Override public int getRenderType() { return -1; }
        @Override public boolean hasTileEntity(int meta) { return true; }
    }

    public static class Marker extends Block {
        public Marker() { super(Material.iron); }
        @Override public int getRenderType() { return -1; }
    }

    private TileDrawn1710() { }
}

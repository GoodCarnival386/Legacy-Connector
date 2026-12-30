package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The box a tile entity is culled with when its mod says nothing: Forge 1.7.10's TileEntity.getRenderBoundingBox. */
class TileRenderBox1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static class Shaped extends Block {
        AxisAlignedBB box;

        public Shaped() {
            super(Material.rock);
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
            return box;
        }
    }

    public static class Tile extends TileEntity {
    }

    private static AxisAlignedBB boxFor(AxisAlignedBB collision) {
        Shaped block = new Shaped();
        block.box = collision;
        TileEntity te = new Tile();
        te.blockType = block;
        return te.getRenderBoundingBox();
    }

    @Test
    void aBlockWithoutCollisionIsNeverCulled() {
        assertEquals(Double.NEGATIVE_INFINITY, boxFor(null).minX);
        assertEquals(Double.POSITIVE_INFINITY, boxFor(null).maxY);
    }

    @Test
    void aTallBlockIsCulledWithItsCollisionBox() {
        assertEquals(3.0D, boxFor(AxisAlignedBB.getBoundingBox(0, 0, 0, 1, 3, 1)).maxY);
    }
}

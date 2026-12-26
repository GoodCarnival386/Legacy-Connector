package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.HalfShapes;

class ShapedFacesTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aModsStairsAreSolidOnTheirBackAndTheirWholeSide() {
        HalfShapes.Stairs stairs = new HalfShapes.Stairs(new Block(Material.ROCK));
        var state = stairs.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST);
        assertTrue(stairs.isSideSolid(state, null, null, EnumFacing.EAST));
        assertTrue(stairs.isSideSolid(state, null, null, EnumFacing.DOWN));
        assertFalse(stairs.isSideSolid(state, null, null, EnumFacing.UP));
        assertFalse(stairs.isSideSolid(state, null, null, EnumFacing.WEST));
        assertTrue(stairs.isSideSolid(state.withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP), null, null, EnumFacing.UP));
    }

    @Test
    void aModThatAllowsSilkTouchHasItDespiteATileEntity() {
        HalfShapes.Spawner spawner = new HalfShapes.Spawner();
        assertTrue(spawner.canSilkHarvest(null, null, spawner.getDefaultState(), null));
    }
}

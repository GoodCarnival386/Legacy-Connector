package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLever.EnumOrientation;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod's lever is a BlockLever with nothing of its own but a timer: orientation, state, power and shape come from the class (EnderIO's resetting levers). */
class BlockLeverTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class ModLever extends BlockLever {
    }

    @Test
    void everyMetadataIsAStateOfItsOwn() {
        var lever = new ModLever();
        var seen = new HashSet<IBlockState>();
        for (int meta = 0; meta < 16; meta++) {
            IBlockState state = lever.getStateFromMeta(meta);
            assertEquals(meta, lever.getMetaFromState(state));
            seen.add(state);
        }
        assertEquals(16, seen.size());
        assertEquals(16, lever.getBlockState().getValidStates().size());
        assertEquals(EnumOrientation.NORTH, lever.getDefaultState().getValue(BlockLever.FACING));
        assertFalse(lever.getDefaultState().getValue(BlockLever.POWERED));
    }

    @Test
    void onlyALeverThatIsOnGivesPower() {
        var lever = new ModLever();
        IBlockState off = lever.getDefaultState().withProperty(BlockLever.FACING, EnumOrientation.UP_X);
        IBlockState on = off.cycleProperty(BlockLever.POWERED);
        assertTrue(lever.canProvidePower(off));
        assertEquals(0, lever.getWeakPower(off, null, null, EnumFacing.EAST));
        assertEquals(15, lever.getWeakPower(on, null, null, EnumFacing.EAST));
        assertEquals(15, lever.getStrongPower(on, null, null, EnumFacing.UP), "the block it stands on");
        assertEquals(0, lever.getStrongPower(on, null, null, EnumFacing.EAST));
        assertEquals(0, lever.getStrongPower(off, null, null, EnumFacing.UP));
    }

    @Test
    void theShapeFollowsTheSideItHangsOn() {
        var lever = new ModLever();
        assertEquals(0.6D, lever.getBoundingBox(lever.getStateFromMeta(5), null, null).maxY);
        assertEquals(0.4D, lever.getBoundingBox(lever.getStateFromMeta(0), null, null).minY);
        assertEquals(0.375D, lever.getBoundingBox(lever.getStateFromMeta(1), null, null).maxX);
        assertFalse(lever.isFullCube(lever.getDefaultState()));
        assertFalse(lever.isOpaqueCube(lever.getDefaultState()));
    }

    @Test
    void turnsWithAStructure() {
        var lever = new ModLever();
        IBlockState north = lever.getDefaultState();
        assertEquals(EnumOrientation.EAST, lever.withRotation(north, Rotation.CLOCKWISE_90).getValue(BlockLever.FACING));
        IBlockState floor = north.withProperty(BlockLever.FACING, EnumOrientation.UP_X);
        assertEquals(EnumOrientation.UP_Z, lever.withRotation(floor, Rotation.CLOCKWISE_90).getValue(BlockLever.FACING));
        assertEquals(EnumOrientation.UP_X, lever.withRotation(floor, Rotation.CLOCKWISE_180).getValue(BlockLever.FACING));
        assertEquals(EnumOrientation.SOUTH, lever.withMirror(north, Mirror.LEFT_RIGHT).getValue(BlockLever.FACING));
    }
}

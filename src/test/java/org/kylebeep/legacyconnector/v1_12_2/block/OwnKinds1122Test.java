package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockCocoa;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPortal;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSlab;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStairs;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFlowerPot;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnKinds1122;
import testmod1122.Stairs1122;

/** What a mod's block inherits from the kind of 1.12.2 it extends (each rule read from the game's bytecode). */
class OwnKinds1122Test {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static OwnKinds1122.Place place() throws Exception {
        var world = Allocated.of(OwnKinds1122.Place.class);
        world.reset();
        return world;
    }

    @Test
    void nothingHoldsOnToTorchesLaddersCakesAndPods() throws Exception {
        var world = place();
        for (Block block : List.of(new OwnKinds1122.Torch(), new OwnKinds1122.Rungs(), new OwnKinds1122.Cake(), new OwnKinds1122.Pod())) {
            for (EnumFacing side : EnumFacing.values()) {
                assertEquals(BlockFaceShape.UNDEFINED, block.getBlockFaceShape(world, block.getDefaultState(), POS, side), block.getClass() + " " + side);
            }
        }
    }

    @Test
    void aHalfSlabHoldsOnItsFlatSideOnly() throws Exception {
        var world = place();
        var half = new OwnKinds1122.Slab(false);
        var bottom = half.getDefaultState().withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.BOTTOM);
        var top = bottom.withProperty(BlockSlab.HALF, BlockSlab.EnumBlockHalf.TOP);
        for (EnumFacing side : EnumFacing.values()) {
            assertEquals(side == EnumFacing.DOWN, half.getBlockFaceShape(world, bottom, POS, side) == BlockFaceShape.SOLID, "bottom " + side);
            assertEquals(side == EnumFacing.UP, half.getBlockFaceShape(world, top, POS, side) == BlockFaceShape.SOLID, "top " + side);
            assertEquals(side == EnumFacing.DOWN, half.doesSideBlockRendering(bottom, world, POS, side), "hides " + side);
        }
        var whole = new OwnKinds1122.Slab(true);
        assertEquals(BlockFaceShape.SOLID, whole.getBlockFaceShape(world, whole.getDefaultState(), POS, EnumFacing.EAST));
    }

    @Test
    void stairsHoldOnTheirBackAndFlatSide() throws Exception {
        var world = place();
        var stairs = new Stairs1122.Steps(Blocks.STONE.getDefaultState());
        var state = stairs.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST).withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.BOTTOM);
        for (EnumFacing side : EnumFacing.values()) {
            boolean whole = side == EnumFacing.EAST || side == EnumFacing.DOWN;
            assertEquals(whole, stairs.getBlockFaceShape(world, state, POS, side) == BlockFaceShape.SOLID, side.toString());
            assertEquals(whole, stairs.doesSideBlockRendering(state, world, POS, side), "hides " + side);
        }
    }

    @Test
    void aFireNeedsAFloorOrFuel() throws Exception {
        var world = place();
        var fire = new OwnKinds1122.Fire();
        world.put(POS, fire.getDefaultState());
        world.put(POS.down(), new OwnKinds1122.Tinder().getDefaultState());
        fire.neighborChanged(fire.getDefaultState(), world, POS, fire, POS.down());
        assertEquals(List.of(), world.log);
        world.put(POS.down(), Blocks.AIR.getDefaultState());
        fire.neighborChanged(fire.getDefaultState(), world, POS, fire, POS.down());
        assertEquals(List.of("set 64 air 3"), world.log);
    }

    @Test
    void aFireEatsWhatBurnsBelowItUnlessTheRuleForbids() throws Exception {
        var world = place();
        var fire = new OwnKinds1122.Fire();
        var tinder = new OwnKinds1122.Tinder();
        world.put(POS, fire.getDefaultState());
        world.put(POS.down(), tinder.getDefaultState());
        fire.updateTick(world, POS, fire.getDefaultState(), OwnKinds1122.always(0));
        assertEquals(List.of(), world.log);
        world.fireTicks = true;
        fire.updateTick(world, POS, fire.getDefaultState(), OwnKinds1122.always(0));
        assertEquals("set 64 Fire 4", world.log.get(0));
        assertEquals("later true", world.log.get(1));
        assertTrue(world.log.contains("set 63 Fire 3"), world.log.toString());
    }

    @Test
    void aPortalShowsItsBroadFacesOnly() throws Exception {
        var world = place();
        var portal = new OwnKinds1122.Portal();
        var state = portal.getDefaultState().withProperty(BlockPortal.AXIS, EnumFacing.Axis.X);
        world.put(POS, state);
        world.put(POS.east(), state);
        assertFalse(portal.shouldSideBeRendered(state, world, POS, EnumFacing.EAST));
        assertFalse(portal.shouldSideBeRendered(state, world, POS, EnumFacing.UP));
        assertTrue(portal.shouldSideBeRendered(state, world, POS, EnumFacing.NORTH));
        assertTrue(portal.shouldSideBeRendered(state, world, POS, EnumFacing.SOUTH));
    }

    @Test
    void aPotDropsItsPlantToo() throws Exception {
        var world = place();
        world.tile = new TileEntityFlowerPot(Items.APPLE, 0);
        var pot = new OwnKinds1122.Pot();
        NonNullList<ItemStack> drops = NonNullList.create();
        pot.getDrops(drops, world, POS, pot.getDefaultState(), 0);
        assertEquals(List.of(Items.FLOWER_POT, Items.APPLE), drops.stream().map(ItemStack::getItem).toList());
        assertTrue(pot.removedByPlayer(pot.getDefaultState(), world, POS, null, true));
        assertEquals(List.of(), world.log);
    }

    @Test
    void theHalvesOfATallPlantGoTogetherAndDropOnce() throws Exception {
        var world = place();
        var tall = new OwnKinds1122.Tall();
        var lower = tall.getDefaultState().withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.LOWER);
        var upper = tall.getDefaultState().withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.UPPER);
        world.put(POS.up(), upper);
        tall.updateTick(world, POS.up(), upper, OwnKinds1122.always(0));
        assertEquals(List.of("set 65 air 2"), world.log);
        assertEquals(0, tall.drops);
        world.log.clear();
        world.put(POS, lower);
        tall.updateTick(world, POS, lower, OwnKinds1122.always(0));
        assertEquals(List.of("set 64 air 3"), world.log);
        assertEquals(1, tall.drops);
    }

    @Test
    void aFlowerListsItsKindsAndStandsOffTheMiddle() throws Exception {
        var flower = new OwnKinds1122.Flower();
        NonNullList<ItemStack> kinds = NonNullList.create();
        flower.getSubBlocks(null, kinds);
        assertEquals(9, kinds.size());
        assertEquals(3, flower.damageDropped(flower.getStateFromMeta(3)));
        var at = new BlockPos(17, 70, -5);
        var modern = net.minecraft.util.Mth.getSeed(17, 0, -5);
        var offset = flower.getOffset(flower.getDefaultState(), place(), at);
        assertEquals(((modern & 15L) / 15.0F - 0.5D) * 0.5D, offset.x, 1.0E-6D);
        assertEquals(0.0D, offset.y);
        assertEquals(((modern >> 8 & 15L) / 15.0F - 0.5D) * 0.5D, offset.z, 1.0E-6D);
    }

    @Test
    void aPodGrowsOutwardFromItsLog() throws Exception {
        var pod = new OwnKinds1122.Pod();
        var ripe = pod.getDefaultState().withProperty(BlockCocoa.FACING, EnumFacing.WEST).withProperty(BlockCocoa.AGE, 2);
        var box = pod.getBoundingBox(ripe, place(), POS);
        assertEquals(0.0625D, box.minX);
        assertEquals(0.5625D, box.maxX);
        assertEquals(0.1875D, box.minY);
    }

    /** Read from the switches of BlockRail, BlockRailPowered and BlockRailDetector, which are alike. */
    @Test
    void railsTurnWithAStructure() {
        var state = new OwnKinds1122.Rail().getDefaultState();
        var shape = legacyconnector.v1_12_2.net.minecraft.block.BlockRail.SHAPE;
        String[][] turned = {
            // shape, quarter turn right, half turn, quarter turn left, mirrored left-right, mirrored front-back
            {"NORTH_SOUTH", "EAST_WEST", "EAST_WEST", "EAST_WEST", "NORTH_SOUTH", "NORTH_SOUTH"},
            {"EAST_WEST", "NORTH_SOUTH", "NORTH_SOUTH", "NORTH_SOUTH", "EAST_WEST", "EAST_WEST"},
            {"ASCENDING_EAST", "ASCENDING_SOUTH", "ASCENDING_WEST", "ASCENDING_NORTH", "ASCENDING_EAST", "ASCENDING_WEST"},
            {"ASCENDING_NORTH", "ASCENDING_EAST", "ASCENDING_SOUTH", "ASCENDING_WEST", "ASCENDING_SOUTH", "ASCENDING_NORTH"},
            {"SOUTH_EAST", "SOUTH_WEST", "NORTH_WEST", "NORTH_EAST", "NORTH_EAST", "SOUTH_WEST"},
            {"NORTH_WEST", "NORTH_EAST", "SOUTH_EAST", "SOUTH_WEST", "SOUTH_WEST", "NORTH_EAST"}};
        for (String[] row : turned) {
            var from = state.withProperty(shape, legacyconnector.v1_12_2.net.minecraft.block.BlockRailBase.EnumRailDirection.valueOf(row[0]));
            assertEquals(row[1], from.withRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.CLOCKWISE_90).getValue(shape).name(), row[0]);
            assertEquals(row[2], from.withRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.CLOCKWISE_180).getValue(shape).name(), row[0]);
            assertEquals(row[3], from.withRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.COUNTERCLOCKWISE_90).getValue(shape).name(), row[0]);
            assertEquals(row[4], from.withMirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror.LEFT_RIGHT).getValue(shape).name(), row[0]);
            assertEquals(row[5], from.withMirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror.FRONT_BACK).getValue(shape).name(), row[0]);
        }
    }

    @Test
    void theArmsOfAFenceTurnWithAStructure() {
        var north = legacyconnector.v1_12_2.net.minecraft.block.BlockFence.NORTH;
        var east = legacyconnector.v1_12_2.net.minecraft.block.BlockFence.EAST;
        var west = legacyconnector.v1_12_2.net.minecraft.block.BlockFence.WEST;
        var state = new OwnKinds1122.Fence().getDefaultState().withProperty(north, true);
        var right = state.withRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.CLOCKWISE_90);
        assertTrue(right.getValue(east));
        assertFalse(right.getValue(north));
        assertTrue(state.withRotation(legacyconnector.v1_12_2.net.minecraft.util.Rotation.COUNTERCLOCKWISE_90).getValue(west));
        assertTrue(state.withMirror(legacyconnector.v1_12_2.net.minecraft.util.Mirror.LEFT_RIGHT).getValue(legacyconnector.v1_12_2.net.minecraft.block.BlockFence.SOUTH));
    }
}

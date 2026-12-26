package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityComparator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.GridWorld1710;
import testmod1710.RedstoneKinds1710;

/**
 * What 1.7.10's redstone blocks do when they are placed, for a mod's block that inherits it. The expected calls are read from 1.7.10's bytecode
 * (onBlockAdded of BlockRedstoneDiode, BlockRedstoneComparator, BlockTripWire, and BlockRedstoneWire).
 */
class RedstoneAdded1710Test {
    private Noting world;

    /** Notes who is told about a change, and answers for the power around. */
    public static class Noting extends GridWorld1710 {
        public List<String> told;
        public int strongest;
        @Override public void notifyBlockOfNeighborChange(int x, int y, int z, Block block) { told.add("one " + x + " " + y + " " + z); }
        @Override public void notifyBlocksOfNeighborChange(int x, int y, int z, Block block) { told.add("around " + x + " " + y + " " + z); }
        @Override public void notifyBlocksOfNeighborChange(int x, int y, int z, Block block, int skip) { told.add("around " + x + " " + y + " " + z + " but " + skip); }
        public Runnable asking;
        @Override public int getStrongestIndirectPower(int x, int y, int z) {
            if (asking != null) asking.run();
            return strongest;
        }
        public List<String> asked;
        @Override public void scheduleBlockUpdate(int x, int y, int z, Block block, int delay) { asked.add(x + " " + y + " " + z + " " + delay); }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void empty() throws Exception {
        world = Allocated.of(Noting.class);
        world.reset();
        world.told = new ArrayList<>();
        world.asked = new ArrayList<>();
        var rand = legacyconnector.v1_7_10.net.minecraft.world.World.class.getDeclaredField("rand"); // the sound of a hook that lets go
        rand.setAccessible(true);
        rand.set(world, new java.util.Random(1));
    }

    private void place(Block block, int meta) {
        world.setBlock(0, 10, 0, block, meta, 2);
        block.onBlockAdded(world, 0, 10, 0);
    }

    /** The block in front hears of it, and that block's neighbours except the repeater itself. */
    @Test
    void aRepeaterTellsTheBlockInFront() {
        String[] expected = {"0 10 -1 but 3", "1 10 0 but 4", "0 10 1 but 2", "-1 10 0 but 5"};
        for (int direction = 0; direction < 4; direction++) {
            world.told.clear();
            place(new RedstoneKinds1710.Repeater(), direction);
            String at = expected[direction];
            assertEquals(List.of("one " + at.substring(0, at.indexOf(" but")), "around " + at), world.told, "direction " + direction);
        }
    }

    @Test
    void aComparatorAlsoGetsItsTileEntity() {
        place(new RedstoneKinds1710.Comparator(), 1);
        assertEquals(List.of("one 1 10 0", "around 1 10 0 but 4"), world.told);
        assertInstanceOf(TileEntityComparator.class, world.getTileEntity(0, 10, 0));
    }

    /** Bit 2 says that the wire hangs in the air. */
    @Test
    void aTripWireSeesWhatIsUnderIt() {
        place(new RedstoneKinds1710.Trip(), 0);
        assertEquals(2, world.getBlockMetadata(0, 10, 0));
        world.setBlock(0, 9, 0, Blocks.stone);
        place(new RedstoneKinds1710.Trip(), 2);
        assertEquals(0, world.getBlockMetadata(0, 10, 0));
        assertEquals(List.of("meta 2 3", "meta 0 3"), world.log);
    }

    @Test
    void aWireTakesThePowerBesideIt() {
        world.strongest = 9;
        place(new RedstoneKinds1710.Wire(), 0);
        assertEquals(9, world.getBlockMetadata(0, 10, 0));
        assertEquals(List.of("meta 9 2"), world.log);
        assertTrue(world.told.containsAll(List.of("around 0 10 0", "around 1 10 0", "around -1 10 0", "around 0 11 0", "around 0 9 0", "around 0 10 1", "around 0 10 -1")));
    }

    /** From a wire of its own kind it takes one less: beside it, one down past an open block, one up over a full block. */
    @Test
    void aWireTakesThePowerOfItsKind() {
        Block wire = new RedstoneKinds1710.Wire();
        world.setBlock(1, 10, 0, wire, 7, 2);
        place(wire, 0);
        assertEquals(6, world.getBlockMetadata(0, 10, 0));

        world.reset();
        world.setBlock(0, 9, -1, wire, 5, 2);
        place(wire, 0);
        assertEquals(4, world.getBlockMetadata(0, 10, 0), "down");

        world.reset();
        world.setBlock(-1, 10, 0, Blocks.stone);
        world.setBlock(-1, 11, 0, wire, 12, 2);
        place(wire, 0);
        assertEquals(11, world.getBlockMetadata(0, 10, 0), "up");
        world.setBlock(0, 11, 0, Blocks.stone);
        place(wire, 0);
        assertEquals(0, world.getBlockMetadata(0, 10, 0), "a full block above cuts it off");
    }

    /** Without a change of power it still tells the blocks above and below, and the wires around. */
    @Test
    void aWireWithoutPowerTellsAboveAndBelow() {
        Block wire = new RedstoneKinds1710.Wire();
        place(wire, 0);
        assertEquals(List.of("around 0 11 0", "around 0 9 0"), world.told);
        assertEquals(List.of(), world.log);

        world.told.clear();
        world.setBlock(1, 9, 0, wire, 0, 2);
        place(wire, 0);
        assertEquals(List.of("around 0 11 0", "around 0 9 0", "around 1 9 0", "around 0 9 0", "around 2 9 0", "around 1 9 -1", "around 1 9 1", "around 1 8 0", "around 1 10 0"), world.told);
    }

    /** Hooks at z 0 (facing south) and z 4, the game's wire between them except at z 2. */
    private Block line(int hooks) {
        world.setBlock(0, 10, 0, Blocks.tripwire_hook, hooks, 2);
        world.setBlock(0, 10, 4, Blocks.tripwire_hook, 2 | hooks, 2);
        world.setBlock(0, 10, 1, Blocks.tripwire);
        world.setBlock(0, 10, 3, Blocks.tripwire);
        Block wire = new RedstoneKinds1710.Trip();
        world.setBlock(0, 10, 2, wire, 0, 2);
        return wire;
    }

    private List<Integer> metas() {
        List<Integer> out = new ArrayList<>();
        for (int z = 0; z < 5; z++) out.add(world.getBlockMetadata(0, 10, z));
        return out;
    }

    /** The hook takes the mod's wire for what it says and connects; its own next look is asked for in ten ticks. The mod's wire stays. */
    @Test
    void aHookTakesAModsWireWhenThatChanges() {
        Block wire = line(0);
        wire.onBlockAdded(world, 0, 10, 2);
        assertEquals(List.of(4, 4, 6, 4, 6), metas());
        assertSame(wire, world.getBlock(0, 10, 2));
        assertEquals(List.of("0 10 4 10"), world.asked, "the hook south of the wire, whose line runs back north");
        assertTrue(world.log.contains("random.click 0.4"));
    }

    /** With a floor under the hook but none under the wire the two do not belong to one line. */
    @Test
    void aWireAtAnotherHeightThanTheHookDoesNotConnect() {
        Block wire = line(0);
        world.setBlock(0, 9, 4, Blocks.stone);
        wire.onBlockAdded(world, 0, 10, 2);
        assertEquals(List.of(0, 0, 2, 0, 2), metas());
    }

    @Test
    void aBrokenWirePullsTheHooksUnlessItWasCut() {
        Block wire = line(4);
        wire.breakBlock(world, 0, 10, 2, wire, 6);
        assertEquals(12, world.getBlockMetadata(0, 10, 0));
        assertEquals(14, world.getBlockMetadata(0, 10, 4));

        world.reset();
        wire = line(4);
        wire.breakBlock(world, 0, 10, 2, wire, 14);
        assertEquals(0, world.getBlockMetadata(0, 10, 0));
        assertEquals(2, world.getBlockMetadata(0, 10, 4));
    }

    @Test
    void aWireIsStringOneWalksThrough() {
        Block wire = new RedstoneKinds1710.Trip();
        world.setBlock(0, 10, 0, wire, 2, 2);
        assertEquals(null, wire.getCollisionBoundingBoxFromPool(world, 0, 10, 0));
        assertSame(legacyconnector.v1_7_10.net.minecraft.init.Items.string, wire.getItemDropped(2, new java.util.Random(), 0));
        wire.onNeighborBlockChange(world, 0, 10, 0, Blocks.stone);
        assertSame(wire, world.getBlock(0, 10, 0), "nothing under it, as its metadata says");
    }

    private String powers(Block wire) {
        var out = new StringBuilder();
        for (int side = 0; side < 6; side++) out.append(side == 0 ? "" : " ").append(wire.isProvidingWeakPower(world, 0, 10, 0, side));
        return out.toString();
    }

    /** isProvidingWeakPower of 1.7.10: to the block below always, to the sides as a dot or along its line. */
    @Test
    void aWirePowersTheBlocksItLeadsTo() {
        Block wire = new RedstoneKinds1710.Wire();
        world.setBlock(0, 10, 0, wire, 0, 2);
        assertEquals("0 0 0 0 0 0", powers(wire));
        world.setBlock(0, 10, 0, wire, 7, 2);
        assertEquals("0 7 7 7 7 7", powers(wire), "a dot");
        world.setBlock(-1, 10, 0, Blocks.redstone_wire);
        assertEquals("0 7 0 0 7 0", powers(wire), "a line west");
        world.setBlock(0, 10, 1, Blocks.redstone_wire);
        assertEquals("0 7 0 0 0 0", powers(wire), "a corner");
        world.setBlock(-1, 10, 0, Blocks.stone);
        world.setBlock(-1, 11, 0, Blocks.redstone_wire);
        assertEquals("0 7 0 0 0 0", powers(wire), "a corner that climbs");
        world.setBlock(0, 11, 0, Blocks.stone);
        assertEquals("0 7 0 7 0 0", powers(wire), "cut off by the block above it");
    }

    /** While a wire asks who powers it, wires of its kind give nothing: they would keep each other on. */
    @Test
    void aWireGivesNothingWhileItAsksForPower() {
        Block wire = new RedstoneKinds1710.Wire();
        world.setBlock(0, 10, 0, wire, 9, 2);
        List<String> seen = new ArrayList<>();
        world.asking = () -> seen.add(wire.canProvidePower() + " " + wire.isProvidingWeakPower(world, 0, 10, 0, 1) + " " + wire.isProvidingStrongPower(world, 0, 10, 0, 1));
        world.setBlock(0, 9, 0, Blocks.stone);
        wire.onNeighborBlockChange(world, 0, 10, 0, Blocks.stone);
        assertEquals(List.of("false 0 0"), seen);
        assertEquals(8, world.getBlockMetadata(0, 10, 0), "nothing powers it: one less with every look");
        assertEquals("true 8 8", wire.canProvidePower() + " " + wire.isProvidingWeakPower(world, 0, 10, 0, 1) + " " + wire.isProvidingStrongPower(world, 0, 10, 0, 1));
    }

    @Test
    void aWireStandsOnASolidTopOrGlowstone() {
        Block wire = new RedstoneKinds1710.Wire();
        assertEquals(false, wire.canPlaceBlockAt(world, 0, 10, 0));
        world.setBlock(0, 9, 0, Blocks.glowstone);
        assertTrue(wire.canPlaceBlockAt(world, 0, 10, 0));
        world.setBlock(0, 9, 0, Blocks.stone);
        assertTrue(wire.canPlaceBlockAt(world, 0, 10, 0));
        assertSame(legacyconnector.v1_7_10.net.minecraft.init.Items.redstone, wire.getItemDropped(3, new java.util.Random(), 0));
        assertEquals(null, wire.getCollisionBoundingBoxFromPool(world, 0, 10, 0));
    }

    @Test
    void aBrokenWireTellsEverySideThenTheWiresAround() {
        Block wire = new RedstoneKinds1710.Wire();
        world.setBlock(1, 10, 0, wire, 0, 2);
        wire.breakBlock(world, 0, 10, 0, wire, 0);
        assertEquals(List.of("around 0 11 0", "around 0 9 0", "around 1 10 0", "around -1 10 0", "around 0 10 1", "around 0 10 -1"), world.told.subList(0, 6));
        assertEquals(List.of("around 1 10 0", "around 0 10 0", "around 2 10 0", "around 1 10 -1", "around 1 10 1", "around 1 9 0", "around 1 11 0"), world.told.subList(6, 13));
        assertEquals(13, world.told.size());
    }
}

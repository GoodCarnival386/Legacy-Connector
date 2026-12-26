package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTripWire;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTripWireHook;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Lines1122;
import testmod1122.Pushers1122;

/** A 1.12.2 mod's trip wire and hook, as BlockTripWire and BlockTripWireHook have them. */
class TripWires1122Test {
    /** The line runs south: hook, wire, wire, hook. */
    private static final BlockPos FIRST = new BlockPos(0, 64, 0), NEAR = FIRST.south(), FAR = FIRST.south(2), LAST = FIRST.south(3);
    private Lines1122.Yard yard;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static IBlockState hook(EnumFacing facing) {
        return Blocks.TRIPWIRE_HOOK.getDefaultState().withProperty(BlockTripWireHook.FACING, facing);
    }

    @BeforeEach
    void line() {
        yard = new Lines1122.Yard();
        yard.states.put(FIRST, hook(EnumFacing.SOUTH));
        yard.states.put(NEAR, Blocks.TRIPWIRE.getDefaultState());
        yard.states.put(FAR, Blocks.TRIPWIRE.getDefaultState());
        yard.states.put(LAST, hook(EnumFacing.NORTH));
    }

    @Test
    void aModsWireSetsTheHooksOff() throws ReflectiveOperationException {
        var wire = new Lines1122.Wire();
        yard.states.put(FAR, wire.getDefaultState());
        wire.onBlockAdded(yard, FAR, wire.getDefaultState());
        assertTrue(yard.getBlockState(LAST).getValue(BlockTripWireHook.ATTACHED));
        assertFalse(yard.getBlockState(LAST).getValue(BlockTripWireHook.POWERED));

        var crate = Allocated.of(Pushers1122.Crate.class);
        yard.entities.add(crate);
        wire.onEntityCollision(yard, FAR, yard.getBlockState(FAR), crate);
        assertTrue(yard.getBlockState(FAR).getValue(BlockTripWire.POWERED));
        assertTrue(yard.getBlockState(LAST).getValue(BlockTripWireHook.POWERED));
        assertTrue(yard.done.contains("again in 10"));

        yard.entities.clear();
        wire.updateTick(yard, FAR, yard.getBlockState(FAR), new Random(1));
        assertFalse(yard.getBlockState(FAR).getValue(BlockTripWire.POWERED));
        assertFalse(yard.getBlockState(LAST).getValue(BlockTripWireHook.POWERED));
    }

    @Test
    void aModsHookFindsItsLine() {
        var own = new Lines1122.Hook();
        yard.states.put(FIRST, own.getDefaultState().withProperty(BlockTripWireHook.FACING, EnumFacing.SOUTH));
        own.onBlockPlacedBy(yard, FIRST, yard.getBlockState(FIRST), null, null);
        assertSame(own, yard.getBlockState(FIRST).getBlock());
        assertTrue(yard.getBlockState(FIRST).getValue(BlockTripWireHook.ATTACHED));
        assertTrue(yard.getBlockState(LAST).getValue(BlockTripWireHook.ATTACHED));
        assertTrue(yard.getBlockState(NEAR).getValue(BlockTripWire.ATTACHED));
        assertTrue(yard.done.contains("sound 0.7"));

        // it made the far hook one of its own, and the original knows only the game's as the end of a line
        assertSame(own, yard.getBlockState(LAST).getBlock());
        yard.states.put(LAST, hook(EnumFacing.NORTH));
        yard.states.put(NEAR, Blocks.AIR.getDefaultState());
        own.updateTick(yard, FIRST, yard.getBlockState(FIRST), new Random(1));
        assertFalse(yard.getBlockState(FIRST).getValue(BlockTripWireHook.ATTACHED));
        assertFalse(yard.getBlockState(FAR).getValue(BlockTripWire.ATTACHED));
        assertSame(Blocks.AIR, yard.getBlockState(NEAR).getBlock());
    }

    @Test
    void aHookHasItsBox() {
        var own = new Lines1122.Hook();
        assertEquals(new AxisAlignedBB(0.3125, 0, 0.625, 0.6875, 0.625, 1), own.getDefaultState().getBoundingBox(yard, FIRST));
        assertFalse(own.canPlaceBlockOnSide(yard, FIRST, EnumFacing.UP));
        assertFalse(own.canPlaceBlockAt(yard, new BlockPos(9, 64, 9)));
    }
}

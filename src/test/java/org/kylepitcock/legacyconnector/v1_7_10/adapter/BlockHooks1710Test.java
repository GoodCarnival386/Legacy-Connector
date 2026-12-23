package org.kylepitcock.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.GameForTests;
import org.kylepitcock.legacyconnector.core.HostedBeds;
import testmod1710.HostBlocks1710;

/** Forge's bed methods and positional isNormalCube of a 1.7.10 block, asked through its modern block. */
class BlockHooks1710Test {
    private static final BlockPos AT = new BlockPos(1, 64, 2);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void aModsBedIsABed() {
        var bag = new HostBlocks1710.SleepingBag();
        var state = LegacyBlockAdapter.create(bag).block().defaultBlockState();
        assertTrue(state.getBlock() instanceof HostedBeds.Host);
        assertTrue(state.isBed(EmptyBlockGetter.INSTANCE, AT, null));
        assertEquals(Direction.EAST, state.getBedDirection(null, AT));
        state.setBedOccupied(null, AT, null, true);
        assertEquals(true, bag.occupied);
        var spot = state.getRespawnPosition(null, null, AT, 0).orElseThrow().position();
        assertEquals(3.5, spot.x);
        assertEquals(64.1, spot.y, 1e-6);
        assertEquals(2.5, spot.z);
    }

    @Test
    void anotherBlockIsNone() {
        var state = LegacyBlockAdapter.create(new HostBlocks1710.Plain()).block().defaultBlockState();
        assertFalse(state.isBed(EmptyBlockGetter.INSTANCE, AT, null));
        assertTrue(state.getRespawnPosition(null, null, AT, 0).isEmpty());
        assertTrue(state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, AT));
    }

    @Test
    void theModSaysWhereItIsANormalCube() {
        var state = LegacyBlockAdapter.create(new HostBlocks1710.SleepingBag()).block().defaultBlockState();
        assertTrue(state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, AT));
        assertFalse(state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, AT.atY(0)));
    }
}

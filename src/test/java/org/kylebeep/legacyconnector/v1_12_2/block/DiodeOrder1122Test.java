package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneComparator;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneRepeater;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityComparator;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The order in which a mod's repeaters and comparators switch when several are due in one tick: 1.12.2's own priorities. */
class DiodeOrder1122Test {
    private static final BlockPos AT = new BlockPos(5, 70, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Repeater extends BlockRedstoneRepeater {
        Repeater(boolean powered) {
            super(powered);
        }
    }

    private static final class Comparator extends BlockRedstoneComparator {
        Comparator() {
            super(false);
        }
    }

    private static final class Circuit extends World {
        final Map<BlockPos, IBlockState> blocks = new HashMap<>();
        final List<String> updates = new ArrayList<>();
        int input;
        TileEntity tile;

        Circuit(Block at) {
            super((LevelAccessor) null);
            blocks.put(AT, at.getDefaultState());
            blocks.put(AT.down(), Blocks.STONE.getDefaultState());
        }

        /** Something that takes the signal and is a diode itself, turned the same way. */
        Circuit before(Block next) {
            blocks.put(AT.offset(blocks.get(AT).getValue(BlockRedstoneRepeater.FACING).getOpposite()), next.getDefaultState());
            return this;
        }

        List<String> told() {
            updates.clear();
            var state = blocks.get(AT);
            state.getBlock().neighborChanged(state, this, AT, Blocks.STONE, AT.east());
            return updates;
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos, Blocks.AIR.getDefaultState());
        }

        @Override
        public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            return true;
        }

        @Override
        public int getRedstonePower(BlockPos pos, EnumFacing facing) {
            return input;
        }

        @Override
        public TileEntity getTileEntity(BlockPos pos) {
            return tile;
        }

        @Override
        public boolean isBlockTickPending(BlockPos pos, Block blockType) {
            return false;
        }

        @Override
        public void scheduleUpdate(BlockPos pos, Block blockIn, int delay) {
            updates.add(delay + " ticks, no priority");
        }

        @Override
        public void updateBlockTick(BlockPos pos, Block blockIn, int delay, int priority) {
            updates.add(delay + " ticks, " + priority);
        }
    }

    @Test
    void aRepeaterThatGoesOn() {
        var circuit = new Circuit(new Repeater(false));
        assertEquals(List.of(), circuit.told());
        circuit.input = 15;
        assertEquals(List.of("2 ticks, -1"), circuit.told());
    }

    @Test
    void aRepeaterThatGoesOutComesEarlier() {
        assertEquals(List.of("2 ticks, -2"), new Circuit(new Repeater(true)).told());
    }

    @Test
    void aRepeaterBeforeAnotherComesFirst() {
        var on = new Circuit(new Repeater(false)).before(new Repeater(false));
        on.input = 15;
        assertEquals(List.of("2 ticks, -3"), on.told());
        assertEquals(List.of("2 ticks, -3"), new Circuit(new Repeater(true)).before(new Comparator()).told());
    }

    @Test
    void aShortPulseGoesOutAgain() {
        var block = new Repeater(false);
        var circuit = new Circuit(block);
        block.updateTick(circuit, AT, block.getDefaultState(), new Random(0));
        assertEquals(List.of("2 ticks, -1"), circuit.updates);
    }

    @Test
    void aComparatorIsDueOnlyWhenItsOutputChanges() {
        var circuit = new Circuit(new Comparator());
        assertEquals(List.of(), circuit.told(), "nothing in, nothing out");
        circuit.input = 7;
        assertEquals(List.of("2 ticks, 0"), circuit.told());
        assertEquals(List.of("2 ticks, -1"), circuit.before(new Repeater(false)).told());
        var tile = new TileEntityComparator();
        tile.setOutputSignal(7);
        circuit.tile = tile;
        circuit.blocks.computeIfPresent(AT, (pos, state) -> state.withProperty(BlockRedstoneComparator.POWERED, true));
        assertEquals(List.of(), circuit.told(), "it gives that out already");
    }
}

package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * 1.7.10's {@code Chunk.func_150807_a} called breakBlock and onBlockAdded for another metadata of the same block, too; {@code setBlockMetadata} called neither.
 * The expected order is read from its bytecode.
 */
class SetAgain1710Test {
    private static Telling block;
    private BlocksLevel level;
    private World world;

    static class Telling extends Block {
        final List<String> told = new ArrayList<>();
        Runnable whenBroken = () -> {};

        Telling() {
            super(Material.rock);
        }

        List<String> before;

        @Override
        public void onBlockPreDestroy(World world, int x, int y, int z, int meta) {
            if (before != null) before.add("goes " + meta + " still " + (world.getBlock(x, y, z) == this) + " " + world.getBlockMetadata(x, y, z));
        }

        @Override
        public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
            told.add("broken " + meta + " now " + world.getBlockMetadata(x, y, z));
            whenBroken.run();
        }

        @Override
        public void onBlockAdded(World world, int x, int y, int z) {
            told.add("added " + world.getBlockMetadata(x, y, z));
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        block = new Telling();
        block.mcc$modern = LegacyBlockAdapter.create(block).block();
    }

    @BeforeEach
    void place() throws ReflectiveOperationException {
        level = BlocksLevel.of(Map.of()).withServer();
        level.writes = true;
        world = World.mcc$wrap(level);
        block.whenBroken = () -> {};
        block.before = null;
        world.setBlock(3, 70, 5, block, 6, 2);
        block.told.clear();
    }

    @Test
    void anotherMetadataBreaksTheBlockAndAddsItAgain() {
        world.setBlock(3, 70, 5, block, 2, 2);
        assertEquals(List.of("broken 6 now 2", "added 2"), block.told);
    }

    @Test
    void aMetadataChangeAloneTellsTheBlockNothing() {
        world.setBlockMetadataWithNotify(3, 70, 5, 2, 2);
        world.setBlock(3, 70, 5, block, 2, 2); // stands there already
        assertEquals(List.of(), block.told);
    }

    /** A tripwire that falls while its hooks are told. */
    @Test
    void aBlockThatGoesWhileItBreaksIsNotAdded() {
        block.whenBroken = () -> {
            block.whenBroken = () -> {};
            world.setBlock(3, 70, 5, Blocks.air, 0, 2);
        };
        assertFalse(world.setBlock(3, 70, 5, block, 2, 2));
        assertEquals(List.of("broken 6 now 2", "broken 2 now 0"), block.told);
        assertEquals(Blocks.air, world.getBlock(3, 70, 5));
    }

    /** The write goes on with its own block, as 1.7.10 wrote its metadata once more. A metadata change inside breakBlock is no block set again. */
    @Test
    void aMetadataChangeWhileItBreaksIsNotTheBlockSetAgain() {
        block.whenBroken = () -> world.setBlockMetadataWithNotify(3, 70, 5, 9, 2);
        world.setBlock(3, 70, 5, block, 2, 2);
        assertEquals(List.of("broken 6 now 2", "added 2"), block.told);
        assertEquals(2, world.getBlockMetadata(3, 70, 5));
    }

    /** A redstone wire writes its power as it goes: that is the metadata of the block that took its place, which gets its own back. */
    @Test
    void theBlockThatTakesItsPlaceKeepsItsOwnMetadata() {
        block.whenBroken = () -> world.setBlockMetadataWithNotify(3, 70, 5, 9, 2);
        world.setBlock(3, 70, 5, Blocks.wool, 4, 2);
        assertEquals(List.of("broken 6 now 4"), block.told);
        assertEquals(Blocks.wool, world.getBlock(3, 70, 5));
        assertEquals(4, world.getBlockMetadata(3, 70, 5));
    }

    /** An item places its block while the game captures snapshots and does not tell the block itself. */
    @Test
    void whileSnapshotsAreCapturedItIsAddedToo() {
        level.captureBlockSnapshots = true;
        world.setBlock(3, 70, 5, block, 2, 2);
        assertEquals(List.of("broken 6 now 2", "added 2"), block.told);
    }

    /** The block is told that it goes while it still stands there: a block of several parts that looks whether it is complete finds that it is. Once. */
    @Test
    void aBlockThatGoesIsToldWhileItStillStands() {
        block.before = block.told;
        world.setBlock(3, 70, 5, block, 2, 2);
        assertEquals(List.of("goes 6 still true 6", "broken 6 now 2", "added 2"), block.told);
        block.told.clear();
        world.setBlockMetadataWithNotify(3, 70, 5, 4, 2);
        assertEquals(List.of(), block.told);
        world.setBlock(3, 70, 5, Blocks.air, 0, 2);
        assertEquals(List.of("goes 4 still true 4", "broken 4 now 0"), block.told);
    }
}

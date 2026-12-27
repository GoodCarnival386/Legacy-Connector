package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.BlockJukebox;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Circuits1710;

/** What a mod's wire, repeater, trip wire hook, slab, jukebox and mushroom inherit from 1.7.10's classes (read from its bytecode). */
class Circuits1710Test {
    private final Circuits1710.Bench bench = new Circuits1710.Bench();

    @BeforeAll
    static void boot() {
        GameForTests.entities();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private List<Integer> metas(int from, int to) {
        return java.util.stream.IntStream.rangeClosed(from, to).mapToObj(x -> bench.getBlockMetadata(x, 64, 0)).toList();
    }

    @Test
    void aWireLosesOneForEachBlock() {
        var wire = new Circuits1710.Wire();
        for (int x = 0; x < 4; x++) {
            bench.setBlock(x, 63, 0, Blocks.stone, 0, 3);
            bench.setBlock(x, 64, 0, wire, 0, 3);
        }
        bench.power.put(List.of(0, 64, 0), 15);
        wire.onNeighborBlockChange(bench, 0, 64, 0, Blocks.stone);
        assertEquals(List.of(15, 14, 13, 12), metas(0, 3));
        // the last one leads west only: out of its far end, and down
        assertEquals(12, wire.isProvidingWeakPower(bench, 3, 64, 0, 4));
        assertEquals(12, wire.isProvidingWeakPower(bench, 3, 64, 0, 1));
        assertEquals(0, wire.isProvidingWeakPower(bench, 3, 64, 0, 2));
        assertEquals(0, wire.isProvidingWeakPower(bench, 3, 64, 0, 0));
        bench.power.clear();
        wire.onNeighborBlockChange(bench, 0, 64, 0, Blocks.stone);
        assertEquals(List.of(0, 0, 0, 0), metas(0, 3));
    }

    @Test
    void aRepeaterSwitchesAfterItsDelay() {
        var repeater = new Circuits1710.Repeater();
        bench.setBlock(0, 63, 0, Blocks.stone, 0, 3);
        bench.setBlock(0, 64, 0, repeater, 0, 3);
        repeater.onNeighborBlockChange(bench, 0, 64, 0, Blocks.stone);
        assertEquals(List.of(), bench.ticks);
        bench.power.put(List.of(0, 64, 1), 7); // behind one that looks north
        repeater.onNeighborBlockChange(bench, 0, 64, 0, Blocks.stone);
        assertEquals(List.of("0,64,0 in 2 at -1"), bench.ticks);
    }

    @Test
    void aHookFindsItsCounterpart() {
        bench.setBlock(0, 64, 0, Blocks.tripwire_hook, 3, 3);
        bench.setBlock(4, 64, 0, Blocks.tripwire_hook, 1, 3);
        for (int x = 1; x < 4; x++) bench.setBlock(x, 64, 0, Blocks.tripwire, 2, 3);
        Blocks.tripwire_hook.func_150136_a(bench, 0, 64, 0, false, 3, true, -1, 0);
        assertEquals(List.of(7, 6, 6, 6, 5), metas(0, 4));
        assertEquals(List.of("random.click", "random.click"), bench.sounds);
        bench.setBlockMetadataWithNotify(2, 64, 0, 7, 3);
        Blocks.tripwire_hook.func_150136_a(bench, 0, 64, 0, false, 7, true, 2, 7);
        assertEquals(List.of(15, 6, 7, 6, 13), metas(0, 4));
        assertEquals(List.of("0,64,0 in 10 at 0"), bench.ticks);
        // cut with shears: the line falls apart without a signal
        Blocks.tripwire_hook.func_150136_a(bench, 0, 64, 0, false, 7, true, 2, 14);
        assertEquals(3, bench.getBlockMetadata(0, 64, 0));
        assertEquals(1, bench.getBlockMetadata(4, 64, 0));
    }

    @Test
    void aHalfSlabHidesOnlyTheSideAtAnotherOfItsHeight() {
        var slab = new Circuits1710.Slab();
        bench.setBlock(0, 64, 0, slab, 0, 3);
        bench.setBlock(1, 64, 0, Blocks.stone_slab, 0, 3);
        assertFalse(slab.shouldSideBeRendered(bench, 1, 64, 0, 5));
        bench.setBlock(1, 64, 0, Blocks.stone_slab, 8, 3);
        assertTrue(slab.shouldSideBeRendered(bench, 1, 64, 0, 5));
        assertTrue(slab.shouldSideBeRendered(bench, 0, 65, 0, 1));
    }

    @Test
    void aJukeboxKeepsItsDiscAndGivesItBack() {
        var jukebox = new Circuits1710.Jukebox();
        var tile = assertInstanceOf(BlockJukebox.TileEntityJukebox.class, jukebox.createNewTileEntity(bench, 0));
        bench.tile = tile;
        bench.setBlock(0, 64, 0, jukebox, 0, 3);
        assertFalse(jukebox.onBlockActivated(bench, 0, 64, 0, null, 1, 0, 0, 0));
        jukebox.func_149926_b(bench, 0, 64, 0, new ItemStack(Items.diamond));
        assertEquals(1, bench.getBlockMetadata(0, 64, 0));
        assertSame(Items.diamond, tile.func_145856_a().getItem());
        assertTrue(jukebox.onBlockActivated(bench, 0, 64, 0, null, 1, 0, 0, 0));
        assertNull(tile.func_145856_a());
        assertEquals(0, bench.getBlockMetadata(0, 64, 0));
        assertEquals(List.of("aux 1005", "record null"), bench.sounds);
        assertEquals(1, bench.spawned.size());
    }

    @Test
    void aMushroomWandersFourStepsUnlessFiveStandAround() {
        var mushroom = new Circuits1710.Mushroom();
        bench.setBlock(0, 64, 0, mushroom, 0, 3);
        mushroom.updateTick(bench, 0, 64, 0, new Circuits1710.Zero());
        assertSame(mushroom, bench.getBlock(-5, 64, -5));
        for (int x = 1; x < 5; x++) bench.setBlock(x, 64, 0, mushroom, 0, 3);
        bench.setBlock(-5, 64, -5, Blocks.air, 0, 3);
        mushroom.updateTick(bench, 0, 64, 0, new Circuits1710.Zero());
        assertSame(Blocks.air, bench.getBlock(-5, 64, -5));
    }
}

package legacyconnector.v1_7_10.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/** Old mods climb "until the block is {@code Blocks.air}" without a limit: every kind of air, in the world and above it, has to be that very block. */
class AirAboveTheWorldTest {
    /** More than any world is high. */
    private static final int STEPS = 1000;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @SuppressWarnings("unchecked")
    private static Map<net.minecraft.world.level.block.Block, Block> readers() throws ReflectiveOperationException {
        var field = BlockBridge.class.getDeclaredField("MODERN_WRAPPERS");
        field.setAccessible(true);
        return (Map<net.minecraft.world.level.block.Block, Block>) field.get(null);
    }

    /** A stand-in for a hosted mod's block is made before the vanilla blocks are: air does not read as it. */
    @Test
    void aStandInOnAirIsNotWhatAirReadsAs() throws ReflectiveOperationException {
        Block air = Blocks.air;
        var modern = net.minecraft.world.level.block.Blocks.AIR;
        Map<net.minecraft.world.level.block.Block, Block> readers = readers();
        Block before = readers.remove(modern);
        try {
            Block standIn = new Block(new VanillaInfo("airtest:not_there_yet", -1, modern));
            assertNotSame(air, standIn);
            assertSame(air, BlockBridge.legacyBlock(modern.defaultBlockState()));
            climbs();
        } finally {
            if (before == null) readers.remove(modern);
            else readers.put(modern, before);
        }
    }

    /** The same for every block of the game, whichever of the two is made first. */
    @Test
    void aStandInIsNotWhatAVanillaBlockReadsAs() throws ReflectiveOperationException {
        assertSame(Blocks.stone, BlockBridge.legacyBlock(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
        Map<net.minecraft.world.level.block.Block, Block> readers = readers();
        var taken = new java.util.TreeSet<String>();
        for (var modern : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            var state = modern.defaultBlockState();
            String name = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(modern));
            Block own = BlockBridge.legacyBlock(state);
            Block after = new Block(new VanillaInfo("airtest:after", -1, modern));
            if (BlockBridge.legacyBlock(state) != own) taken.add(name + " after");
            Block before = readers.remove(modern);
            Block first = new Block(new VanillaInfo("airtest:before", -1, modern));
            if (BlockBridge.legacyBlock(state) == first) taken.add(name + " before");
            if (before != null) readers.put(modern, before);
            assertNotSame(after, first);
        }
        assertTrue(taken.isEmpty(), taken.size() + ": " + taken);
    }

    @Test
    void everyClimbEnds() throws ReflectiveOperationException {
        climbs();
    }

    private static void climbs() throws ReflectiveOperationException {
        var region = GenRegionForTests.modernHeights();
        var rock = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        // x: the chunk being generated, one beside it, one past what the generator can write
        int[] columns = {5, 20, 40};
        for (int x : columns) for (int y = 60; y < 64; y++) region.blocks.put(new BlockPos(x, y, 5), rock);
        for (int y = 64; y < 70; y++) region.blocks.put(new BlockPos(5, y, 5), net.minecraft.world.level.block.Blocks.CAVE_AIR.defaultBlockState());
        for (int y = 320; y < 340; y++) region.blocks.put(new BlockPos(20, y, 5), net.minecraft.world.level.block.Blocks.VOID_AIR.defaultBlockState());
        World world = new World(region) {};
        for (int x : columns) {
            for (int from : new int[] {60, 64, 319, 320, 5000, Integer.MAX_VALUE - STEPS}) {
                int steps = 0;
                while (world.getBlock(x, from + steps, 5) != Blocks.air && steps < STEPS) steps++;
                assertTrue(steps <= 4, "climb at x " + x + " from " + from + " took " + steps + " steps or more");
            }
        }
    }

    @Test
    void theSameInTheOtherShim() throws ReflectiveOperationException {
        var region = GenRegionForTests.modernHeights();
        for (int y = 320; y < 340; y++) region.blocks.put(new BlockPos(5, y, 5), net.minecraft.world.level.block.Blocks.VOID_AIR.defaultBlockState());
        for (int y = 64; y < 70; y++) region.blocks.put(new BlockPos(5, y, 5), net.minecraft.world.level.block.Blocks.CAVE_AIR.defaultBlockState());
        var world = new legacyconnector.v1_12_2.net.minecraft.world.World(region) {};
        for (int y : new int[] {64, 100, 256, 320, 5000, Integer.MAX_VALUE - 1}) {
            assertSame(legacyconnector.v1_12_2.net.minecraft.init.Blocks.AIR,
                    world.getBlockState(new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(5, y, 5)).getBlock(), "y " + y);
        }
    }
}

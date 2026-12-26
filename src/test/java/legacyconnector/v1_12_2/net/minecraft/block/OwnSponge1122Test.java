package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.Cavern1122;

/** A mod's block that extends the sponge soaks up water, as 1.12.2's class did. */
class OwnSponge1122Test {
    private static final BlockPos HERE = new BlockPos(0, 64, 0);

    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static final class Sponge extends BlockSponge {}

    private static long taken(Cavern1122 world) {
        return world.states.entrySet().stream().filter(e -> !e.getKey().equals(HERE) && e.getValue().getBlock() == Blocks.AIR).count();
    }

    @Test
    void itTakesTheWaterAndIsWet() {
        var world = new Cavern1122(1, Biomes.OCEAN, Blocks.WATER.getDefaultState());
        var sponge = new Sponge();
        world.setBlockState(HERE, sponge.getDefaultState(), 3);
        sponge.onBlockAdded(world, HERE, sponge.getDefaultState());
        assertTrue(world.getBlockState(HERE).getValue(BlockSponge.WET));
        long taken = taken(world);
        assertTrue(taken > 64 && taken <= 70, "" + taken);
        sponge.neighborChanged(world.getBlockState(HERE), world, HERE, Blocks.WATER, HERE.up());
        assertEquals(taken, taken(world), "a wet one takes no more");
    }

    @Test
    void itReachesSevenBlocksFar() {
        var world = new Cavern1122(1);
        for (int x = 1; x <= 12; x++) world.setBlockState(new BlockPos(x, 64, 0), Blocks.WATER.getDefaultState(), 2);
        var sponge = new Sponge();
        world.setBlockState(HERE, sponge.getDefaultState(), 3);
        sponge.neighborChanged(sponge.getDefaultState(), world, HERE, Blocks.WATER, HERE.east());
        for (int x = 1; x <= 12; x++) assertEquals(x <= 7, world.getBlockState(new BlockPos(x, 64, 0)).getBlock() == Blocks.AIR, "" + x);
    }

    @Test
    void withoutWaterItStaysDry() {
        var world = new Cavern1122(1);
        var sponge = new Sponge();
        world.setBlockState(HERE, sponge.getDefaultState(), 3);
        sponge.onBlockAdded(world, HERE, sponge.getDefaultState());
        assertFalse(world.getBlockState(HERE).getValue(BlockSponge.WET));
    }
}

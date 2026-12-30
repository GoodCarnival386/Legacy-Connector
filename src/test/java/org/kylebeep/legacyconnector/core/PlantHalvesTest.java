package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** An old upper half says no kind of its own (metadata 8, which reads as a peony): it is the plant it stands on. */
class PlantHalvesTest {
    private static final BlockPos LOW = new BlockPos(4, 60, 4), HIGH = LOW.above();
    private final Map<BlockPos, BlockState> world = new HashMap<>();

    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static BlockState half(Block plant, DoubleBlockHalf half) {
        return plant.defaultBlockState().setValue(DoublePlantBlock.HALF, half);
    }

    private void place(BlockPos p, BlockState state) {
        world.put(p, PlantHalves.join(p, state, q -> world.getOrDefault(q, Blocks.AIR.defaultBlockState()), world::put));
    }

    @Test
    void theUpperHalfIsThePlantBelow() {
        place(LOW, half(Blocks.TALL_GRASS, DoubleBlockHalf.LOWER));
        place(HIGH, half(Blocks.PEONY, DoubleBlockHalf.UPPER));
        assertEquals(half(Blocks.TALL_GRASS, DoubleBlockHalf.UPPER), world.get(HIGH));
        assertEquals(half(Blocks.TALL_GRASS, DoubleBlockHalf.LOWER), world.get(LOW));
    }

    @Test
    void aLowerHalfSetLaterChangesTheUpperOne() {
        place(HIGH, half(Blocks.PEONY, DoubleBlockHalf.UPPER));
        place(LOW, half(Blocks.LARGE_FERN, DoubleBlockHalf.LOWER));
        assertEquals(half(Blocks.LARGE_FERN, DoubleBlockHalf.UPPER), world.get(HIGH));
        assertEquals(half(Blocks.LARGE_FERN, DoubleBlockHalf.LOWER), world.get(LOW));
    }

    @Test
    void whatHasNoPlantBesideItStays() {
        place(HIGH, half(Blocks.PEONY, DoubleBlockHalf.UPPER));
        assertEquals(half(Blocks.PEONY, DoubleBlockHalf.UPPER), world.get(HIGH));
        place(LOW, Blocks.STONE.defaultBlockState());
        assertEquals(half(Blocks.PEONY, DoubleBlockHalf.UPPER), world.get(HIGH));
        BlockPos border = new BlockPos(0, 0, 0);
        BlockState upper = half(Blocks.PEONY, DoubleBlockHalf.UPPER);
        assertEquals(upper, PlantHalves.join(border, upper, q -> null, (q, s) -> assertTrue(false, "a block outside the area was set")));
    }
}

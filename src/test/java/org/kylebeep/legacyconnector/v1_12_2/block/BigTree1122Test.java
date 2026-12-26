package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;
import testmod1122.Blossom1122;

/** A mod's big tree places its own wood and leaves, as Quark's blossom trees did. */
class BigTree1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);
    private static final legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos OLD = legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(AT);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void itGrowsOfItsOwnBlocks() throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(AT.below(), Blocks.FARMLAND.defaultBlockState())).withServer().writable();
        var tree = new Blossom1122();
        assertTrue(tree.grow(WorldBridge1122.wrap(level), OLD, 7L));
        assertTrue(tree.leaves > 20, tree.leaves + " leaves");
        int trunk = 0;
        while (level.getBlockState(AT.above(trunk)).is(Blocks.GOLD_BLOCK)) trunk++;
        assertTrue(trunk >= 4 && trunk <= 10, "a trunk of " + trunk);
        assertTrue(tree.wood >= trunk);
    }

    @Test
    void itNeedsSoilAndRoom() throws ReflectiveOperationException {
        var bare = BlocksLevel.of(Map.of(AT.below(), Blocks.STONE.defaultBlockState())).withServer().writable();
        assertFalse(new Blossom1122().grow(WorldBridge1122.wrap(bare), OLD, 7L));
        var blocks = new HashMap<BlockPos, BlockState>(Map.of(AT.below(), Blocks.FARMLAND.defaultBlockState(), AT.above(3), Blocks.STONE.defaultBlockState()));
        var low = new Blossom1122();
        assertFalse(low.grow(WorldBridge1122.wrap(BlocksLevel.of(blocks).withServer().writable()), OLD, 7L));
        assertEquals(0, low.wood);
    }
}

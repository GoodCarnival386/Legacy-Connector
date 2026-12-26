package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import testmod1122.Tinted1122;

/** What a block's callback is given and what the world answers at that place are one state, as in 1.12.2 (Colored Redstone's dust stayed dark, #284). */
class HandedState1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void theWorldAnswersWithTheStateTheCallbackWasGiven() throws Exception {
        var legacy = new Tinted1122();
        var modern = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        var state = modern.defaultBlockState().setValue(Legacy1122Block.META, 7);
        var level = BlocksLevel.of(Map.of(AT, state, AT.above(), state)).withServer();
        state.handleNeighborChanged(level, AT, Blocks.STONE, AT.below(), false);

        assertEquals(2, legacy.given.getValue(Tinted1122.TINT), "the tile entity's tint is in it");
        assertEquals(7, legacy.given.getValue(Tinted1122.POWER));
        assertSame(legacy.given, legacy.read);
        assertEquals(0, legacy.beside.getValue(Tinted1122.TINT), "that place alone");

        assertFalse(HandedState1122.any());
        assertEquals(0, WorldBridge1122.wrap(level).getBlockState(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos.mcc$of(AT)).getValue(Tinted1122.TINT),
                "and only while the callback runs");
    }
}

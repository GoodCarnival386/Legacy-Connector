package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Stairs up to 1.20.1 ticked their base block with their own state. */
class StairCalls1201Test {
    private static int ticks;
    private static int randomTicks;
    private static BlockState asked;

    public static class Grower extends Block {
        Grower() {
            super(Properties.of());
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            asked = state;
            return true;
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            asked = state;
            randomTicks++;
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            asked = state;
            ticks++;
        }
    }

    /** Asks its base for random ticks as the mixin makes a mod's stair do; unit tests run without mixins. */
    public static class PassingStairs extends StairBlock {
        PassingStairs() {
            super(Blocks.AIR.defaultBlockState(), Properties.of());
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            try {
                var base = StairBlock.class.getDeclaredField("base");
                base.setAccessible(true);
                return StairCalls1201.ticksRandomly((Block) base.get(this), state);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        ((MappedRegistry<?>) BuiltInRegistries.BLOCK).unfreeze();
    }

    @Test
    void theBaseIsAskedWithTheStairsState() {
        var base = new Grower();
        var stair = Blocks.STONE_STAIRS.defaultBlockState();
        StairCalls1201.tick(base, stair, null, BlockPos.ZERO, null);
        assertEquals(1, ticks);
        assertEquals(stair, asked);
        asked = null;
        StairCalls1201.randomTick(base, stair, null, BlockPos.ZERO, null);
        assertEquals(1, randomTicks);
        assertEquals(stair, asked);
        asked = null;
        assertTrue(StairCalls1201.ticksRandomly(base, stair));
        assertEquals(stair, asked);
        assertFalse(StairCalls1201.ticksRandomly(Blocks.STONE, stair));
    }

    @Test
    void aBaseSetLateRefreshesTheKeptAnswerOfEveryState() {
        var stair = new PassingStairs();
        var states = stair.getStateDefinition().getPossibleStates();
        states.forEach(BlockState::initCache);
        assertFalse(stair.defaultBlockState().isRandomlyTicking());
        StairBases1201.setBase(stair, new Grower().defaultBlockState());
        assertTrue(states.stream().allMatch(BlockState::isRandomlyTicking));
    }
}

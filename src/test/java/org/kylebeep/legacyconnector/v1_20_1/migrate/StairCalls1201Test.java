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

    /** Random ticks as the mixin hands them to a mod's stair ({@code StairBlock}'s methods in the game), for a mod of that version. */
    public static class TickedStairs extends StairBlock {
        final String version;
        final Block made;

        TickedStairs(String version, Block made, Properties properties) {
            super(made.defaultBlockState(), properties);
            this.version = version;
            this.made = made;
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return StairCalls1201.asksBaseAtRandom(version) ? StairCalls1201.ticksRandomly(made, state) : super.isRandomlyTicking(state);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            StairCalls1201.randomTick(version, this, made, state, level, pos, random);
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            StairCalls1201.tick(made, state, level, pos, random);
        }
    }

    /** A mod's stair with its own tick. */
    public static class OwnTick extends TickedStairs {
        int own;

        OwnTick(String version, Block made) {
            super(version, made, Properties.of());
        }

        @Override
        public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            own++;
        }
    }

    /** A mod's stair whose randomTick calls super. */
    public static class SuperRandomTick extends TickedStairs {
        int own;

        SuperRandomTick(String version, Block made) {
            super(version, made, Properties.of());
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            own++;
            super.randomTick(state, level, pos, random);
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        ((MappedRegistry<?>) BuiltInRegistries.BLOCK).unfreeze();
    }

    @Test
    void theBaseIsAskedWithTheStairsState() {
        ticks = randomTicks = 0;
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

    /** 1.14.4 and 1.15.2: StairBlock had neither isRandomlyTicking nor randomTick, so a random tick was the stair's tick, and its tick the base's. */
    @Test
    void untilA115StairItsRandomTickIsItsTick() {
        for (String version : new String[] {"1.13.2", "1.14.4", "1.15.2"}) {
            ticks = randomTicks = 0;
            var own = new OwnTick(version, new Grower());
            own.randomTick(own.defaultBlockState(), null, BlockPos.ZERO, null);
            assertEquals(1, own.own, version);
            assertEquals(0, ticks + randomTicks, version);
            var calls = new SuperRandomTick(version, new Grower());
            calls.randomTick(calls.defaultBlockState(), null, BlockPos.ZERO, null);
            assertEquals(1, calls.own, version);
            assertEquals(1, ticks, version);
            assertEquals(0, randomTicks, version);
            assertEquals(calls.defaultBlockState(), asked);
        }
    }

    /** From 1.16 on StairBlock.randomTick asked the base block, whatever the stair's own tick is. */
    @Test
    void from116AStairsRandomTickIsItsBases() {
        for (String version : new String[] {"1.16.1", "1.16.5", "1.18.2", "1.19.2", "1.20.1", ""}) {
            ticks = randomTicks = 0;
            var own = new OwnTick(version, new Grower());
            own.randomTick(own.defaultBlockState(), null, BlockPos.ZERO, null);
            assertEquals(0, own.own, version);
            assertEquals(1, randomTicks, version);
            var calls = new SuperRandomTick(version, new Grower());
            calls.randomTick(calls.defaultBlockState(), null, BlockPos.ZERO, null);
            assertEquals(1, calls.own, version);
            assertEquals(2, randomTicks, version);
            assertEquals(0, ticks, version);
        }
    }

    /** Whether a stair ticks at random was its own property until 1.15.2 and its base block's answer from 1.16 on. */
    @Test
    void whoseFlagCounts() {
        var quiet = Block.Properties.of();
        var ticking = Block.Properties.of().randomTicks();
        for (String version : new String[] {"1.13.2", "1.14.4", "1.15.2"}) {
            assertFalse(asks(new TickedStairs(version, new Grower(), quiet)), version);
            assertTrue(asks(new TickedStairs(version, Blocks.STONE, ticking)), version);
        }
        for (String version : new String[] {"1.16.1", "1.16.5", "1.20.1", ""}) {
            assertTrue(asks(new TickedStairs(version, new Grower(), quiet)), version);
            assertFalse(asks(new TickedStairs(version, Blocks.STONE, ticking)), version);
        }
    }

    private static boolean asks(TickedStairs stair) {
        return stair.isRandomlyTicking(stair.defaultBlockState());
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

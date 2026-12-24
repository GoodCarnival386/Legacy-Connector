package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacyMaterial1192;
import org.kylebeep.legacyconnector.v1_20_1.migrate.SuperCalls;

/** 1.15's questions a block answered about a state it was given: the block's override first, and Block's own fields for that override's super call. */
class Blocks1152Test {
    private static final String STATE = "(Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String AT = STATE + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;";
    private static final BlockGetter LEVEL = EmptyBlockGetter.INSTANCE;
    private static Ore ore;

    /** A block as the loader leaves a 1.15 mod's: overrides of methods 1.16 took away, their super calls marked and sent to the helpers. */
    public static class Ore extends Block {
        public Ore(BlockBehaviour.Properties properties) {
            super(properties);
        }

        private static <T> T marked(Block self, String key, java.util.function.Supplier<T> helper) {
            SuperCalls.enter(self, key, "test/Ore");
            try {
                return helper.get();
            } finally {
                SuperCalls.exit();
            }
        }

        public float getDestroySpeed(BlockState state, BlockGetter level, BlockPos pos) {
            return 2 * marked(this, "getDestroySpeed" + AT + ")F", () -> Blocks1152.getDestroySpeed(this, state, level, pos));
        }

        public int getLightEmission(BlockState state) {
            return 1 + marked(this, "getLightEmission" + STATE + ")I", () -> Blocks1152.getLightEmission(this, state));
        }

        public LegacyMaterial1192 getMaterial(BlockState state) {
            return LegacyMaterial1192.WOOD;
        }

        public boolean isSuffocating(BlockState state, BlockGetter level, BlockPos pos) {
            return !marked(this, "isSuffocating" + AT + ")Z", () -> Blocks1152.isSuffocating(this, state, level, pos));
        }

        public boolean isRedstoneConductor(BlockState state, BlockGetter level, BlockPos pos) {
            return false;
        }

        public boolean isValidSpawn(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> type) {
            return false;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        ((MappedRegistry<Block>) BuiltInRegistries.BLOCK).unfreeze();
        ore = new Ore(BlockBehaviour.Properties.of().strength(3.0F).lightLevel(s -> 4).mapColor(MapColor.GOLD));
    }

    @Test
    void aSuperCallWithAnotherBlocksStateGetsTheBlocksOwnNumbers() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertEquals(6.0F, ore.getDestroySpeed(stone, LEVEL, BlockPos.ZERO));
        assertEquals(6.0F, ore.getDestroySpeed(ore.defaultBlockState(), LEVEL, BlockPos.ZERO));
        assertEquals(5, ore.getLightEmission(stone));
        assertEquals(6.0F, Blocks1152.getDestroySpeed(ore, stone, LEVEL, BlockPos.ZERO), "asked from outside: the override");
        assertEquals(5, Blocks1152.getLightEmission(ore, stone));
        assertSame(MapColor.GOLD, Members1152.superMapColor(ore, stone, LEVEL, BlockPos.ZERO));
    }

    @Test
    void theBlocksOwnOverrideAnswers() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertSame(LegacyMaterial1192.WOOD, Blocks1152.getMaterial(ore, stone));
        assertTrue(Blocks1152.isSuffocating(Blocks.STONE, stone, LEVEL, BlockPos.ZERO));
        assertFalse(Blocks1152.isSuffocating(ore, ore.defaultBlockState(), LEVEL, BlockPos.ZERO), "the override, which turns Block's answer round");
        assertFalse(Blocks1152.isRedstoneConductor(ore, stone, LEVEL, BlockPos.ZERO));
        assertTrue(Blocks1152.isRedstoneConductor(Blocks.STONE, stone, LEVEL, BlockPos.ZERO));
        assertFalse(Blocks1152.isValidSpawn(ore, stone, LEVEL, BlockPos.ZERO, EntityType.PIG));
        assertTrue(Blocks1152.isValidSpawn(Blocks.STONE, stone, LEVEL, BlockPos.ZERO, EntityType.PIG));
    }
}

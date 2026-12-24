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

/** 1.15's questions a block answered about a state it was given: the block's override first, and Block's own fields for that override's super call. */
class Blocks1152Test {
    private static final BlockGetter LEVEL = EmptyBlockGetter.INSTANCE;
    private static Ore ore;

    /** A block as the loader leaves a 1.15 mod's: overrides of methods 1.16 took away, their super calls sent to the helpers for those. */
    public static class Ore extends Block {
        public Ore(BlockBehaviour.Properties properties) {
            super(properties);
        }

        public float getDestroySpeed(BlockState state, BlockGetter level, BlockPos pos) {
            return 2 * Blocks1152.superDestroySpeed(this, state, level, pos);
        }

        public int getLightEmission(BlockState state) {
            return 1 + Blocks1152.superLightEmission(this, state);
        }

        public LegacyMaterial1192 getMaterial(BlockState state) {
            return LegacyMaterial1192.WOOD;
        }

        public boolean isSuffocating(BlockState state, BlockGetter level, BlockPos pos) {
            return !Blocks1152.superSuffocating(this, state, level, pos);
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

    /** The furnace pattern of 1.15: the number copied from a furnace, which is dark by default in 1.21.1, given for the lit state only. */
    public static class Oven extends net.minecraft.world.level.block.RedstoneTorchBlock {
        public Oven(BlockBehaviour.Properties properties) {
            super(properties);
        }

        public int getLightEmission(BlockState state) {
            return state.getValue(LIT) ? Blocks1152.superLightEmission(this, state) : 0;
        }
    }

    @Test
    void theLightNumberIsTheBlocksNotAStates() {
        Oven oven = new Oven(BlockBehaviour.Properties.ofLegacyCopy(Blocks.FURNACE));
        Blocks1152.overrides(oven);
        assertEquals(13, oven.defaultBlockState().setValue(Oven.LIT, true).lightEmission);
        assertEquals(0, oven.defaultBlockState().setValue(Oven.LIT, false).lightEmission);
        assertEquals(13, Blocks1152.blockLight(oven), "the field, whatever the override made of the states");
        assertEquals(13, Blocks1152.getLightEmission(Blocks.FURNACE, Blocks.STONE.defaultBlockState()));
    }

    @Test
    void theStatesTakeTheMaterialTheOverrideAnswers() {
        var set = new java.util.HashMap<BlockState, LegacyMaterial1192>();
        Blocks1152.materials(ore, set::put);
        assertEquals(java.util.Map.of(ore.defaultBlockState(), LegacyMaterial1192.WOOD), set);
        set.clear();
        Blocks1152.materials(Blocks.STONE, set::put);
        assertTrue(set.isEmpty());
    }
}

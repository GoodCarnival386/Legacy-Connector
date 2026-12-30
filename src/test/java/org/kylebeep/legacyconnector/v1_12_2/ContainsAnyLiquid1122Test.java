package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.NumberTablesReset;
import org.kylebeep.legacyconnector.v1_12_2.bridge.StatesBridge1122;

/** Whether there is liquid in a box: every block the box reaches into is asked, first by its own answer, then by its material. */
@ExtendWith(NumberTablesReset.class)
class ContainsAnyLiquid1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Pool extends World {
        final Map<net.minecraft.core.BlockPos, BlockState> blocks = new HashMap<>();

        Pool() {
            super((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class},
                    (proxy, method, args) -> method.getReturnType() == boolean.class ? Boolean.FALSE
                            : method.getReturnType() == int.class ? Integer.valueOf(0) : null));
        }

        @Override
        public BlockState mcc$state(net.minecraft.core.BlockPos pos) {
            return blocks.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        void put(int x, int y, int z, BlockState state) {
            blocks.put(new net.minecraft.core.BlockPos(x, y, z), state);
        }
    }

    private static final AxisAlignedBB BOX = new AxisAlignedBB(0.25, 64.0, 0.25, 0.75, 65.0, 0.75);

    @Test
    void waterCountsAndStoneDoesNot() {
        Pool world = new Pool();
        assertFalse(world.containsAnyLiquid(BOX), "air");
        world.put(0, 64, 0, Blocks.STONE.defaultBlockState());
        assertFalse(world.containsAnyLiquid(BOX), "stone");
        world.put(0, 64, 0, Blocks.WATER.defaultBlockState());
        assertTrue(world.containsAnyLiquid(BOX), "water");
        world.put(0, 64, 0, Blocks.LAVA.defaultBlockState());
        assertTrue(world.containsAnyLiquid(BOX), "lava");
    }

    @Test
    void onlyTheBlocksTheBoxReachesInto() {
        Pool world = new Pool();
        world.put(1, 64, 0, Blocks.WATER.defaultBlockState());
        assertFalse(world.containsAnyLiquid(new AxisAlignedBB(0.0, 64.0, 0.0, 1.0, 65.0, 1.0)), "the box ends where the water's block starts");
        assertTrue(world.containsAnyLiquid(new AxisAlignedBB(0.0, 64.0, 0.0, 1.001, 65.0, 1.0)));
    }

    /** A mod's block that answers for itself and remembers what it was asked. */
    private static final class Own extends Block {
        final Boolean answer;
        World askedWorld;
        BlockPos askedAt;
        AxisAlignedBB askedBox;

        Own(Material material, Boolean answer) {
            super(material);
            this.answer = answer;
        }

        @Override
        public Boolean isAABBInsideLiquid(World world, BlockPos pos, AxisAlignedBB box) {
            askedWorld = world;
            askedAt = pos.toImmutable();
            askedBox = box;
            return answer;
        }
    }

    /** Runs the check while the game's block {@code held} reads as the mod's block. */
    @SuppressWarnings("unchecked")
    private static boolean liquidWith(Pool world, Own block) throws Exception {
        var field = StatesBridge1122.class.getDeclaredField("TO_LEGACY");
        field.setAccessible(true);
        var known = (Map<BlockState, Object>) field.get(null);
        BlockState held = Blocks.SPONGE.defaultBlockState();
        Object before = known.get(held);
        IBlockState own = block.getDefaultState();
        known.put(held, own);
        try {
            world.put(0, 64, 0, held);
            return world.containsAnyLiquid(BOX);
        } finally {
            if (before == null) known.remove(held);
            else known.put(held, before);
        }
    }

    @Test
    void aBlockThatAnswersDecidesItself() throws Exception {
        Pool world = new Pool();
        Own wet = new Own(Material.ROCK, true);
        assertTrue(liquidWith(world, wet), "rock that says there is liquid");
        assertSame(world, wet.askedWorld);
        assertSame(BOX, wet.askedBox);
        assertTrue(new BlockPos(0, 64, 0).equals(wet.askedAt));
        assertFalse(liquidWith(world, new Own(Material.WATER, false)), "a liquid block that says there is none");
        assertTrue(liquidWith(world, new Own(Material.WATER, null)), "no answer: the material");
        assertFalse(liquidWith(world, new Own(Material.ROCK, null)));
    }
}

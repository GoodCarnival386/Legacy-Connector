package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;

/** A 1.12.2 block with {@code useNeighborBrightness} is as bright as the brightest place above or beside it (World.getLightFromNeighborsFor). */
class NeighborLight1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, -5);

    /** As a mod's thin gauge: no light passes it, and the constructor asks for the neighbours' brightness. */
    private static final class Gauge extends Block {
        Gauge(boolean asks) {
            super(Material.ROCK);
            useNeighborBrightness = asks;
        }
    }

    /** Answers by its state. */
    private static final class ByState extends Block {
        ByState() {
            super(Material.ROCK);
        }

        @Override
        public boolean getUseNeighborBrightness(IBlockState state) {
            return state == getDefaultState();
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        legacyconnector.v1_12_2.net.minecraft.init.Blocks.STONE.getDefaultState();
        if (BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static BlockState hosted(Block legacy) {
        var modern = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        return modern.defaultBlockState().setValue(Legacy1122Block.META, 0);
    }

    /** A view whose light is known at some places and 0 elsewhere. */
    private static BlockAndTintGetter lit(Map<BlockPos, Integer> sky, Map<BlockPos, Integer> block) {
        return (BlockAndTintGetter) java.lang.reflect.Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(), new Class<?>[] {BlockAndTintGetter.class},
                (proxy, method, args) -> {
                    if (!method.getName().equals("getBrightness")) throw new UnsupportedOperationException(method.getName());
                    return (args[0] == LightLayer.SKY ? sky : block).getOrDefault(args[1], 0);
                });
    }

    @Test
    void theBlockItselfIsDarkButItsNeighboursAreNot() {
        var state = hosted(new Gauge(true));
        assertTrue(NeighborLight1122.asks(state));
        var view = lit(Map.of(AT.above(), 15, AT.north(), 13), Map.of(AT.west(), 7, AT.south(), 4));
        assertEquals(15 << 20 | 7 << 4, NeighborLight1122.packed(view, 0, AT, false));
        assertEquals(15 << 20 | 11 << 4, NeighborLight1122.packed(view, 11, AT, false), "the light it gives itself counts");
    }

    @Test
    void theFiveSidesCountAndThePlaceBelowOnlyWhileAChunkIsBuilt() {
        for (BlockPos beside : new BlockPos[] {AT.above(), AT.east(), AT.west(), AT.south(), AT.north()}) {
            assertEquals(9 << 20 | 9 << 4, NeighborLight1122.packed(lit(Map.of(beside, 9), Map.of(beside, 9)), 0, AT, false), beside.toString());
        }
        var under = lit(Map.of(AT.below(), 9), Map.of(AT.below(), 8));
        assertEquals(0, NeighborLight1122.packed(under, 0, AT, false));
        assertEquals(9 << 20 | 8 << 4, NeighborLight1122.packed(under, 0, AT, true));
    }

    @Test
    void otherBlocksKeepTheGamesLight() {
        assertFalse(NeighborLight1122.asks(hosted(new Gauge(false))));
        assertFalse(NeighborLight1122.asks(Blocks.STONE_SLAB.defaultBlockState()));
    }

    @Test
    void aBlockMayAnswerByState() {
        assertTrue(NeighborLight1122.asks(hosted(new ByState())));
    }
}

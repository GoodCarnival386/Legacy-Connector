package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStairs;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockCore;
import testmod1122.PlainKinds1122;
import testmod1122.Stairs1122;

/** Stairs of a mod leave to the block they are made of what 1.12.2's BlockStairs left to it (read from its bytecode). */
class Stairs1122Test {
    private static final BlockPos POS = new BlockPos(0, 64, 0);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theModelBlockIsAsked() throws Exception {
        var model = new Stairs1122.Noting();
        var stairs = new Stairs1122.Steps(model.getDefaultState());
        var state = stairs.getDefaultState();
        World world = Allocated.of(PlainKinds1122.Notes.class).reset();
        stairs.onBlockAdded(world, POS, state);
        stairs.onEntityWalk(world, POS, null);
        stairs.updateTick(world, POS, state, new Random(1));
        stairs.randomDisplayTick(state, world, POS, new Random(1));
        assertTrue(stairs.onBlockActivated(world, POS, state, null, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F));
        stairs.breakBlock(world, POS, state);
        assertEquals(List.of("neighbour", "added true", "walk", "tick", "show", "used down true", "broken true"), model.asked);
        assertEquals(7, stairs.tickRate(world));
        assertEquals(BlockRenderLayer.TRANSLUCENT, stairs.getRenderLayer());
    }

    @Test
    void theHostHandsTheHooksOn() {
        var stairs = new Stairs1122.Steps(new Stairs1122.Noting().getDefaultState());
        assertTrue(Legacy1122BlockCore.overrides(stairs, "onEntityWalk", World.class, BlockPos.class, Entity.class));
    }

    @Test
    void theOutlineIsAWholeBlockAndOnlyUpsideDownOnesHaveATop() throws Exception {
        var stairs = new Stairs1122.Steps(Blocks.STONE.getDefaultState());
        var state = stairs.getDefaultState();
        World world = Allocated.of(PlainKinds1122.Notes.class).reset();
        var box = stairs.getSelectedBoundingBox(state, world, POS);
        assertEquals(64.0D, box.minY);
        assertEquals(65.0D, box.maxY);
        assertFalse(stairs.isTopSolid(state));
        assertTrue(stairs.isTopSolid(state.withProperty(BlockStairs.HALF, BlockStairs.EnumHalf.TOP)));
    }

    @Test
    void theGamesOwnStairsKeepTheirOwnAnswers() throws Exception {
        World world = Allocated.of(PlainKinds1122.Notes.class).reset();
        assertEquals(3.0F, Blocks.OAK_STAIRS.getExplosionResistance((Entity) null), 1.0E-4F);
        assertEquals(legacyconnector.v1_12_2.net.minecraft.block.material.MapColor.WOOD, Blocks.OAK_STAIRS.getMapColor(Blocks.OAK_STAIRS.getDefaultState(), world, POS));
    }
}

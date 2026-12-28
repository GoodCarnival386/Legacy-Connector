package org.kylebeep.legacyconnector.v1_12_2.block;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFire;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's fire table: the game's fire has its own blocks in it, a mod's fire a table of its own. */
class FireOdds1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    static class MyFire extends BlockFire {}

    private static void odds(Block block, int encouragement, int flammability) {
        assertEquals(encouragement, Blocks.FIRE.getEncouragement(block), block + " encouragement");
        assertEquals(flammability, Blocks.FIRE.getFlammability(block), block + " flammability");
    }

    private static int modern(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState().getFlammability(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.UP);
    }

    @Test
    void theGamesFireKnowsItsBlocks() {
        odds(Blocks.PLANKS, 5, 20);
        odds(Blocks.DARK_OAK_STAIRS, 5, 20);
        odds(Blocks.LOG2, 5, 5);
        odds(Blocks.LEAVES, 30, 60);
        odds(Blocks.BOOKSHELF, 30, 20);
        odds(Blocks.TNT, 15, 100);
        odds(Blocks.DEADBUSH, 60, 100);
        odds(Blocks.WOOL, 30, 60);
        odds(Blocks.CARPET, 60, 20);
        odds(Blocks.STONE, 0, 0);
    }

    @Test
    void aModsOddsHoldForEveryKindOfABlock() {
        try {
            Blocks.FIRE.setFireInfo(Blocks.COAL_BLOCK, 0, 0);
            odds(Blocks.COAL_BLOCK, 0, 0);
            assertEquals(0, modern(net.minecraft.world.level.block.Blocks.COAL_BLOCK));
            Blocks.FIRE.setFireInfo(Blocks.WOOL, 1, 2);
            assertEquals(2, modern(net.minecraft.world.level.block.Blocks.WHITE_WOOL));
            assertEquals(2, modern(net.minecraft.world.level.block.Blocks.RED_WOOL));
        } finally {
            Blocks.FIRE.setFireInfo(Blocks.COAL_BLOCK, 5, 5);
            Blocks.FIRE.setFireInfo(Blocks.WOOL, 30, 60);
        }
    }

    static class Early extends Block {
        Early() {
            super(legacyconnector.v1_12_2.net.minecraft.block.material.Material.WOOD);
            Blocks.FIRE.setFireInfo(this, 5, 20);
        }
    }

    @Test
    void oddsGivenBeforeTheBlockIsRegisteredReachTheGame() {
        var modern = net.minecraft.world.level.block.Blocks.SPONGE;
        var early = new Early();
        odds(early, 5, 20);
        assertEquals(0, modern(modern));
        try {
            early.mcc$modern = modern;
            BlockFire.mcc$registered(early, null);
            assertEquals(20, modern(modern));
            var replacement = new Block(legacyconnector.v1_12_2.net.minecraft.block.material.Material.WOOD);
            replacement.mcc$modern = modern;
            BlockFire.mcc$registered(replacement, early);
            assertEquals(0, modern(modern), "the odds were the replaced block's");
        } finally {
            ((net.minecraft.world.level.block.FireBlock) net.minecraft.world.level.block.Blocks.FIRE).setFlammable(modern, 0, 0);
        }
    }

    @Test
    void aModsFireHasATableOfItsOwn() {
        var mine = new MyFire();
        assertEquals(0, mine.getFlammability(Blocks.PLANKS));
        mine.setFireInfo(Blocks.STONE, 7, 8);
        assertEquals(8, mine.getFlammability(Blocks.STONE));
        odds(Blocks.STONE, 0, 0);
        assertEquals(0, modern(net.minecraft.world.level.block.Blocks.STONE));
    }
}

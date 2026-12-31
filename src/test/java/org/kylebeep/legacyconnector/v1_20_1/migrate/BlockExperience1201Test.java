package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** Forge asked a block for its experience before a player's break, and gave it in {@code spawnAfterBreak} for every other. */
class BlockExperience1201Test {
    private static final BlockPos AT = new BlockPos(1, 2, 3);

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void theAnswerFromBeforeTheBreakHoldsWhileItLasts() throws Exception {
        var level = Allocated.of(net.minecraft.server.level.ServerLevel.class);
        Block block = Blocks.STONE;
        boolean done = BlockExperience1201.asked(level, AT, block, 7, () -> {
            assertEquals(7, BlockExperience1201.asked(level, new BlockPos(1, 2, 3), block));
            assertNull(BlockExperience1201.asked(level, AT.above(), block), "another block");
            assertNull(BlockExperience1201.asked(level, AT, Blocks.DIRT), "the block that stands there afterwards");
            // a listener breaks another block meanwhile
            BlockExperience1201.asked(level, AT.above(), block, 3, () -> {
                assertEquals(3, BlockExperience1201.asked(level, AT.above(), block));
                return true;
            });
            assertEquals(7, BlockExperience1201.asked(level, AT, block));
            return true;
        });
        assertTrue(done);
        assertNull(BlockExperience1201.asked(level, AT, block));
    }

    @Test
    void whatIsAmongTheDrops() {
        assertEquals(7, BlockExperience1201.ofDrops(true, 7, () -> 1, () -> 2), "a player's break: the earlier answer");
        assertEquals(1, BlockExperience1201.ofDrops(true, null, () -> 1, () -> 2), "somebody gives a player's drops without a break");
        assertEquals(2, BlockExperience1201.ofDrops(false, null, () -> 1, () -> 2), "nobody mined it: what the game's class gave");
    }

    @Test
    void theGamesExperienceIsGivenOnlyWhenTheModAsksForIt() {
        assertFalse(BlockExperience1201.giving(() -> {}));
        assertTrue(BlockExperience1201.giving(() -> assertTrue(BlockExperience1201.above(true))));
        assertFalse(BlockExperience1201.giving(() -> assertFalse(BlockExperience1201.above(false))));
        assertTrue(BlockExperience1201.above(true), "outside a break only the flag");
    }

    /** The game's own blocks are asked as NeoForge asks them. */
    @Test
    void aBlockOfTheGameIsLeftAlone() {
        assertEquals(5, BlockExperience1201.ofDrops(Blocks.STONE.defaultBlockState(), null, AT, null, null, ItemStack.EMPTY, () -> 5));
        assertFalse(BlockExperience1201.gives(Blocks.DIAMOND_ORE.defaultBlockState(), null));
    }
}

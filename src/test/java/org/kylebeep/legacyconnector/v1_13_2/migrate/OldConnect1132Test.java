package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.13.2 block's canBeConnectedTo joins a fence, wall or pane to it, from either side of the question. */
class OldConnect1132Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        ((net.minecraft.core.MappedRegistry<Block>) net.minecraft.core.registries.BuiltInRegistries.BLOCK).unfreeze();
    }

    /** Says yes on its north side only. */
    static class Post extends Block implements OldConnect1132 {
        Post() {
            super(BlockBehaviour.Properties.of());
        }

        @Override
        public boolean canBeConnectedTo(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
            return side == Direction.NORTH;
        }
    }

    @Test
    void eitherBlockMaySayYes() {
        Post post = new Post();
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertTrue(OldConnect1132.connects(Blocks.OAK_FENCE, post.defaultBlockState(), null, BlockPos.ZERO, Direction.NORTH), "the neighbour says yes");
        assertFalse(OldConnect1132.connects(Blocks.OAK_FENCE, post.defaultBlockState(), null, BlockPos.ZERO, Direction.EAST));
        // the post itself is asked about its own side, opposite to the neighbour's face
        assertTrue(OldConnect1132.connects(post, stone, null, BlockPos.ZERO, Direction.SOUTH));
        assertFalse(OldConnect1132.connects(Blocks.OAK_FENCE, stone, null, BlockPos.ZERO, Direction.NORTH));
    }
}

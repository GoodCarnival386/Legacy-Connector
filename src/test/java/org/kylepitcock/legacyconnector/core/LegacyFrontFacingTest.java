package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Expected values: {@code onBlockAdded} of BlockFurnace, BlockDispenser and BlockChest in the bytecode of 1.7.10 and 1.12.2. */
class LegacyFrontFacingTest {
    @BeforeAll
    static void bootstrap() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static Direction walls(Direction... solid) {
        return LegacyFrontFacing.fromWalls(Set.of(solid)::contains);
    }

    @Test
    void oldFrontsPointAwayFromTheWall() {
        assertEquals(Direction.SOUTH, walls());
        assertEquals(Direction.SOUTH, walls(Direction.NORTH));
        assertEquals(Direction.NORTH, walls(Direction.SOUTH));
        assertEquals(Direction.EAST, walls(Direction.WEST));
        assertEquals(Direction.WEST, walls(Direction.EAST));
        assertEquals(Direction.EAST, walls(Direction.SOUTH, Direction.WEST), "a corner: the west and east sides are checked last");
        assertEquals(Direction.NORTH, walls(Direction.SOUTH, Direction.WEST, Direction.EAST));
        assertEquals(Direction.SOUTH, walls(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST));
    }

    @Test
    void theWrittenFacingIsOverwrittenUpTo1710() {
        BlockState furnace = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        assertEquals(Direction.SOUTH, LegacyFrontFacing.ignoringWritten(furnace, d -> false).getValue(BlockStateProperties.HORIZONTAL_FACING));
        BlockState up = Blocks.DISPENSER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP).setValue(BlockStateProperties.TRIGGERED, true);
        BlockState dispenser = LegacyFrontFacing.ignoringWritten(up, d -> d == Direction.EAST);
        assertEquals(Direction.WEST, dispenser.getValue(BlockStateProperties.FACING));
        assertEquals(false, dispenser.getValue(BlockStateProperties.TRIGGERED));
        BlockState chest = Blocks.CHEST.defaultBlockState();
        assertEquals(Direction.EAST, LegacyFrontFacing.ignoringWritten(chest, d -> d == Direction.WEST).getValue(BlockStateProperties.HORIZONTAL_FACING));
        BlockState half = chest.setValue(BlockStateProperties.CHEST_TYPE, ChestType.LEFT);
        assertSame(half, LegacyFrontFacing.ignoringWritten(half, d -> d == Direction.WEST), "a half of a pair keeps its place");
        BlockState other = Blocks.ENDER_CHEST.defaultBlockState();
        assertSame(other, LegacyFrontFacing.ignoringWritten(other, d -> d == Direction.WEST));
    }

    @Test
    void theWrittenFacingStaysSince18UnlessItPointsIntoAWall() {
        BlockState furnace = Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        assertSame(furnace, LegacyFrontFacing.keepingWritten(furnace, d -> d == Direction.NORTH));
        assertEquals(Direction.EAST, LegacyFrontFacing.keepingWritten(furnace, d -> d == Direction.WEST).getValue(BlockStateProperties.HORIZONTAL_FACING));
        assertSame(furnace, LegacyFrontFacing.keepingWritten(furnace, d -> true));
        BlockState down = Blocks.DROPPER.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN);
        assertSame(down, LegacyFrontFacing.keepingWritten(down, d -> true));
        BlockState chest = Blocks.CHEST.defaultBlockState();
        assertSame(chest, LegacyFrontFacing.keepingWritten(chest, d -> d == Direction.NORTH));
    }
}

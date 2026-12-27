package legacyconnector.v1_12_2.net.minecraft.world.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStairs;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122;

/** A mod's building faces any of four ways, and its stairs and doors turn with it (#794: the roofs of a Norse village had stairs along the ridge). */
class TurnedPiece1122Test {
    private static final class House extends StructureComponent {
        House(EnumFacing way) {
            boundingBox = new StructureBoundingBox(0, 60, 0, 15, 80, 15);
            setCoordBaseMode(way);
        }

        @Override
        public boolean addComponentParts(World world, Random random, StructureBoundingBox box) {
            setBlockState(world, Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.EAST), 2, 1, 3, box);
            setBlockState(world, Blocks.SPRUCE_STAIRS.getDefaultState().withProperty(BlockStairs.FACING, EnumFacing.NORTH), 4, 1, 3, box);
            generateDoor(world, box, random, 6, 1, 3, EnumFacing.NORTH, Blocks.OAK_DOOR);
            return true;
        }

        BlockPos at(int x, int z) {
            return new BlockPos(getXWithOffset(x, z), getYWithOffset(1), getZWithOffset(x, z));
        }

        @Override
        protected void writeStructureToNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag) {}

        @Override
        protected void readStructureFromNBT(legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound tag,
                legacyconnector.v1_12_2.net.minecraft.world.gen.structure.template.TemplateManager templates) {}
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        Blocks.STONE.getDefaultState();
    }

    private static void turns(EnumFacing way, Mirror mirror, Rotation rotation) throws ReflectiveOperationException {
        var level = BlocksLevel.of(new HashMap<BlockPos, BlockState>()).withServer().writable();
        var house = new House(way);
        house.addComponentParts(WorldBridge1122.wrap(level), new Random(1), house.getBoundingBox());
        var stairs = net.minecraft.world.level.block.Blocks.SPRUCE_STAIRS.defaultBlockState();
        for (int i = 0; i < 2; i++) {
            Direction facing = i == 0 ? Direction.EAST : Direction.NORTH;
            assertEquals(stairs.setValue(StairBlock.FACING, facing).mirror(mirror).rotate(rotation).getValue(StairBlock.FACING),
                    level.getBlockState(house.at(2 + 2 * i, 3)).getValue(StairBlock.FACING), way + ", stairs " + facing);
        }
        var door = net.minecraft.world.level.block.Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).mirror(mirror).rotate(rotation);
        var placed = level.getBlockState(house.at(6, 3));
        assertEquals(door.getValue(DoorBlock.FACING), placed.getValue(DoorBlock.FACING), way + ", door");
        assertEquals(door.getValue(DoorBlock.HINGE), placed.getValue(DoorBlock.HINGE), way + ", hinge");
    }

    @Test
    void theBlocksOfAPieceTurnWithIt() throws ReflectiveOperationException {
        turns(EnumFacing.NORTH, Mirror.NONE, Rotation.NONE);
        turns(EnumFacing.EAST, Mirror.NONE, Rotation.CLOCKWISE_90);
        turns(EnumFacing.SOUTH, Mirror.LEFT_RIGHT, Rotation.NONE);
        turns(EnumFacing.WEST, Mirror.LEFT_RIGHT, Rotation.CLOCKWISE_90);
    }
}

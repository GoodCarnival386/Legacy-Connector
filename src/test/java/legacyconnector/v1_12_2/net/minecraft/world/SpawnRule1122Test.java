package legacyconnector.v1_12_2.net.minecraft.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving.SpawnPlacementType;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's own rule for a place to spawn at, which the block below has a say in. */
class SpawnRule1122Test {
    private static final BlockPos AT = new BlockPos(3, 64, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A block below the place, one at it, one above. */
    private static final class Column extends World {
        final IBlockState below, here, above;

        Column(Block below, Block here, Block above) {
            super((LevelAccessor) null);
            this.below = below.getDefaultState();
            this.here = here.getDefaultState();
            this.above = above.getDefaultState();
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return pos.getY() < 64 ? below : pos.getY() == 64 ? here : above;
        }
    }

    private static boolean ground(Block below, Block here, Block above) {
        return WorldEntitySpawner.canCreatureTypeSpawnBody(SpawnPlacementType.ON_GROUND, new Column(below, here, above), AT);
    }

    private static final class Ward extends Block {
        final boolean answer;
        final List<Object> asked = new ArrayList<>();

        Ward(boolean answer) {
            super(answer ? Material.PLANTS : Material.ROCK);
            this.answer = answer;
        }

        @Override
        public boolean canCreatureSpawn(IBlockState state, IBlockAccess world, BlockPos pos, SpawnPlacementType type) {
            asked.add(List.of(pos, type));
            return answer;
        }
    }

    @Test
    void theBlockBelowIsAsked() {
        var no = new Ward(false);
        assertFalse(ground(no, Blocks.AIR, Blocks.AIR));
        assertEquals(List.of(List.of(AT.down(), SpawnPlacementType.ON_GROUND)), no.asked);
        assertTrue(ground(new Ward(true), Blocks.AIR, Blocks.AIR));
        assertTrue(ground(Blocks.STONE, Blocks.AIR, Blocks.AIR));
        assertFalse(ground(Blocks.BEDROCK, Blocks.AIR, Blocks.AIR));
        assertFalse(ground(Blocks.AIR, Blocks.AIR, Blocks.AIR));
    }

    @Test
    void theBodyNeedsRoom() {
        assertFalse(ground(Blocks.STONE, Blocks.STONE, Blocks.AIR));
        assertFalse(ground(Blocks.STONE, Blocks.AIR, Blocks.STONE));
        assertFalse(ground(Blocks.STONE, Blocks.WATER, Blocks.AIR));
        assertFalse(ground(Blocks.STONE, Blocks.RAIL, Blocks.AIR));
        assertFalse(ground(Blocks.STONE, Blocks.REDSTONE_BLOCK, Blocks.AIR));
        assertTrue(ground(Blocks.STONE, Blocks.TALLGRASS, Blocks.AIR));
    }

    @Test
    void inWaterNeedsTwoDeep() {
        assertTrue(WorldEntitySpawner.canCreatureTypeSpawnBody(SpawnPlacementType.IN_WATER, new Column(Blocks.WATER, Blocks.WATER, Blocks.AIR), AT));
        assertFalse(WorldEntitySpawner.canCreatureTypeSpawnBody(SpawnPlacementType.IN_WATER, new Column(Blocks.STONE, Blocks.WATER, Blocks.AIR), AT));
        assertFalse(WorldEntitySpawner.canCreatureTypeSpawnBody(SpawnPlacementType.IN_WATER, new Column(Blocks.WATER, Blocks.WATER, Blocks.STONE), AT));
    }
}

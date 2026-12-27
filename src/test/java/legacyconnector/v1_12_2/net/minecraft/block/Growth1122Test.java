package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** How 1.12.2's plants of a mod grow: a stem by the ground around it, grass as the game's grass. */
class Growth1122Test {
    private static final BlockPos AT = new BlockPos(3, 64, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Field extends World {
        final Map<BlockPos, IBlockState> blocks = new HashMap<>();
        final IBlockState ground;

        Field(Block ground) {
            super((LevelAccessor) null);
            this.ground = ground.getDefaultState();
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos, pos.getY() < 64 ? ground : Blocks.AIR.getDefaultState());
        }

        @Override
        public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            blocks.put(pos, state);
            return true;
        }

        @Override
        public boolean isAreaLoaded(BlockPos center, int radius) {
            return true;
        }

        @Override
        public boolean isBlockLoaded(BlockPos pos) {
            return true;
        }

        @Override
        public int getLightFromNeighbors(BlockPos pos) {
            return 15;
        }
    }

    /** Says yes to every chance and keeps the numbers asked. */
    private static final class Asked extends Random {
        final List<Integer> bounds = new ArrayList<>();

        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            return 0;
        }
    }

    private static final class Stem extends BlockStem {
        Stem() {
            super(Blocks.PUMPKIN);
        }

        @Override
        public boolean canBlockStay(World world, BlockPos pos, IBlockState state) {
            return true;
        }
    }

    @Test
    void aStemGrowsByTheGroundAroundIt() {
        var bare = new Field(Blocks.STONE);
        var stem = new Stem();
        var chance = new Asked();
        stem.updateTick(bare, AT, stem.getDefaultState(), chance);
        assertEquals(List.of(26), chance.bounds, "no farmland anywhere: 25 / 1 + 1");
        assertEquals(1, (int) bare.getBlockState(AT).getValue(BlockStem.AGE));

        var farm = new Field(Blocks.FARMLAND);
        chance = new Asked();
        stem.updateTick(farm, AT, stem.getDefaultState(), chance);
        assertEquals(List.of(7), chance.bounds, "dry farmland all round: 1 + 1 + 8 / 4 = 4, and 25 / 4 + 1");
    }

    @Test
    void aModsGrassSpreadsTheGamesGrass() {
        var dirt = new Field(Blocks.DIRT);
        var grass = new BlockGrass() { };
        dirt.blocks.put(AT, grass.getDefaultState());
        // the first try goes to (-1, -3, -1) of the block
        grass.updateTick(dirt, AT.up(3), grass.getDefaultState(), new Asked());
        assertEquals(Blocks.AIR, dirt.getBlockState(AT.add(-1, 0, -1)).getBlock());
        grass.updateTick(dirt, AT.up(2), grass.getDefaultState(), new Asked());
        assertEquals(Blocks.GRASS, dirt.getBlockState(AT.add(-1, -1, -1)).getBlock());
    }
}

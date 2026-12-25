package legacyconnector.v1_12_2.net.minecraft.world.gen.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** What 1.12.2's generators test themselves and the modern features leave to their placement: soil under a tree, snow under an ice path. */
class PlacementTests1122Test {
    private static final BlockPos AT = new BlockPos(3, 11, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** One block up to y 10, another above it. */
    private static class Ground extends World {
        final IBlockState ground, above;
        final Map<BlockPos, IBlockState> set = new HashMap<>();

        Ground(IBlockState ground, IBlockState above) {
            super((LevelAccessor) null);
            this.ground = ground;
            this.above = above;
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            IBlockState s = set.get(pos);
            return s != null ? s : pos.getY() <= 10 ? ground : above;
        }

        @Override
        public boolean isAirBlock(BlockPos pos) {
            return getBlockState(pos) == Blocks.AIR.getDefaultState();
        }

        @Override
        public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            set.put(pos, state);
            return true;
        }
    }

    @Test
    void everyTreeAsksTheBlockUnderIt() {
        List<BlockPos> asked = new ArrayList<>();
        List<WorldGenAbstractTree> trees = List.of(
                new WorldGenBigTree(false) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenBirchTree(false, false) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenBirchTree(false, true) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenCanopyTree(false) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenMegaJungle(false, 10, 20, null, null) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenMegaPineTree(false, true) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenSavannaTree(false) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenSwamp() { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenTaiga1() { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } },
                new WorldGenTaiga2(false) { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } });
        World w = new Ground(Blocks.LEAVES.getDefaultState(), Blocks.AIR.getDefaultState());
        for (WorldGenAbstractTree tree : trees) {
            asked.clear();
            assertFalse(tree.generate(w, new Random(1L), AT));
            assertEquals(List.of(AT.down()), asked, tree.getClass().getSuperclass().getSimpleName());
        }
    }

    @Test
    void theBigOakTakesOneLongOfTheModsRandom() {
        Random rand = new Random(7L), original = new Random(7L);
        assertFalse(new WorldGenBigTree(false).generate(new Ground(Blocks.LEAVES.getDefaultState(), Blocks.AIR.getDefaultState()), rand, AT));
        original.nextLong();
        assertEquals(original.nextInt(), rand.nextInt());
    }

    @Test
    void theSwampOakStandsOnTheBedOfTheWater() {
        List<BlockPos> asked = new ArrayList<>();
        var tree = new WorldGenSwamp() { @Override public boolean mcc$canSustain(World w, BlockPos p) { asked.add(p); return false; } };
        tree.generate(new Ground(Blocks.DIRT.getDefaultState(), Blocks.WATER.getDefaultState()), new Random(1L), AT.up(3));
        assertEquals(List.of(AT.down()), asked);
    }

    @Test
    void anIcePathLiesOnSnowOnly() {
        Ground dirt = new Ground(Blocks.DIRT.getDefaultState(), Blocks.AIR.getDefaultState());
        Random rand = new Random(3L);
        assertFalse(new WorldGenIcePath(4).generate(dirt, rand, AT.up(4)));
        assertTrue(dirt.set.isEmpty());
        assertEquals(new Random(3L).nextInt(), rand.nextInt());

        for (long seed = 0; seed < 8; seed++) {
            Ground snow = new Ground(Blocks.SNOW.getDefaultState(), Blocks.AIR.getDefaultState());
            assertTrue(new WorldGenIcePath(4).generate(snow, new Random(seed), AT.up(4)));
            int r = new Random(seed).nextInt(4 - 2) + 2;
            assertEquals((r == 2 ? 13 : 29) * 2, snow.set.size(), "radius " + r); // y 9 and 10 of the three layers are ground
            for (var s : snow.set.values()) assertEquals(Blocks.PACKED_ICE, s.getBlock());
        }
    }
}

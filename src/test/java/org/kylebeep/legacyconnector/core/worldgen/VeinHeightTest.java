package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * The height a vein lands at depends on where the generator starts it, not on what stands there: the passes of a chunk read the ground at different heights
 * and must agree, and two worlds of one seed do not have the same coal and dripstone in the same places.
 */
class VeinHeightTest {
    private static final int PASSES = 4;

    /** Stone everywhere but at {@code taken}; notes the pass each ore write belongs to. */
    public static class Stone1122 extends legacyconnector.v1_12_2.net.minecraft.world.World {
        Set<List<Integer>> taken;
        Map<List<Integer>, Integer> passes;

        protected Stone1122() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override
        public BlockState mcc$stateAtLegacy(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos p) {
            boolean stone = !taken.contains(List.of(p.getX(), p.getY(), p.getZ()));
            return (stone ? net.minecraft.world.level.block.Blocks.STONE : net.minecraft.world.level.block.Blocks.COAL_ORE).defaultBlockState();
        }

        @Override
        public boolean setBlockState(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos p, legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, int flags) {
            passes.putIfAbsent(List.of(p.getX(), p.getY(), p.getZ()), OreSpread.veinPass(p.getX(), p.getY(), p.getZ(), PASSES));
            return true;
        }
    }

    public static class Stone1710 extends testmod1710.GridWorld1710 {
        Set<List<Integer>> taken;
        Map<List<Integer>, Integer> passes;

        @Override
        public legacyconnector.v1_7_10.net.minecraft.block.Block getBlock(int x, int y, int z) {
            return taken.contains(List.of(x, y, z)) ? legacyconnector.v1_7_10.net.minecraft.init.Blocks.coal_ore : legacyconnector.v1_7_10.net.minecraft.init.Blocks.stone;
        }

        @Override
        public boolean setBlock(int x, int y, int z, legacyconnector.v1_7_10.net.minecraft.block.Block block, int meta, int flags) {
            passes.putIfAbsent(List.of(x, y, z), OreSpread.veinPass(x, y, z, PASSES));
            return true;
        }
    }

    private interface Vein {
        Map<List<Integer>, Integer> make(int seed, Set<List<Integer>> taken) throws ReflectiveOperationException;
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @BeforeEach
    void fresh() {
        OreSpread.reset();
    }

    @Test
    void aVeinOf1122KeepsItsHeightWhereItsFirstBlockIsTaken() throws ReflectiveOperationException {
        var ore = new legacyconnector.v1_12_2.net.minecraft.world.gen.feature.WorldGenMinable(legacyconnector.v1_12_2.net.minecraft.init.Blocks.IRON_ORE.getDefaultState(), 9);
        everyVein((seed, taken) -> {
            var world = Allocated.of(Stone1122.class);
            world.taken = taken;
            world.passes = new LinkedHashMap<>();
            ore.generate(world, new Random(seed), new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(seed * 37, 8 + seed % 40, seed * 53));
            return world.passes;
        });
    }

    @Test
    void aVeinOf1710KeepsItsHeightWhereItsFirstBlockIsTaken() throws ReflectiveOperationException {
        var ore = new legacyconnector.v1_7_10.net.minecraft.world.gen.feature.WorldGenMinable(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_ore, 9);
        everyVein((seed, taken) -> {
            var world = Allocated.of(Stone1710.class);
            world.taken = taken;
            world.passes = new LinkedHashMap<>();
            ore.generate(world, new Random(seed), seed * 37, 8 + seed % 40, seed * 53);
            return world.passes;
        });
    }

    private static void everyVein(Vein vein) throws ReflectiveOperationException {
        Set<Integer> heights = new HashSet<>();
        for (int seed = 0; seed < 60; seed++) {
            OreSpread.reset(); // another pass, another world: nothing is remembered of the first
            var plain = vein.make(seed, Set.of());
            assertTrue(plain.size() > 1, "vein " + seed);
            var first = plain.keySet().iterator().next();
            OreSpread.reset();
            var other = vein.make(seed, Set.of(first));
            assertEquals(plain.size() - 1, other.size(), "only the taken block is missing of vein " + seed);
            Set<Integer> passes = new HashSet<>(plain.values());
            passes.addAll(other.values());
            assertEquals(1, passes.size(), "vein " + seed + " is kept by passes " + passes);
            heights.addAll(passes);
        }
        assertEquals(PASSES + 1, heights.size(), "veins land at every height");
    }

    @Test
    void theNextVeinIsDecidedAnewAndAModsOwnGeneratorByItsFirstBlock() {
        int own = OreSpread.veinPass(5, 20, 5, PASSES);
        int x = 0;
        while (OreSpread.decide(x, 20, 5, PASSES) == own) x++;
        int start = x;
        int inside = OreSpread.vein(start, 20, 5, () -> OreSpread.veinPass(5, 20, 5, PASSES));
        assertEquals(OreSpread.decide(start, 20, 5, PASSES), inside);
        assertNotEquals(own, inside);
        assertEquals(own, OreSpread.veinPass(6, 21, 5, PASSES), "the vein around it goes on");
    }

    /**
     * Mods scale the heights of their ores by it (Forestry), so every pass has to answer what the original's provider does: 256, and 128 in the Nether and,
     * in 1.7.10 only, wherever there is no sky, the End too.
     */
    @Test
    void everyPassHasTheOriginalsActualHeightInTheEnd() throws ReflectiveOperationException {
        everyPassHasTheOriginalsActualHeight(true);
    }

    @Test
    void everyPassHasTheOriginalsActualHeightUnderTheSky() throws ReflectiveOperationException {
        everyPassHasTheOriginalsActualHeight(false);
    }

    private static void everyPassHasTheOriginalsActualHeight(boolean end) throws ReflectiveOperationException {
        var region = org.kylebeep.legacyconnector.GenRegionForTests.empty();
        if (!end) Allocated.set(region.getLevel(), net.minecraft.world.level.Level.class, "dimension", net.minecraft.world.level.Level.OVERWORLD);
        var w12 = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(region);
        var w7 = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(region);
        java.util.List<String> answers = new java.util.ArrayList<>();
        for (int shift : new int[] {0, -16, -32, -48, -64}) {
            if (shift != 0) legacyconnector.v1_12_2.net.minecraft.world.World.mcc$enterShifted(shift);
            try {
                answers.add("1.12.2 " + shift + " " + w12.getActualHeight());
            } finally {
                if (shift != 0) legacyconnector.v1_12_2.net.minecraft.world.World.mcc$leaveShifted();
            }
            if (shift != 0) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$enterShiftedPass(shift);
            try {
                answers.add("1.7.10 " + shift + " " + w7.getActualHeight());
            } finally {
                if (shift != 0) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$leaveDeepPass();
            }
        }
        assertEquals(10, answers.size());
        for (String answer : answers) assertTrue(answer.endsWith(answer.startsWith("1.7.10") && end ? " 128" : " 256"), answers.toString());
    }

    /** Longer than the reach of a first write: still one vein. */
    @Test
    void anAnnouncedVeinIsWholeHoweverLongItIs() {
        Set<Integer> passes = new HashSet<>();
        OreSpread.vein(0, 30, 0, () -> {
            for (int i = 0; i < 100; i++) passes.add(OreSpread.veinPass(i, 30 + i / 4, 5, PASSES));
            return true;
        });
        assertEquals(1, passes.size());
    }
}

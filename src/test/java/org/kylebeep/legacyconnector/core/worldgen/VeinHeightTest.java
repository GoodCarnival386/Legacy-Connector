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

    /**
     * Thaumcraft draws cinnabar at {@code nextInt(getHeight() / 5)}. The deeper passes said 272 to 320, so each drew other veins from a taller range, most of
     * them too high and those above y=64 for nobody. A generator that is not spread (CustomOreGen) still fills the column up to the modern top.
     */
    @Test
    void everyPassHasTheOriginalsWorldHeight() throws ReflectiveOperationException {
        var region = org.kylebeep.legacyconnector.GenRegionForTests.modernHeights();
        Allocated.set(region.getLevel(), net.minecraft.world.level.Level.class, "dimension", net.minecraft.world.level.Level.OVERWORLD);
        java.util.List<String> spread = new java.util.ArrayList<>(), whole = new java.util.ArrayList<>();
        for (int shift : new int[] {0, -16, -32, -48, -64}) OreSpread.running(false, () -> worldHeights(region, shift, spread));
        assertEquals(java.util.Collections.nCopies(10, 256), spread.stream().map(a -> Integer.parseInt(a.split("=")[1])).toList(), spread.toString());
        OreSpread.running(true, () -> worldHeights(region, -64, whole));
        assertEquals(java.util.List.of("1.12.2 -64=384", "1.7.10 -64=384"), whole);
    }

    private static void worldHeights(net.minecraft.server.level.WorldGenRegion region, int shift, java.util.List<String> answers) {
        if (shift != 0) legacyconnector.v1_12_2.net.minecraft.world.World.mcc$enterShifted(shift);
        try {
            answers.add("1.12.2 " + shift + "=" + org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(region).getHeight());
        } finally {
            if (shift != 0) legacyconnector.v1_12_2.net.minecraft.world.World.mcc$leaveShifted();
        }
        if (shift != 0) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$enterShiftedPass(shift);
        try {
            answers.add("1.7.10 " + shift + "=" + legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(region).getHeight());
        } finally {
            if (shift != 0) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$leaveDeepPass();
        }
    }

    /**
     * Thaumcraft starts amber at {@code getHeightValue - nextInt(25)} and crystals at {@code nextInt(getHeightValue - 5)}. The passes saw the ground as much
     * higher as they lie lower, drew different veins, and those above y=64 were kept by none.
     */
    @Test
    void everyPassIsToldTheHeightOfTheRealGround() throws ReflectiveOperationException {
        var region = org.kylebeep.legacyconnector.GenRegionForTests.readable();
        for (int y = 0; y < 45; y++) region.setBlock(new net.minecraft.core.BlockPos(5, y, 6), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
        for (int y = 45; y < 63; y++) region.setBlock(new net.minecraft.core.BlockPos(5, y, 6), net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(), 2);
        var w12 = org.kylebeep.legacyconnector.v1_12_2.bridge.WorldBridge1122.wrap(region);
        var w7 = legacyconnector.v1_7_10.net.minecraft.world.World.mcc$wrap(region);
        var at = new legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos(5, 0, 6);
        for (int shift : new int[] {0, -16, -32, -48, -64}) {
            if (shift != 0) legacyconnector.v1_12_2.net.minecraft.world.World.mcc$enterShifted(shift);
            try {
                assertEquals("63 45 63", w12.getHeight(5, 6) + " " + w12.getTopSolidOrLiquidBlock(at).getY() + " " + w12.getPrecipitationHeight(at).getY(), "1.12.2, pass at " + shift);
            } finally {
                if (shift != 0) legacyconnector.v1_12_2.net.minecraft.world.World.mcc$leaveShifted();
            }
            if (shift != 0) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$enterShiftedPass(shift);
            try {
                assertEquals("63 45 63", w7.getHeightValue(5, 6) + " " + w7.getTopSolidOrLiquidBlock(5, 6) + " " + w7.getPrecipitationHeight(5, 6), "1.7.10, pass at " + shift);
            } finally {
                if (shift != 0) legacyconnector.v1_7_10.net.minecraft.world.World.mcc$leaveDeepPass();
            }
        }
        assertEquals(45, RegionChunks.ground(region, 5, 6), "the ground of an ocean is its floor");
        assertEquals(Integer.MAX_VALUE, RegionChunks.ground(null, 5, 6));
    }

    private static int gameVein(int x, int y, OreSpread.Ground ground) {
        return OreSpread.vein(x, y, 7, () -> OreSpread.veinPass(x + 9, y, 15, PASSES, ground));
    }

    /** Copper at y 40-75 over a sea floor at 45: the old game put most of it into water, where no stone is. A deeper pass found stone for it. */
    @Test
    void aVeinAboveItsGroundIsMadeByNoDeeperPass() {
        OreSpread.Ground sea = (x, z) -> x < 100 ? 45 : Integer.MAX_VALUE;
        Set<Integer> below = new HashSet<>();
        for (int i = 0; i < 80; i++) {
            int x = i, y = 45 + i % 19;
            assertEquals(0, gameVein(x, y, sea), "the game's vein at y " + y);
            OreSpread.reset();
            assertEquals(0, OreSpread.veinPass(x, y, 7, PASSES, sea), "a mod's own vein at y " + y);
            OreSpread.reset();
            int deep = i % 45;
            int kept = gameVein(x, deep, sea);
            assertEquals(OreSpread.decide(x, deep, 7, PASSES), kept, "under the floor nothing changes");
            below.add(kept);
            assertEquals(OreSpread.decide(x + 200, y, 7, PASSES), gameVein(x + 200, y, sea), "nor where the ground is not known");
        }
        assertEquals(PASSES + 1, below.size());
        // the middle of the game's veins lies 8 blocks from their start: a vein on the coast goes by the ground under it
        assertEquals(OreSpread.decide(95, 50, 7, PASSES), gameVein(95, 50, sea));
        OreSpread.running(true, () -> assertEquals(PASSES, OreSpread.veinPass(5, 50, 7, PASSES, sea), "the pure shift moves the whole column"));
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

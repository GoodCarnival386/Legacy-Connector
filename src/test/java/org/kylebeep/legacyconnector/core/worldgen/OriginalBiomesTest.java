package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * The biome layers of 1.7.10 and 1.12.2 give the biomes the ORIGINAL games put into their region files: 15 places a version (three seeds, two of them also
 * with large biomes), every 25th block. The scenarios original-biomes-forge1710 and -forge1122 compare each column of the same places in the game.
 */
class OriginalBiomesTest {
    private interface Layers {
        int[] read(long seed, boolean large, int x, int z, int width, int depth);
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void compare(String version, Layers layers) throws IOException {
        int maps = 0;
        try (var in = new BufferedReader(new InputStreamReader(OriginalBiomesTest.class.getResourceAsStream("/legacyconnector/original-biomes.txt")))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                String[] map = line.split(" ");
                if (!map[0].equals(version)) continue;
                int[] all = layers.read(Long.parseLong(map[1]), map[2].equals("LARGEBIOMES"), Integer.parseInt(map[3]), Integer.parseInt(map[4]), 400, 400);
                for (int row = 0; row < 16; row++) {
                    int[] want = Arrays.stream(in.readLine().split(" ")).mapToInt(Integer::parseInt).toArray();
                    int[] got = new int[want.length];
                    for (int i = 0; i < got.length; i++) got[i] = all[(12 + 25 * row) * 400 + 12 + 25 * i];
                    assertArrayEquals(want, got, line + ", row " + row);
                }
                maps++;
            }
        }
        assertEquals(15, maps);
    }

    @Test
    void theMapsOf1710() throws IOException {
        compare("1.7.10", (seed, large, x, z, width, depth) -> legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayer.initializeAllBiomeGenerators(seed,
                large ? legacyconnector.v1_7_10.net.minecraft.world.WorldType.LARGE_BIOMES : legacyconnector.v1_7_10.net.minecraft.world.WorldType.DEFAULT)[1]
                .getInts(x, z, width, depth));
    }

    @Test
    void theMapsOf1122() throws IOException {
        compare("1.12.2", (seed, large, x, z, width, depth) -> legacyconnector.v1_12_2.net.minecraft.world.gen.layer.GenLayer.initializeAllBiomeGenerators(seed,
                large ? legacyconnector.v1_12_2.net.minecraft.world.WorldType.LARGE_BIOMES : legacyconnector.v1_12_2.net.minecraft.world.WorldType.DEFAULT, null)[1]
                .getInts(x, z, width, depth));
    }

    /** The hills layer finds the variant of a biome by the base it names: all 21 of them, at the base's number + 128 like the original's. */
    @Test
    void theMutatedBiomesOf1122NameTheirBase() {
        int found = 0;
        for (int id = 0; id < 40; id++) {
            var biome = legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.getBiome(id);
            var mutated = biome == null ? null : legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.getMutationForBiome(biome);
            if (mutated == null) continue;
            found++;
            assertEquals(id + 128, legacyconnector.v1_12_2.net.minecraft.world.biome.Biome.getIdForBiome(mutated));
        }
        assertEquals(21, found);
    }
}

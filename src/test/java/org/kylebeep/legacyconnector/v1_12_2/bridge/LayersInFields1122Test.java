package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.biome.BiomeProvider;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.GenLayer;
import legacyconnector.v1_12_2.net.minecraft.world.gen.layer.IntCache;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A layer that keeps its arrays in fields (TerraFirmaCraft's river mix does) answers one caller at a time: the biome source, generators, structures, the spawn search. */
class LayersInFields1122Test {
    /** Desert where x is a multiple of 4, plains elsewhere; a request that another one interrupts writes into the other's array. */
    private static final class Fields extends GenLayer {
        private int[] out;

        Fields() {
            super(1);
        }

        @Override
        public int[] getInts(int x, int z, int width, int height) {
            out = IntCache.getIntCache(width * height);
            for (int i = 0; i < height; i++) {
                if ((i & 7) == 0) Thread.yield();
                for (int j = 0; j < width; j++) out[i * width + j] = id((x + j & 3) == 0 ? Biomes.DESERT : Biomes.PLAINS);
            }
            return out;
        }
    }

    private static class Provider extends BiomeProvider {
        Provider() {
            super(1, WorldType.DEFAULT, "");
        }

        @Override
        public GenLayer[] getModdedBiomeGenerators(WorldType type, long seed, GenLayer[] original) {
            var layer = new Fields();
            return new GenLayer[] {layer, layer};
        }
    }

    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    /** {@code asked} on this thread while another one reads places the way the biome source does. */
    private static void beside(Consumer<Provider> asked) throws Exception {
        var provider = new Provider();
        var stop = new AtomicBoolean();
        var failure = new AtomicReference<Throwable>();
        var worker = new Thread(() -> {
            try {
                for (int i = 0; !stop.get(); i++) {
                    synchronized (provider) {
                        assertEquals(Biomes.DESERT, provider.getBiome(new BlockPos(i * 16, 0, 0)));
                    }
                }
            } catch (Throwable t) {
                failure.set(t);
            }
        });
        worker.start();
        try {
            for (int i = 0; i < 300; i++) asked.accept(provider);
        } finally {
            stop.set(true);
            worker.join();
        }
        assertNull(failure.get(), () -> "the source: " + failure.get());
    }

    @Test
    void theSpawnSearch() throws Exception {
        beside(p -> {
            int[] found = LegacySpawn1122.pick(p, List.of(Biomes.DESERT)).find(0, 0, 256, new Random(5));
            assertNotNull(found);
            assertEquals(0, found[0] & 15);
        });
    }

    @Test
    void generatorsAndStructures() throws Exception {
        var row = new Biome[] {Biomes.DESERT, Biomes.PLAINS, Biomes.PLAINS, Biomes.PLAINS};
        beside(p -> {
            assertArrayEquals(row, java.util.Arrays.copyOf(p.getBiomesForGeneration(null, 0, 0, 64, 64), 4));
            assertArrayEquals(row, java.util.Arrays.copyOf(p.getBiomes(null, 0, 0, 64, 64, false), 4));
            assertTrue(p.areBiomesViable(0, 0, 64, List.of(Biomes.DESERT, Biomes.PLAINS)));
        });
    }

    @Test
    void aProviderThatSearchesItselfIsAskedUnderTheSourcesLock() {
        var held = new AtomicBoolean();
        var provider = new Provider() {
            @Override
            public BlockPos findBiomePosition(int x, int z, int range, List<Biome> biomes, Random random) {
                held.set(Thread.holdsLock(this));
                return null;
            }
        };
        assertNull(LegacySpawn1122.pick(provider, List.of()).find(0, 0, 256, new Random(5)));
        assertTrue(held.get());
    }
}

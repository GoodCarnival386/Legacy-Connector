package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A biome by its number, also for numbers no biome has: the hills layer asks for one at every place it reads. */
class BiomeNumbers1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static int firstFree() {
        for (int id = 40; id < 256; id++) if (Biome.getBiomeForId(id) == null) return id;
        throw new AssertionError("no free number");
    }

    private static Biome registered(String name) {
        var biome = new Biome(new Biome.BiomeProperties(name)) {};
        biome.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("biome_numbers", name));
        Registries1122.BIOMES.register(biome);
        return biome;
    }

    /** What was asked for in vain is not remembered as missing. */
    @Test
    void aBiomeRegisteredAfterAnEmptyAnswerIsFoundByItsNumber() {
        int first = firstFree();
        for (int i = 0; i < 1000; i++) assertNull(Biome.getBiomeForId(first));
        var one = registered("one");
        assertSame(one, Biome.getBiomeForId(first));
        assertEquals(first, Biome.getIdForBiome(one));
        int second = firstFree();
        assertNull(Biome.getBiomeForId(second));
        var two = registered("two");
        assertSame(two, Biome.getBiomeForId(second));
        assertSame(one, Biome.getBiomeForId(first));
        assertSame(Biomes.MUTATED_PLAINS, Biome.getBiomeForId(129));
        assertNull(Biome.getBiomeForId(-1));
    }
}

package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.BiMap;
import java.lang.reflect.Field;
import java.util.BitSet;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;

/**
 * Forge 1.12.2's biome registry kept its entries by name ({@code names}), by number ({@code ids}) and the numbers in use ({@code availabilityMap}). World
 * generators that make biomes for one world write into the three by reflection, finding them by their types.
 */
class BiomeNumbers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The {@code n}th field of the type, as such a mod looks for it. */
    private static Object table(Class<?> type, int n) throws Exception {
        for (Field f : ReflectionCompat.getDeclaredFields(ForgeRegistries.BIOMES.getClass())) {
            if (!f.getType().equals(type) || n-- > 0) continue;
            f.setAccessible(true);
            return ReflectionCompat.get(f, ForgeRegistries.BIOMES);
        }
        return null;
    }

    private static Biome biome(String path) {
        Biome out = new Biome(new Biome.BiomeProperties(path)) {};
        out.setRegistryName(new ResourceLocation("biomenumbers1122", path));
        return out;
    }

    @SuppressWarnings("unchecked")
    @Test
    void aModGivesItsBiomeANumberAndTakesItBack() throws Exception {
        var ids = (BiMap<Integer, Biome>) table(BiMap.class, 0);
        var names = (BiMap<ResourceLocation, Biome>) table(BiMap.class, 1);
        var taken = (BitSet) table(BitSet.class, 0);
        assertNotNull(ids);
        assertNotNull(names);
        assertNotNull(taken);
        assertTrue(taken.get(0) && taken.get(39) && taken.get(127) && taken.get(167), taken.toString());
        assertSame(Biomes.PLAINS, ids.get(1));
        assertEquals(1, ids.inverse().get(Biomes.PLAINS));
        assertEquals(1, Registries1122.BIOMES.getID(Biomes.PLAINS));
        assertSame(Biomes.PLAINS, Registries1122.BIOMES.getValue(1));

        int number = 201;
        assertFalse(taken.get(number));
        Biome own = biome("own");
        names.put(own.getRegistryName(), own);
        assertSame(own, ForgeRegistries.BIOMES.getValue(own.getRegistryName()));
        assertNull(ids.inverse().get(own), "a biome in the names alone has no number");
        assertEquals(-1, Biome.getIdForBiome(own));
        ids.put(number, own);
        assertEquals(number, Biome.getIdForBiome(own));
        assertSame(own, Biome.getBiomeForId(number));
        assertEquals(number, Registries1122.BIOMES.getID(own));
        assertTrue(taken.get(number));

        taken.set(number, false);
        assertTrue(names.remove(own.getRegistryName(), own));
        assertEquals(number, ids.inverse().get(own), "the number is there until it is taken out as well");
        assertTrue(ids.remove(number, own));
        assertNull(ids.get(number));
        assertFalse(((BitSet) table(BitSet.class, 0)).get(number));
        assertNull(ForgeRegistries.BIOMES.getValue(own.getRegistryName()));
    }

    /** What a mod registers the plain way has a number that is marked as taken, and the registry says the same number as the biome. */
    @Test
    void aRegisteredBiomeHasOneNumber() throws Exception {
        Biome plain = biome("plain");
        ForgeRegistries.BIOMES.register(plain);
        var taken = (BitSet) table(BitSet.class, 0);
        int number = Biome.getIdForBiome(plain);
        assertTrue(number >= 40 && number < 256, "number " + number);
        assertTrue(taken.get(number));
        assertEquals(number, Registries1122.BIOMES.getID(plain));
        assertEquals(number, Biome.REGISTRY.getIDForObject(plain));
        assertSame(plain, Biome.REGISTRY.getObjectById(number));
        Registries1122.BIOMES.remove(plain.getRegistryName());
        assertEquals(-1, Registries1122.BIOMES.getID(plain));
    }

    /** The number the next biome gets: one a mod took from its biome stays in use, as in 1.12. */
    private static int firstFree() {
        for (int id = 40; id < 256; id++) if (Biome.getBiomeForId(id) == null && !Biome.mcc$takenIds().get(id)) return id;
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

package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraftforge.common.BiomeManager;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A biome a coremod chooses for a special cell of the biome layer is placed, about as rare as it was. */
class SpecialBiomes1710Test {
    @BeforeAll
    static void boot() throws Exception {
        EnchantmentRules1710Test.bootstrap();
    }

    private static int total(BiomeManager.BiomeType type) {
        return BiomeManager.getBiomes(type).stream().mapToInt(e -> e.itemWeight).sum();
    }

    @Test
    void withoutAHookNothingIsAdded() {
        assertTrue(LegacyBiomeClimate.special((place, vanilla, number) -> vanilla).isEmpty());
    }

    @Test
    void oneNumberOfFifteenWeighsAnHundredEightiethOfTheList() {
        var out = LegacyBiomeClimate.special((place, vanilla, number) -> number == 2 && (place == 2 || place == 3) ? 77 : vanilla);
        assertEquals(Set.of(77), out.keySet());
        var special = out.get(77);
        assertEquals(Set.of(BiomeManager.BiomeType.WARM, BiomeManager.BiomeType.COOL), special.lists);
        assertEquals((total(BiomeManager.BiomeType.WARM) + total(BiomeManager.BiomeType.COOL)) / 180.0D, special.weight, 1.0E-9);
    }

    @Test
    void theVanillaBiomeOfEachPlaceIsAskedFor() {
        var asked = new java.util.TreeMap<Integer, Integer>();
        LegacyBiomeClimate.special((place, vanilla, number) -> {
            asked.put(place, vanilla);
            return vanilla;
        });
        assertEquals(java.util.Map.of(0, BiomeGenBase.mesaPlateau.biomeID, 1, BiomeGenBase.mesaPlateau_F.biomeID, 2, BiomeGenBase.jungle.biomeID, 3,
                BiomeGenBase.megaTaiga.biomeID), asked);
    }
}

package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's grass takes the legacy bone meal only where a mod changed the flowers of the biome. */
class BonemealFlowers1710Test {
    private static final ResourceLocation PLAINS = ResourceLocation.withDefaultNamespace("plains");

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void onlyWhereAModChangedTheFlowers() {
        var flowers = BiomeGenBase.plains.flowers;
        assertFalse(LegacyEntitySpawns.ownFlowers(PLAINS));
        BiomeGenBase.plains.addFlower(Blocks.wool, 3, 5);
        try {
            assertTrue(LegacyEntitySpawns.ownFlowers(PLAINS));
            assertFalse(LegacyEntitySpawns.ownFlowers(ResourceLocation.withDefaultNamespace("desert")));
            assertFalse(LegacyEntitySpawns.ownFlowers(ResourceLocation.withDefaultNamespace("meadow")), "it only reads as plains");
        } finally {
            flowers.remove(flowers.size() - 1);
        }
        int weight = flowers.get(0).itemWeight;
        flowers.get(0).itemWeight = weight + 1;
        assertTrue(LegacyEntitySpawns.ownFlowers(PLAINS));
        flowers.get(0).itemWeight = weight;
        assertFalse(LegacyEntitySpawns.ownFlowers(PLAINS));
        assertFalse(LegacyEntitySpawns.ownFlowers(null));
    }
}

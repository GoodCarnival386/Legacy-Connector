package org.kylebeep.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProviderSurface;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import legacyconnector.v1_12_2.net.minecraftforge.common.DimensionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.Cavern1122;

/** 1.12.2 gave every provider the world type's biome provider; the land a mod's provider makes has no modern biomes to ask, and was all plains. */
class ReplacedOverworld1122Test {
    /** Makes its own land. */
    public static class Terrain extends WorldProviderSurface {
        @Override
        public IChunkGenerator createChunkGenerator() {
            return null;
        }
    }

    /** Changes the sky only. */
    public static class Sky extends WorldProviderSurface {
        @Override
        public float getCloudHeight() {
            return 200F;
        }
    }

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @AfterEach
    void theGamesAgain() {
        DimensionManager.unregisterDimension(0);
        DimensionManager.registerDimension(0, DimensionType.OVERWORLD);
    }

    private static void swap(String name, int id, Class<?> provider) {
        DimensionManager.unregisterDimension(0);
        DimensionManager.registerDimension(0, DimensionType.register(name, "_" + name, id, provider, false));
    }

    private static <P extends WorldProvider> P opened(P provider) {
        provider.setWorld(new Cavern1122(5L));
        return provider;
    }

    @Test
    void itsLandHasTheBiomesOfTheWorldType() {
        swap("lcownland", 7701, Terrain.class);
        var biomes = opened(new Terrain()).getBiomeProvider();
        assertFalse(biomes.mcc$asksItsWorld());
        var seen = new HashSet<Object>();
        for (int x = -20; x < 20; x++) for (int z = -20; z < 20; z++) seen.add(biomes.getBiome(new BlockPos(x * 256, 0, z * 256)));
        assertTrue(seen.size() > 5, "1.12.2's land of many biomes: " + seen.size());
    }

    @Test
    void theGamesLandKeepsTheBiomesItHas() {
        swap("lcownsky", 7702, Sky.class);
        assertTrue(opened(new Sky()).getBiomeProvider().mcc$asksItsWorld());
        assertTrue(opened(new Terrain()).getBiomeProvider().mcc$asksItsWorld(), "another provider than the registered one");
    }

    @Test
    void withoutAModNothingChanges() {
        assertTrue(opened(new WorldProviderSurface()).getBiomeProvider().mcc$asksItsWorld());
        assertEquals(DimensionType.OVERWORLD, DimensionManager.getProviderType(0));
    }
}

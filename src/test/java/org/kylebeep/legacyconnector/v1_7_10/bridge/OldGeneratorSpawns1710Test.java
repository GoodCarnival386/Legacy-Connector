package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderFlat;
import legacyconnector.v1_7_10.net.minecraft.world.gen.ChunkProviderGenerate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Broken1710;

/** The old game's generators answer the spawner with the biome's list; a mod's generator that extends one gets it too, not an empty dimension. */
class OldGeneratorSpawns1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theBiomesListIsTheAnswer() throws Exception {
        var world = new Broken1710.Yard() {
            @Override
            public BiomeGenBase getBiomeGenForCoords(int x, int z) {
                return BiomeGenBase.plains;
            }
        };
        List<?> creatures = BiomeGenBase.plains.getSpawnableList(EnumCreatureType.creature);
        var flat = Allocated.of(ChunkProviderFlat.class);
        flat.worldObj = world;
        assertSame(creatures, flat.getPossibleCreatures(EnumCreatureType.creature, 0, 64, 0));
        assertFalse(ProviderSpawns1710.structuresList(flat, creatures, creatures));
    }

    @Test
    void aStructuresListStandsAlone() throws Exception {
        var game = Allocated.of(ChunkProviderGenerate.class);
        List<?> biomes = List.of("zombie"), witch = List.of("witch");
        assertTrue(ProviderSpawns1710.structuresList(game, witch, biomes));
        assertFalse(ProviderSpawns1710.structuresList(game, null, biomes));
        assertFalse(ProviderSpawns1710.structuresList(game, List.of(), biomes));
    }
}

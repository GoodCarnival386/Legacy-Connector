package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityBlaze;
import legacyconnector.v1_12_2.net.minecraft.init.Biomes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The spawner asks the dimension's chunk generator, as 1.12.2's did. */
class ProviderSpawns1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    private static IChunkGenerator answering(List<Biome.SpawnListEntry> monsters) {
        return (IChunkGenerator) Proxy.newProxyInstance(IChunkGenerator.class.getClassLoader(), new Class<?>[] {IChunkGenerator.class}, (self, method, args) ->
                method.getName().equals("getPossibleCreatures") ? args[0] == EnumCreatureType.MONSTER ? monsters : Biomes.PLAINS.getSpawnableList((EnumCreatureType) args[0]) : null);
    }

    private static final BlockPos HERE = new BlockPos(0, 64, 0);

    @Test
    void aListOfItsOwnStandsAlone() {
        var generator = answering(List.of(new Biome.SpawnListEntry(EntityBlaze.class, 10, 2, 3)));
        var answer = ProviderSpawns1122.answers(generator, Biomes.PLAINS, MobCategory.MONSTER, HERE);
        assertEquals(1, answer.size());
        assertSame(EntityType.BLAZE, answer.get(0).type);
        assertEquals(10, answer.get(0).getWeight().asInt());
        assertEquals(2, answer.get(0).minCount);
        assertEquals(3, answer.get(0).maxCount);
        // the spawner looks for the very entry it chose when it asks again
        assertSame(answer.get(0), ProviderSpawns1122.answers(generator, Biomes.PLAINS, MobCategory.MONSTER, HERE).get(0));
        assertNull(ProviderSpawns1122.answers(generator, Biomes.PLAINS, MobCategory.CREATURE, HERE));
    }

    @Test
    void theBiomesListIsTheModernBiomesAlready() {
        assertNull(ProviderSpawns1122.answers(answering(Biomes.PLAINS.getSpawnableList(EnumCreatureType.MONSTER)), Biomes.PLAINS, MobCategory.MONSTER, HERE));
        assertTrue(ProviderSpawns1122.answers(answering(List.of()), Biomes.PLAINS, MobCategory.MONSTER, HERE).isEmpty());
        assertTrue(ProviderSpawns1122.answers(answering(null), Biomes.PLAINS, MobCategory.MONSTER, HERE).isEmpty());
    }
}

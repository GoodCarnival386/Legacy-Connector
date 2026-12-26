package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.EntityRegistry;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCreeper;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityOcelot;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraftforge.common.BiomeDictionary;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** FML's addSpawn and removeSpawn change the lists of the named biomes only, those of the game's mobs too, and the world's data says so. */
class SpawnRegistry1710Test {
    static class ModMob {}

    private static final EnumCreatureType MONSTER = EnumCreatureType.monster;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @AfterEach
    void restore() {
        for (BiomeGenBase b : new BiomeGenBase[] {BiomeGenBase.plains, BiomeGenBase.desert, BiomeGenBase.hell}) {
            var list = b.getSpawnableList(MONSTER);
            list.clear();
            for (var e : b.mcc$firstSpawnableList(MONSTER)) list.add(new BiomeGenBase.SpawnListEntry(e.entityClass, e.itemWeight, e.minGroupCount, e.maxGroupCount));
        }
        EntityRegistry.removeSpawn(ModMob.class, MONSTER, BiomeGenBase.plains, BiomeGenBase.desert, BiomeGenBase.hell);
    }

    private static List<EntityRegistry.Spawn> modSpawns() {
        return EntityRegistry.mcc$spawns().stream().filter(s -> s.entityClass() == ModMob.class).toList();
    }

    private static List<Integer> weights(BiomeGenBase biome) {
        return modSpawns().stream().filter(s -> s.biomes().contains(biome)).map(EntityRegistry.Spawn::weight).toList();
    }

    private static String entries(BiomeGenBase biome, Class<?> mob) {
        StringBuilder out = new StringBuilder();
        for (var e : biome.getSpawnableList(MONSTER)) if (e.entityClass == mob) out.append(e.itemWeight).append('/').append(e.minGroupCount).append('/').append(e.maxGroupCount).append(' ');
        return out.toString().trim();
    }

    @Test
    void aModsMobIsTakenOffTheNamedBiomesOnly() {
        EntityRegistry.addSpawn(ModMob.class, 7, 1, 2, MONSTER, BiomeGenBase.plains, BiomeGenBase.desert);
        EntityRegistry.removeSpawn(ModMob.class, MONSTER, BiomeGenBase.desert);
        assertEquals(1, modSpawns().size());
        assertEquals(List.of(BiomeGenBase.plains), modSpawns().get(0).biomes());
    }

    @Test
    void addingAgainChangesTheFirstEntryAndAddsAnother() {
        EntityRegistry.addSpawn(ModMob.class, 7, 1, 2, MONSTER, BiomeGenBase.plains, BiomeGenBase.desert);
        EntityRegistry.addSpawn(ModMob.class, 9, 3, 4, MONSTER, BiomeGenBase.plains);
        assertEquals(List.of(7), weights(BiomeGenBase.desert));
        assertEquals(List.of(9, 9), weights(BiomeGenBase.plains));
        EntityRegistry.addSpawn(ModMob.class, 2, 1, 1, MONSTER, BiomeGenBase.plains);
        assertEquals(List.of(2, 9, 2), weights(BiomeGenBase.plains), "only the first one changes");
        EntityRegistry.addSpawn(EntityZombie.class, 5, 1, 1, MONSTER, BiomeGenBase.plains);
        assertEquals("5/1/1 5/1/1", entries(BiomeGenBase.plains, EntityZombie.class));
        assertEquals("100/4/4", entries(BiomeGenBase.desert, EntityZombie.class));
    }

    @Test
    void anEntryInTheBiomesOwnListIsTheFirst() {
        EntityRegistry.addSpawn(ModMob.class, 7, 1, 2, MONSTER, BiomeGenBase.plains);
        BiomeGenBase.plains.getSpawnableList(MONSTER).add(new BiomeGenBase.SpawnListEntry(ModMob.class, 5, 1, 1));
        EntityRegistry.addSpawn(ModMob.class, 9, 3, 4, MONSTER, BiomeGenBase.plains);
        assertEquals("9/3/4", entries(BiomeGenBase.plains, ModMob.class));
        assertEquals(List.of(7, 9), weights(BiomeGenBase.plains), "only one entry changes");
    }

    @Test
    void noBiomesNamedAddsNowhere() {
        EntityRegistry.addSpawn(ModMob.class, 7, 1, 2, MONSTER);
        assertTrue(modSpawns().isEmpty());
    }

    @Test
    void editsOfTheGamesMobsReachTheWorldData() {
        EntityRegistry.removeSpawn(EntityCreeper.class, MONSTER, BiomeGenBase.desert);
        EntityRegistry.addSpawn(EntityZombie.class, 5, 1, 1, MONSTER, BiomeGenBase.desert);
        EntityRegistry.addSpawn(EntityWitch.class, 3, 0, 0, MONSTER, BiomeGenBase.hell);
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        LegacyEntitySpawns.contribute(out);
        String all = String.join("\n", out.entrySet().stream().filter(e -> e.getKey().contains("/spawns/game_"))
                .map(e -> new String(e.getValue().get(), StandardCharsets.UTF_8)).toList());
        assertTrue(all.contains("\"biomes\":[\"minecraft:desert\"],\"families\":[\"c:is_desert\"],\"category\":\"monster\",\"entity\":\"minecraft:creeper\",\"spawners\":[]"), all);
        assertTrue(all.contains("\"entity\":\"minecraft:zombie\",\"spawners\":[{\"weight\":5,\"minCount\":1,\"maxCount\":1},{\"weight\":5,\"minCount\":1,\"maxCount\":1}]"), all);
        assertTrue(all.contains("\"minecraft:nether_wastes\"") && all.contains("\"entity\":\"minecraft:witch\",\"spawners\":[{\"weight\":3,\"minCount\":1,\"maxCount\":1}]"), all);
        assertEquals(3, all.lines().count(), all);
    }

    @Test
    void theGamesOwnListsAreThoseOf1710() {
        assertEquals("", entries(BiomeGenBase.hell, EntityZombie.class));
        assertEquals("", entries(BiomeGenBase.hell, EntityBlaze.class));
        assertEquals(3, BiomeGenBase.hell.getSpawnableList(MONSTER).size());
        assertTrue(BiomeGenBase.icePlains.getSpawnableList(EnumCreatureType.creature).isEmpty());
        assertEquals(5, BiomeGenBase.jungle.getSpawnableList(EnumCreatureType.creature).size());
        assertEquals(5, BiomeGenBase.jungleEdge.getSpawnableList(EnumCreatureType.creature).size());
        assertEquals("2/1/1", entries(BiomeGenBase.jungle, EntityOcelot.class));
        assertEquals("", entries(BiomeGenBase.jungleEdge, EntityOcelot.class));
        assertEquals(1, BiomeGenBase.mushroomIsland.getSpawnableList(EnumCreatureType.creature).size());
    }

    @Test
    void theSnowyForestIsFrozen() {
        assertTrue(BiomeDictionary.isBiomeOfType(BiomeGenBase.coldTaiga, BiomeDictionary.Type.FROZEN));
        assertTrue(BiomeDictionary.isBiomeOfType(BiomeGenBase.coldTaiga, BiomeDictionary.Type.FOREST));
        assertTrue(BiomeDictionary.isBiomeOfType(BiomeGenBase.mesa, BiomeDictionary.Type.DESERT));
        assertFalse(BiomeDictionary.isBiomeOfType(BiomeGenBase.forest, BiomeDictionary.Type.FROZEN));
    }
}

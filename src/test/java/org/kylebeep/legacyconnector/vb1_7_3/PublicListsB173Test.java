package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.entity.*;
import legacyconnector.vb1_7_3.net.minecraft.entity.mob.*;
import legacyconnector.vb1_7_3.net.minecraft.entity.passive.*;
import legacyconnector.vb1_7_3.net.minecraft.src.ModLoader;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The static lists Beta mods read: they hold what Beta's own initialisers wrote (values printed from the client's classes), and changes count. */
class PublicListsB173Test {
    @BeforeAll static void start() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        VanillaB173.init();
    }

    @Test void blockTables() {
        for (int id : new int[] {23, 25, 52, 54, 61, 62, 63, 68, 84}) assertTrue(Block.BLOCKS_WITH_ENTITY[id], "tile entity " + id);
        for (int id : new int[] {1, 26, 58, 64, 95}) assertFalse(Block.BLOCKS_WITH_ENTITY[id], "no tile entity " + id);
        assertEquals(3, Block.BLOCKS_LIGHT_OPACITY[9]);
        assertEquals(1, Block.BLOCKS_LIGHT_OPACITY[18]);
        assertEquals(255, Block.BLOCKS_LIGHT_OPACITY[44]);
        assertEquals(0, Block.BLOCKS_LIGHT_OPACITY[20]);
        assertEquals(255, Block.BLOCKS_LIGHT_OPACITY[1]);
        assertTrue(Block.BLOCKS_IGNORE_META_UPDATE[64]);
        assertFalse(Block.BLOCKS_IGNORE_META_UPDATE[1]);
    }

    @SuppressWarnings("unchecked")
    @Test void entityMapsAnswerByIndexAndTakeEntries() {
        var names = (Map<Class<?>, String>) ModLoader.getPrivateValue(EntityRegistry.class, null, 1);
        var byId = (Map<Integer, Class<?>>) ModLoader.getPrivateValue(EntityRegistry.class, null, 2);
        var ids = (Map<Class<?>, Integer>) ModLoader.getPrivateValue(EntityRegistry.class, null, 3);
        assertEquals("Spider", names.get(SpiderEntity.class));
        assertSame(CreeperEntity.class, byId.get(50));
        assertEquals(95, ids.get(WolfEntity.class));
        class Mine extends PigEntity {
            Mine() {
                super(null);
            }
        }
        var byName = EntityRegistry.stringToClassMapping;
        assertNull(byName.put("Mine", Mine.class));
        assertSame(Mine.class, byName.get("Mine"));
        assertTrue(byName.containsValue(Mine.class));
        assertSame(Mine.class, byName.remove("Mine"));
        assertFalse(byName.containsKey("Mine"));
        var iterator = names.entrySet().iterator();
        while (iterator.hasNext()) if (iterator.next().getValue().equals("Boat")) iterator.remove();
        assertFalse(names.containsValue("Boat"));
        names.put(legacyconnector.vb1_7_3.net.minecraft.entity.vehicle.BoatEntity.class, "Boat");
    }

    @Test void biomeListsShowTheGamesMobs() {
        assertEquals(List.of(12, 10, 10, 8), Biome.PLAINS.spawnablePassive.stream().map(e -> e.amount).toList());
        assertEquals(WolfEntity.class, Biome.FOREST.spawnablePassive.getLast().clazz);
        assertTrue(Biome.HELL.spawnablePassive.isEmpty());
        assertEquals(12, Biome.DESERT.topBlockId);
        assertTrue(Biome.TAIGA.canSnow());
        assertFalse(Biome.DESERT.canRain());
        assertTrue(Biome.FOREST.canRain());
    }

    @Test void onlyAChangeOfAListBecomesARule() {
        var rules = new SpawnRulesB173.Registry();
        for (var biome : Biome.mcc$standardBiomes()) rules.adopt(biome);
        assertTrue(rules.overrides().isEmpty(), rules.overrides().toString());
        var before = List.copyOf(Biome.PLAINS.spawnableMonsters);
        try {
            Biome.PLAINS.spawnableMonsters.removeIf(e -> e.clazz == CreeperEntity.class);
            Biome.PLAINS.spawnableMonsters.add(new EntitySpawnGroup(PigZombieEntity.class, 7));
            rules.adopt(Biome.PLAINS);
            var found = rules.overrides();
            assertEquals(2, found.size(), found.toString());
            assertTrue(found.stream().anyMatch(e -> e.type() == CreeperEntity.class && e.weight() == -1 && e.biomes().equals(List.of(Biome.PLAINS))));
            assertTrue(found.stream().anyMatch(e -> e.type() == PigZombieEntity.class && e.weight() == 7 && e.group() == SpawnGroup.MONSTER));
        } finally {
            Biome.PLAINS.spawnableMonsters.clear();
            Biome.PLAINS.spawnableMonsters.addAll(before);
        }
    }

    @Test void whatModLoaderAddedIsInTheList() {
        var before = List.copyOf(Biome.DESERT.spawnablePassive);
        try {
            SpawnRulesB173.show(ZombieEntity.class, 4, SpawnGroup.CREATURE, new Biome[] {Biome.DESERT});
            assertEquals(4, Biome.DESERT.spawnablePassive.getLast().amount);
            SpawnRulesB173.show(ZombieEntity.class, -1, SpawnGroup.CREATURE, new Biome[] {Biome.DESERT});
            assertEquals(before, Biome.DESERT.spawnablePassive);
        } finally {
            Biome.DESERT.spawnablePassive.clear();
            Biome.DESERT.spawnablePassive.addAll(before);
        }
    }
}

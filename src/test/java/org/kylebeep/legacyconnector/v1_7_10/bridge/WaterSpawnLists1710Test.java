package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.EnumCreatureType;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.EnumHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** SpawnerAnimals asked the material of the creature type: one a mod added with water spawns its mobs in water, monsters too. */
class WaterSpawnLists1710Test {
    abstract static class Shark {}

    abstract static class Frog {}

    abstract static class Walker {}

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @SuppressWarnings("unchecked")
    @Test
    void theMaterialOfTheTypeDecides() throws Exception {
        var field = LegacyEntitySpawns.class.getDeclaredField("LISTED");
        field.setAccessible(true);
        var listed = (Map<Class<?>, Set<EnumCreatureType>>) field.get(null);
        var sea = EnumHelper.addCreatureType("testSeaMonster", Shark.class, 5, Material.water, false, false);
        listed.put(Shark.class, Set.of(sea));
        listed.put(Frog.class, Set.of(EnumCreatureType.waterCreature, EnumCreatureType.creature));
        listed.put(Walker.class, Set.of(EnumCreatureType.monster));
        try {
            assertEquals("true false", where(Shark.class));
            assertEquals("true true", where(Frog.class));
            assertEquals("false true", where(Walker.class));
        } finally {
            listed.keySet().removeAll(Set.of(Shark.class, Frog.class, Walker.class));
        }
    }

    private static String where(Class<?> mob) {
        return LegacyEntitySpawns.listedInWater(mob) + " " + LegacyEntitySpawns.listedOnGround(mob);
    }
}

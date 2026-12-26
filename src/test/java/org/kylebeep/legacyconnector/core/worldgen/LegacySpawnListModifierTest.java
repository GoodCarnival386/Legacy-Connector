package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The written file reads back, and the mob ends with exactly the entries it names. */
class LegacySpawnListModifierTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void writtenReadAndApplied() {
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        LegacySpawnListModifier.contribute(out, "spawns/t", List.of("minecraft:plains"), List.of("c:is_plains"), MobCategory.MONSTER, EntityType.ZOMBIE,
                List.of(LegacySpawnListModifier.Group.of(5, 0, 0)));
        var json = JsonParser.parseString(new String(out.values().iterator().next().get(), StandardCharsets.UTF_8));
        var modifier = LegacySpawnListModifier.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        List<SpawnerData> list = new ArrayList<>(List.of(new SpawnerData(EntityType.ZOMBIE, 95, 4, 4), new SpawnerData(EntityType.SPIDER, 100, 4, 4)));
        modifier.apply(list);
        assertEquals(2, list.size());
        assertEquals(EntityType.SPIDER, list.get(0).type);
        assertEquals("5 1 1", list.get(1).getWeight().asInt() + " " + list.get(1).minCount + " " + list.get(1).maxCount);
    }
}

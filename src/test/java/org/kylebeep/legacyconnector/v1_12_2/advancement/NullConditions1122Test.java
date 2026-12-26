package org.kylebeep.legacyconnector.v1_12_2.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 read {@code "items": [null]} as "any item"; the game rejected the whole advancement when it read such a criterion. */
class NullConditions1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void nullsInTheConditionsReachTheTrigger() {
        var json = JsonParser.parseString("{\"trigger\": \"minecraft:inventory_changed\", \"conditions\": {\"items\": [null], \"slots\": null}}");
        var ops = RegistryOps.create(JsonOps.INSTANCE, HolderLookup.Provider.create(Stream.empty()));
        var read = LegacyTrigger1122.INSTANCE.codec().parse(ops, json).getOrThrow();
        assertEquals(json.getAsJsonObject().get("conditions"), read.conditions());
    }
}

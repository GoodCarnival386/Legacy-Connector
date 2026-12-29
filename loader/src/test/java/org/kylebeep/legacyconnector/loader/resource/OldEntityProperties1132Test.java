package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OldEntityProperties1132Test {
    private static final String TABLE = "data/scalinghealth/loot_tables/bonus_drops/hostile.json";

    private static String pool(String condition) {
        return "{\"pools\":[{\"rolls\":1,\"entries\":[],\"conditions\":[{\"condition\":\"killed_by_player\"}," + condition + "]}]}";
    }

    @Test
    void theListedPropertiesBecomeTheLayersCondition() {
        byte[] in = pool("{\"condition\":\"entity_properties\",\"entity\":\"killer\",\"properties\":{\"scalinghealth:difficulty\":{\"min\":10}}}").getBytes(StandardCharsets.UTF_8);
        byte[] mid = OldEntityProperties1132.convertAll(Map.of(TABLE, in), new DataConverter1201.Stats()).get(TABLE);
        var outs = DataConverter1201.convert(TABLE, mid, new DataConverter1201.Stats()); // and the general conversion leaves it alone
        assertEquals(1, outs.size());
        var condition = JsonParser.parseString(new String(outs.get(0).data(), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("conditions").get(1);
        assertEquals(JsonParser.parseString("{\"condition\":\"legacyconnector:entity_has_properties\",\"entity\":\"attacker\",\"properties\":{\"scalinghealth:difficulty\":{\"min\":10}}}"), condition);
    }

    @Test
    void anEntityPredicateAndOtherFilesStay() {
        byte[] predicate = pool("{\"condition\":\"entity_properties\",\"entity\":\"this\",\"predicate\":{\"flags\":{\"is_on_fire\":true}}}").getBytes(StandardCharsets.UTF_8);
        assertSame(predicate, OldEntityProperties1132.convertAll(Map.of(TABLE, predicate), new DataConverter1201.Stats()).get(TABLE));
        byte[] recipe = "{\"condition\":\"entity_properties\",\"properties\":{}}".getBytes(StandardCharsets.UTF_8);
        assertSame(recipe, OldEntityProperties1132.convertAll(Map.of("data/a/recipes/b.json", recipe), new DataConverter1201.Stats()).get("data/a/recipes/b.json"));
    }
}

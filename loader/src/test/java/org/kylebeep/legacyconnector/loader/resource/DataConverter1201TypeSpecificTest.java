package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 1.20.1 read a "type_specific" without "type" as matching anything; 1.21.1 refuses the file. */
class DataConverter1201TypeSpecificTest {
    private static String converted(String entity) {
        String json = "{\"criteria\":{\"a\":{\"trigger\":\"minecraft:player_interacted_with_entity\",\"conditions\":{\"entity\":" + entity + "}}}}";
        List<DataConverter1201.Out> outs = DataConverter1201.convert("data/m/advancements/a.json", json.getBytes(StandardCharsets.UTF_8),
                new DataConverter1201.Stats());
        assertEquals(1, outs.size());
        return new String(outs.get(0).data(), StandardCharsets.UTF_8);
    }

    @Test
    void aTypeSpecificWithoutATypeIsDropped() {
        String out = converted("{\"type\":\"minecraft:cat\",\"type_specific\":{\"is_tamed\":true}}");
        assertFalse(out.contains("type_specific"), out);
        assertTrue(out.contains("minecraft:cat"), out);
    }

    @Test
    void aTypeSpecificWithATypeStays() {
        String out = converted("{\"type_specific\":{\"type\":\"minecraft:player\",\"gamemode\":\"creative\"}}");
        assertTrue(out.contains("type_specific"), out);
    }
}

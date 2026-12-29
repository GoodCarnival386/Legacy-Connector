package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 1.13.2's loot condition {@code entity_properties} listed properties by name ({@code on_fire} and those mods registered). 1.14 gave the name to a condition
 * with an entity predicate, for which the old list is an error or nothing. It becomes the layer's own condition ({@code HasProperties1132}), which
 * asks the properties; the entity it names has 1.21's name.
 */
public final class OldEntityProperties1132 {
    private OldEntityProperties1132() {}

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().setPrettyPrinting().create();
    static final String CONDITION = "legacyconnector:entity_has_properties";
    /** {@code LootContext.EntityTarget} of 1.13.2 by its name today. */
    private static final Map<String, String> TARGETS = Map.of("killer", "attacker", "direct_killer", "direct_attacker", "killer_player", "attacking_player");

    /** @param entries the resources of a 1.13.2 jar */
    public static Map<String, byte[]> convertAll(Map<String, byte[]> entries, DataConverter1201.Stats stats) {
        Map<String, byte[]> out = new LinkedHashMap<>(entries);
        for (var e : entries.entrySet()) {
            String name = e.getKey();
            if (!name.endsWith(".json") || !name.contains("/loot_tables/") || !(name.startsWith("data/") || name.contains("/data/"))) continue;
            try {
                JsonElement root = JsonParser.parseString(new String(e.getValue(), StandardCharsets.UTF_8));
                if (!walk(root)) continue;
                out.put(name, GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
                stats.add("1132_entity_properties");
            } catch (RuntimeException ex) {
                stats.add("1132_convert_failed"); // not JSON: the general conversion reports it
            }
        }
        return out;
    }

    private static boolean walk(JsonElement e) {
        boolean changed = false;
        if (e instanceof JsonArray list) {
            for (JsonElement one : list) changed |= walk(one);
        } else if (e instanceof JsonObject o) {
            if (o.get("condition") instanceof JsonPrimitive condition && (condition.getAsString().equals("entity_properties") || condition.getAsString().equals("minecraft:entity_properties"))
                    && o.get("properties") instanceof JsonObject) {
                o.addProperty("condition", CONDITION);
                if (o.get("entity") instanceof JsonPrimitive entity) o.addProperty("entity", TARGETS.getOrDefault(entity.getAsString(), entity.getAsString()));
                return true;
            }
            for (JsonElement one : o.asMap().values()) changed |= walk(one);
        }
        return changed;
    }
}

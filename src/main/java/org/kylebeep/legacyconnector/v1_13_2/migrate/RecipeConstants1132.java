package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/**
 * The recipe constants of Forge 25: {@code recipes/_constants.json} of a namespace is a list of names, each for an item, several items or a tag, and an
 * ingredient {@code {"constant": "mod:name"}} of any recipe stands for it (read in {@code CraftingHelper.loadConstants}). Later versions skip the file and know
 * no such ingredient. The names are filled in before the recipes are read.
 */
public final class RecipeConstants1132 {
    private RecipeConstants1132() {}

    /** @param files every recipe file of the reload by its id, changed in place */
    public static void fillIn(Map<ResourceLocation, JsonElement> files) {
        Map<String, JsonArray> constants = new HashMap<>();
        for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
            if (file.getKey().getPath().equals("_constants") && file.getValue() instanceof JsonArray list) read(file.getKey(), list, constants);
        }
        if (constants.isEmpty()) return;
        for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
            if (!file.getKey().getPath().startsWith("_")) fill(file.getValue(), constants);
        }
    }

    private static void read(ResourceLocation file, JsonArray list, Map<String, JsonArray> out) {
        for (int i = 0; i < list.size(); i++) {
            if (!(list.get(i) instanceof JsonObject entry) || entry.isEmpty()) {
                error("Couldn't load constant #{} from {} as it's null or empty", i, file);
                continue;
            }
            if (!met(entry, "conditions") || !met(entry, "neoforge:conditions")) continue;
            if (!(entry.get("name") instanceof JsonPrimitive name)) {
                error("Couldn't load constant #{} from {} as it's missing `name`", i, file);
                continue;
            }
            JsonArray items = new JsonArray();
            if (entry.get("items") instanceof JsonArray several) {
                for (JsonElement one : several) {
                    if (one instanceof JsonObject stack && stack.has("item")) items.add(value("item", stack));
                }
            } else if (entry.has("tag")) {
                items.add(value("tag", entry));
            } else if (entry.get("item") instanceof JsonObject stack && stack.has("item")) {
                items.add(value("item", stack));
            }
            if (items.isEmpty()) {
                error("Couldn't load constant #{} from {} as it's missing `item` or `items` element", i, file);
                continue;
            }
            // the name's own namespace is dropped, as Forge did: a constant is known under the namespace of its file
            String path = name.getAsString().substring(name.getAsString().indexOf(':') + 1);
            out.put(file.getNamespace() + ":" + path, items);
        }
    }

    private static boolean met(JsonObject entry, String conditions) {
        return !(entry.get(conditions) instanceof JsonArray list) || legacyconnector.v1_20_1.net.minecraftforge.common.crafting.CraftingHelper.processConditions(list,
                (net.neoforged.neoforge.common.conditions.ICondition.IContext) null);
    }

    /** Only which item it is counts: 1.13.2's ingredients compared items alone ({@code Ingredient.test}), without their data. */
    private static JsonObject value(String kind, JsonObject from) {
        JsonObject out = new JsonObject();
        out.add(kind, from.get(kind));
        return out;
    }

    private static void fill(JsonElement in, Map<String, JsonArray> constants) {
        if (in instanceof JsonObject o) {
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                JsonArray items = named(e.getValue(), constants);
                if (items == null) fill(e.getValue(), constants);
                else e.setValue(items.size() == 1 ? items.get(0).deepCopy() : items.deepCopy());
            }
        } else if (in instanceof JsonArray list) {
            for (int i = 0; i < list.size(); i++) {
                JsonArray items = named(list.get(i), constants);
                if (items == null) fill(list.get(i), constants);
                else list.set(i, items.size() == 1 ? items.get(0).deepCopy() : items.deepCopy());
            }
        }
    }

    private static JsonArray named(JsonElement e, Map<String, JsonArray> constants) {
        if (!(e instanceof JsonObject o) || o.has("item") || o.has("tag") || !(o.get("constant") instanceof JsonPrimitive id)) return null;
        String name = id.getAsString();
        return constants.get(name.indexOf(':') < 0 ? "minecraft:" + name : name);
    }

    private static void error(String message, int index, ResourceLocation file) {
        LoggerFactory.getLogger("LegacyConnector/1.13.2").error(message, index, file);
    }
}

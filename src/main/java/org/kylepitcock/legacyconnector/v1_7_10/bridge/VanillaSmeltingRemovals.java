package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.FurnaceRecipes;
import org.kylepitcock.legacyconnector.core.ModernSmelting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vanilla smelting results a legacy mod removed from {@code FurnaceRecipes.getSmeltingList()} leave the game, as removing them in 1.7.10
 * did: every vanilla cooking recipe (furnace, blast furnace, smoker, campfire: the variants of 1.7.10's one furnace) whose ingredient
 * takes a removed input is overridden in the generated pack, by a copy whose ingredient lists the inputs that remain, or by a disabled
 * recipe ({@code neoforge:conditions} false) when none remain. A removal after the data packs loaded asks for a reload
 * ({@link #changedSinceGenerate}).
 */
public final class VanillaSmeltingRemovals {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Recipes");
    private static final Gson GSON = new Gson();
    private static volatile Set<String> generated;

    private VanillaSmeltingRemovals() {}

    public static void generate(Map<String, Supplier<byte[]>> out) {
        Set<String> removed;
        try {
            removed = FurnaceRecipes.smelting().mcc$removedVanillaInputs();
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("Removed vanilla smelting inputs could not be read: {}", e.toString());
            return;
        }
        generated = removed;
        if (removed.isEmpty()) return;
        Map<String, JsonObject> files = overrides(ModernSmelting.cooking(), removed);
        for (var e : files.entrySet()) {
            byte[] bytes = GSON.toJson(e.getValue()).getBytes(StandardCharsets.UTF_8);
            out.put(e.getKey(), () -> bytes);
        }
        LOG.info("Legacy mods removed vanilla smelting of {}: {} cooking recipe(s) overridden", removed, files.size());
    }

    /** Whether the removed vanilla smelting inputs changed since the pack was generated. */
    public static boolean changedSinceGenerate() {
        Set<String> last = generated;
        if (last == null) return false;
        try {
            return !FurnaceRecipes.smelting().mcc$removedVanillaInputs().equals(last);
        } catch (RuntimeException | LinkageError e) {
            return false; // looked at again on the next check
        }
    }

    /** The pack files (path to recipe json) that take the {@code removed} item ids out of {@code recipes}. */
    static Map<String, JsonObject> overrides(List<ModernSmelting.Cooking> recipes, Set<String> removed) {
        Map<String, JsonObject> out = new LinkedHashMap<>();
        for (ModernSmelting.Cooking recipe : recipes) {
            if (recipe.inputs().stream().noneMatch(removed::contains)) continue;
            List<String> remaining = new ArrayList<>();
            for (String id : recipe.inputs()) if (!removed.contains(id) && !remaining.contains(id)) remaining.add(id);
            JsonObject json;
            if (remaining.isEmpty()) {
                json = disabled();
            } else {
                json = recipe.json().deepCopy();
                JsonArray ingredient = new JsonArray();
                for (String id : remaining) {
                    JsonObject item = new JsonObject();
                    item.addProperty("item", id);
                    ingredient.add(item);
                }
                json.add("ingredient", ingredient);
            }
            out.put("data/" + recipe.id().getNamespace() + "/recipe/" + recipe.id().getPath() + ".json", json);
        }
        return out;
    }

    private static JsonObject disabled() {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:false");
        JsonArray conditions = new JsonArray();
        conditions.add(condition);
        JsonObject json = new JsonObject();
        json.add("neoforge:conditions", conditions);
        return json;
    }
}

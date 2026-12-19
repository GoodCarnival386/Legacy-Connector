package org.kylepitcock.legacyconnector.core.scripts;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.core.scripts.ScriptParser.Alt;
import org.kylepitcock.legacyconnector.core.scripts.ScriptParser.Item;
import org.kylepitcock.legacyconnector.core.scripts.ScriptParser.ListV;
import org.kylepitcock.legacyconnector.core.scripts.ScriptParser.Null;
import org.kylepitcock.legacyconnector.core.scripts.ScriptParser.Ore;
import org.kylepitcock.legacyconnector.core.scripts.ScriptParser.Value;

/**
 * The recipe JSON and the removal rules that legacy script statements become. Shared by the data path ({@link LegacyScripts}) and the
 * KubeJS runtime ({@code compat/kubejs}), so a script gives the same recipes whichever path runs it.
 */
public final class ScriptRecipeJson {
    private ScriptRecipeJson() {}

    /** Item and ore lookups: in the game {@link #game(String)}; tests pass their own. */
    public interface Items {
        /** The modern item id of a script item ({@code mod:name}, meta), or null when nothing has that name. */
        String modernId(String name, int meta);

        /** The item tag an ore dictionary name became. */
        ResourceLocation tag(String ore);
    }

    /** Lookups as the game resolves them for a script of {@code version} ("1.7.10" or "1.12.2"). */
    public static Items game(String version) {
        return new Items() {
            @Override public String modernId(String name, int meta) { return ItemLookup.modernId(name, meta, version); }
            @Override public ResourceLocation tag(String ore) { return LegacyScripts.tagFor(ore); }
        };
    }

    /** A recipe path below {@code legacyconnector:scripts/}: the script's path without extension, then the recipe name. */
    public static String recipePath(String file, String name) {
        return (file.replaceAll("\\.(zs|groovy)$", "") + "/" + name).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
    }

    public static JsonObject shaped(Items items, Value output, List<Value> grid) {
        List<List<Value>> rows = new ArrayList<>();
        int width = 0;
        for (Value row : grid) {
            List<Value> cells = row instanceof ListV l ? l.items() : List.of(row);
            rows.add(cells);
            width = Math.max(width, cells.size());
        }
        Map<String, Character> symbols = new LinkedHashMap<>();
        JsonObject key = new JsonObject();
        JsonArray pattern = new JsonArray();
        for (List<Value> cells : rows) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < width; i++) {
                Value cell = i < cells.size() ? cells.get(i) : new Null();
                if (cell instanceof Null) {
                    line.append(' ');
                    continue;
                }
                String sig = cell.toString();
                Character ch = symbols.get(sig);
                if (ch == null) {
                    ch = (char) ('A' + symbols.size());
                    symbols.put(sig, ch);
                    key.add(String.valueOf(ch), ingredient(items, cell));
                }
                line.append(ch);
            }
            pattern.add(line.toString());
        }
        JsonObject j = new JsonObject();
        j.addProperty("type", "minecraft:crafting_shaped");
        j.addProperty("category", "misc");
        j.add("pattern", pattern);
        j.add("key", key);
        j.add("result", result(items, output));
        return j;
    }

    public static JsonObject shapeless(Items items, Value output, List<Value> inputs) {
        JsonArray ingredients = new JsonArray();
        for (Value v : inputs) {
            int count = v instanceof Item i ? Math.max(1, i.count()) : v instanceof Ore o ? Math.max(1, o.count()) : 1;
            JsonElement ing = ingredient(items, v);
            for (int k = 0; k < count; k++) ingredients.add(ing);
        }
        JsonObject j = new JsonObject();
        j.addProperty("type", "minecraft:crafting_shapeless");
        j.addProperty("category", "misc");
        j.add("ingredients", ingredients);
        j.add("result", result(items, output));
        return j;
    }

    public static JsonObject smelting(Items items, Value output, Value input, float xp) {
        JsonObject j = new JsonObject();
        j.addProperty("type", "minecraft:smelting");
        j.add("ingredient", ingredient(items, input));
        j.add("result", result(items, output));
        j.addProperty("experience", xp);
        j.addProperty("cookingtime", 200);
        return j;
    }

    public static JsonElement ingredient(Items items, Value v) {
        if (v instanceof Ore o) {
            JsonObject j = new JsonObject();
            j.addProperty("tag", items.tag(o.name()).toString());
            return j;
        }
        if (v instanceof Alt alt) {
            JsonArray arr = new JsonArray();
            for (Value x : alt.options()) {
                JsonElement e = ingredient(items, x);
                if (e.isJsonArray()) e.getAsJsonArray().forEach(arr::add);
                else arr.add(e);
            }
            return arr;
        }
        List<String> ids = itemIds(items, v);
        if (ids.isEmpty()) throw new IllegalArgumentException("unknown item " + describe(v));
        if (ids.size() == 1) {
            JsonObject j = new JsonObject();
            j.addProperty("item", ids.get(0));
            return j;
        }
        JsonArray arr = new JsonArray();
        for (String id : ids) {
            JsonObject j = new JsonObject();
            j.addProperty("item", id);
            arr.add(j);
        }
        return arr;
    }

    public static JsonObject result(Items items, Value v) {
        if (!(v instanceof Item i)) throw new IllegalArgumentException("the result is not an item: " + describe(v));
        List<String> ids = itemIds(items, i);
        if (ids.isEmpty()) throw new IllegalArgumentException("unknown item " + i.name());
        JsonObject j = new JsonObject();
        j.addProperty("id", ids.get(0));
        j.addProperty("count", Math.max(1, i.count()));
        return j;
    }

    /** Modern item ids for a value: an item, alternatives, a list. */
    public static List<String> itemIds(Items items, Value v) {
        List<String> out = new ArrayList<>();
        if (v instanceof Item i) {
            String id = items.modernId(i.name(), i.meta());
            if (id != null) out.add(id);
        } else if (v instanceof Alt alt) {
            for (Value x : alt.options()) out.addAll(itemIds(items, x));
        } else if (v instanceof ListV l) {
            for (Value x : l.items()) out.addAll(itemIds(items, x));
        }
        return out;
    }

    public static String describe(Value v) {
        return v instanceof Item i ? "<" + i.name() + (i.meta() > 0 ? ":" + i.meta() : "") + ">" : v.toString();
    }

    // ------------------------------------------------------------------ removals

    /** What a set of scripts removed from the recipe list (the scripts' own recipes, {@code legacyconnector:scripts/...}, stay). */
    public record Removals(Set<String> outputsCrafting, Set<String> outputsSmelting, Set<String> inputsSmelting, Set<ResourceLocation> ids,
                           Set<String> modsCrafting, boolean allCrafting) {
        public static Removals empty() {
            return new Removals(new LinkedHashSet<>(), new LinkedHashSet<>(), new LinkedHashSet<>(), new LinkedHashSet<>(), new LinkedHashSet<>(),
                    false);
        }

        public Removals withAllCrafting(boolean all) {
            return new Removals(outputsCrafting, outputsSmelting, inputsSmelting, ids, modsCrafting, all);
        }

        public boolean isEmpty() {
            return !allCrafting && outputsCrafting.isEmpty() && outputsSmelting.isEmpty() && inputsSmelting.isEmpty() && ids.isEmpty()
                    && modsCrafting.isEmpty();
        }
    }

    /** True when {@code r} removes the recipe {@code id} with the JSON {@code json}. */
    public static boolean removes(Removals r, ResourceLocation id, JsonElement json) {
        if (id.getNamespace().equals("legacyconnector") && id.getPath().startsWith("scripts/")) return false;
        if (r.ids().contains(id)) return true;
        if (json == null || !json.isJsonObject()) return false;
        JsonObject o = json.getAsJsonObject();
        String type = o.has("type") && o.get("type").isJsonPrimitive() ? o.get("type").getAsString() : "";
        String output = resultId(o);
        boolean crafting = type.startsWith("minecraft:crafting_") && !type.equals("minecraft:crafting_special_repairitem");
        if (crafting && (r.allCrafting() || output != null && r.outputsCrafting().contains(output)
                || r.modsCrafting().contains(id.getNamespace()))) return true;
        if (type.equals("minecraft:smelting")) {
            if (output != null && r.outputsSmelting().contains(output)) return true;
            if (o.has("ingredient")) for (String in : ingredientIds(o.get("ingredient"))) if (r.inputsSmelting().contains(in)) return true;
        }
        return false;
    }

    private static String resultId(JsonObject o) {
        if (!o.has("result")) return null;
        JsonElement res = o.get("result");
        if (res.isJsonPrimitive()) return res.getAsString();
        if (res.isJsonObject()) {
            JsonObject ro = res.getAsJsonObject();
            if (ro.has("id")) return ro.get("id").getAsString();
            if (ro.has("item")) return ro.get("item").getAsString();
        }
        return null;
    }

    private static List<String> ingredientIds(JsonElement e) {
        List<String> out = new ArrayList<>();
        if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) out.addAll(ingredientIds(x));
        else if (e.isJsonObject() && e.getAsJsonObject().has("item")) out.add(e.getAsJsonObject().get("item").getAsString());
        return out;
    }
}

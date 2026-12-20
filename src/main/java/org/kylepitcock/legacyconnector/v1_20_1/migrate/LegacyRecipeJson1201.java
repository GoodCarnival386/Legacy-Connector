package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * The recipe JSON a legacy (1.16.5-1.20.1) mod's hook on {@code RecipeManager.apply} reads and edits, in its own version's shape.
 *
 * <p>The loader turns a legacy jar's recipe files into 1.21.1's shape (an item stack result is {@code {"id": ...}}, Forge's {@code forge:} tags are
 * NeoForge's {@code c:} tags), and other mods' recipes are 1.21.1 files anyway. A legacy mod that unifies or rewrites recipes before they are parsed
 * looked for {@code "item"} and {@code forge:} tags and found none. The loader rewrites such a hook (an injector into {@code RecipeManager.apply} whose
 * handler takes the recipe map) to call {@link #enter} on entry, which hands it a {@link View} of the recipes in the 1.20.1 shape, and {@link #exit}
 * before it returns, which puts back what the hook changed: an entry it added or edited goes through the loader's own legacy-to-1.21.1 recipe
 * conversion, an entry it removed leaves the real map, and an entry it left alone keeps its 1.21.1 JSON exactly.
 */
public final class LegacyRecipeJson1201 {
    private LegacyRecipeJson1201() {}

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    /** {@code -Dlegacyconnector.legacyRecipeView=false}: legacy hooks get the 1.21.1 recipes as they are (for comparing runs). */
    private static final boolean ENABLED = !"false".equals(org.kylepitcock.legacyconnector.core.flags.Flags.LEGACY_RECIPE_VIEW.get());

    /** The recipes in the legacy shape, with the real map and what each entry looked like when the hook got it. */
    public static final class View extends HashMap<ResourceLocation, JsonElement> {
        private final Map<ResourceLocation, JsonElement> real;
        private final Map<ResourceLocation, Long> before = new HashMap<>();
        private boolean committed;

        View(Map<ResourceLocation, JsonElement> real) {
            super(Math.max(16, real.size() * 4 / 3 + 1));
            this.real = real;
            for (Map.Entry<ResourceLocation, JsonElement> e : real.entrySet()) {
                JsonElement legacy = toLegacy(e.getValue());
                put(e.getKey(), legacy);
                before.put(e.getKey(), fingerprint(legacy));
            }
        }

        /** Puts what the hook changed back into the real map (once; the hook's later returns find nothing more to do). */
        void commit() {
            if (committed) return;
            committed = true;
            real.keySet().removeIf(id -> !containsKey(id));
            for (Map.Entry<ResourceLocation, JsonElement> e : entrySet()) {
                Long was = before.get(e.getKey());
                if (was != null && was == fingerprint(e.getValue())) continue;
                real.put(e.getKey(), toModern(e.getKey(), settle(e.getValue(), real.get(e.getKey()))));
            }
        }
    }

    /** Called on entry of a legacy recipe hook with its recipe map: the map it works on from there. */
    @SuppressWarnings("unchecked")
    public static Map<ResourceLocation, JsonElement> enter(Map<ResourceLocation, JsonElement> recipes) {
        if (recipes == null || recipes instanceof View || !ENABLED) return recipes;
        try {
            return new View(recipes);
        } catch (RuntimeException e) {
            return recipes; // a map the view cannot copy (a mod's own read-only one): the hook sees it as it is
        }
    }

    /** Called before the hook returns, with the map {@link #enter} gave it. */
    public static void exit(Map<?, ?> recipes) {
        if (recipes instanceof View view) view.commit();
    }

    private static long fingerprint(JsonElement json) {
        String s = json == null ? "" : GSON.toJson(json);
        return ((long) s.hashCode() << 32) ^ s.length();
    }

    // ---- 1.21.1 -> 1.20.1 ---------------------------------------------------------------------------------------------------------------------

    /**
     * The 1.20.1 shape of a 1.21.1 recipe: a new tree where something changed, the same object where nothing did. An item stack keeps its
     * {@code id} and gets the 1.20.1 {@code item} beside it: 1.20.1 code read a result either way (vanilla's and Forge's JSON readers took
     * {@code item}, recipe codecs built on 1.20.1's {@code ItemStack.CODEC} and its look-alikes took {@code id}), and a hook hands the JSON to
     * the recipe's own 1.20.1 reader, whichever it is. {@link #settle} picks the one a hook changed.
     */
    static JsonElement toLegacy(JsonElement json) {
        if (json instanceof JsonObject o) {
            JsonObject copy = null;
            boolean stack = isItemStack(o);
            boolean addItem = stack && !o.has("item");
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                JsonElement value = e.getKey().equals("tag") && e.getValue() instanceof JsonPrimitive p && p.isString()
                        ? legacyTag(p) : toLegacy(e.getValue());
                boolean alias = addItem && e.getKey().equals("id");
                if (copy == null && (value != e.getValue() || alias)) {
                    copy = new JsonObject();
                    for (Map.Entry<String, JsonElement> earlier : o.entrySet()) {
                        if (earlier.getKey().equals(e.getKey())) break;
                        copy.add(earlier.getKey(), earlier.getValue());
                    }
                }
                if (copy != null) copy.add(e.getKey(), value);
                if (alias) copy.add("item", value);
            }
            return copy != null ? copy : o;
        }
        if (json instanceof JsonArray a) {
            JsonArray copy = null;
            for (int i = 0; i < a.size(); i++) {
                JsonElement value = toLegacy(a.get(i));
                if (copy == null && value != a.get(i)) {
                    copy = new JsonArray();
                    for (int j = 0; j < i; j++) copy.add(a.get(j));
                }
                if (copy != null) copy.add(value);
            }
            return copy != null ? copy : a;
        }
        return json;
    }

    /**
     * A changed entry with one key per item stack. Where {@code item} and {@code id} differ, the one the hook changed wins: the one that no longer
     * matches the {@code id} at the same place of the recipe the hook was given ({@code original}); otherwise {@code item}. A stack that was a stack in
     * the original recipe gets the winner under {@code id}, its 1.21.1 key (the loader's conversion renames {@code item} only for the recipe types it
     * knows, and a codec-based reader needs {@code id}), also when the hook put a whole new {@code {"item": ...}} object there; a stack the hook
     * added keeps {@code item} for the conversion. A new tree where something changed, the same object where nothing did (the view shares unchanged
     * parts with the real map).
     */
    static JsonElement settle(JsonElement legacy, JsonElement original) {
        if (legacy instanceof JsonObject o) {
            JsonObject before = original instanceof JsonObject b ? b : null;
            boolean wasStack = before != null && isItemStack(before);
            String item = o.get("item") instanceof JsonPrimitive i && i.isString() ? i.getAsString() : null;
            String id = o.get("id") instanceof JsonPrimitive i && i.isString() ? i.getAsString() : null;
            if (item != null && (id != null || wasStack) && stackKeysOnly(o)) {
                String was = wasStack ? before.get("id").getAsString() : null;
                String winner = id != null && !item.equals(id) && item.equals(was) ? id : item;
                String key = wasStack ? "id" : "item";
                JsonObject copy = new JsonObject();
                boolean placed = false;
                for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                    if (e.getKey().equals("item") || e.getKey().equals("id")) {
                        if (!placed) copy.addProperty(key, winner);
                        placed = true;
                    } else {
                        copy.add(e.getKey(), e.getValue());
                    }
                }
                return copy;
            }
            JsonObject copy = null;
            for (Map.Entry<String, JsonElement> e : o.entrySet()) {
                String key = e.getKey();
                JsonElement value = settle(e.getValue(), before == null ? null : before.get(key));
                if (copy == null && value != e.getValue()) {
                    copy = new JsonObject();
                    for (Map.Entry<String, JsonElement> earlier : o.entrySet()) {
                        if (earlier.getKey().equals(key)) break;
                        copy.add(earlier.getKey(), earlier.getValue());
                    }
                }
                if (copy != null) copy.add(key, value);
            }
            return copy != null ? copy : o;
        }
        if (legacy instanceof JsonArray a) {
            JsonArray before = original instanceof JsonArray b ? b : null;
            JsonArray copy = null;
            for (int i = 0; i < a.size(); i++) {
                JsonElement value = settle(a.get(i), before != null && i < before.size() ? before.get(i) : null);
                if (copy == null && value != a.get(i)) {
                    copy = new JsonArray();
                    for (int j = 0; j < i; j++) copy.add(a.get(j));
                }
                if (copy != null) copy.add(value);
            }
            return copy != null ? copy : a;
        }
        return legacy;
    }

    /**
     * A 1.21.1 item stack: an {@code id} string next to nothing but {@code count} and {@code components}, and the 1.20.1 {@code item} and {@code nbt}
     * the layer's alias adds beside them ({@code RecipeCompat.addLegacyResultKeys}).
     */
    private static boolean isItemStack(JsonObject o) {
        if (!(o.get("id") instanceof JsonPrimitive id) || !id.isString()) return false;
        for (String key : o.keySet()) {
            if (!key.equals("id") && !key.equals("count") && !key.equals("components") && !key.equals("item") && !key.equals("nbt")) return false;
        }
        return !o.has("item") || o.get("item") instanceof JsonPrimitive item && item.isString();
    }

    /** Only the keys an item stack has, in either version: {@code item}/{@code id}, {@code count}, {@code nbt}, {@code components}. */
    private static boolean stackKeysOnly(JsonObject o) {
        for (String key : o.keySet()) {
            if (!key.equals("id") && !key.equals("count") && !key.equals("components") && !key.equals("item") && !key.equals("nbt")) return false;
        }
        return true;
    }

    /** A {@code c:} tag back to the {@code forge:} tag the loader maps to it, when there is one; otherwise unchanged. */
    private static JsonElement legacyTag(JsonPrimitive tag) {
        String s = tag.getAsString();
        if (!s.startsWith("c:")) return tag;
        String forge = "forge:" + s.substring(2);
        return forge(forge).equals(s) ? new JsonPrimitive(forge) : tag;
    }

    // ---- 1.20.1 -> 1.21.1 (the loader's converter) --------------------------------------------------------------------------------------------

    private static volatile boolean looked;
    private static MethodHandle convert;
    private static MethodHandle mapTag;
    private static Class<?> statsClass;

    private static void lookUp() {
        if (looked) return;
        synchronized (LegacyRecipeJson1201.class) {
            if (looked) return;
            try {
                Class<?> c = Class.forName("org.kylepitcock.legacyconnector.loader.resource.DataConverter1201", true, LegacyRecipeJson1201.class.getClassLoader());
                statsClass = Class.forName(c.getName() + "$Stats", true, c.getClassLoader());
                convert = MethodHandles.publicLookup().findStatic(c, "convert", MethodType.methodType(List.class, String.class, byte[].class, statsClass));
                mapTag = MethodHandles.publicLookup().findStatic(c, "mapTag", MethodType.methodType(String.class, String.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                convert = null; // no loader: changed entries go back as the hook left them
                mapTag = null;
            }
            looked = true;
        }
    }

    private static String forge(String tag) {
        lookUp();
        if (mapTag == null) return tag;
        try {
            return (String) mapTag.invoke(tag);
        } catch (Throwable t) {
            return tag;
        }
    }

    /** An entry the hook added or changed, converted the way the loader converts a legacy jar's recipe file. */
    static JsonElement toModern(ResourceLocation id, JsonElement legacy) {
        lookUp();
        if (convert == null || legacy == null) return legacy;
        String path = "data/" + id.getNamespace() + "/recipes/" + id.getPath() + ".json";
        try {
            Object stats = statsClass.getConstructor().newInstance();
            List<?> out = (List<?>) convert.invoke(path, GSON.toJson(legacy).getBytes(StandardCharsets.UTF_8), stats);
            for (Object o : out) {
                var record = o.getClass();
                String outPath = (String) record.getMethod("path").invoke(o);
                if (!outPath.endsWith(".json") || !outPath.contains("/recipe")) continue;
                byte[] data = (byte[]) record.getMethod("data").invoke(o);
                return JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
            }
            return legacy;
        } catch (Throwable t) {
            return legacy;
        }
    }
}

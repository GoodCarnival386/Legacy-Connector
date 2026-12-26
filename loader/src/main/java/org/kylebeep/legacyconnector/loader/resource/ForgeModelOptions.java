package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Model files that use Forge's own model loaders by the option names those had up to 1.18.2 (Forge 1.19.2 still took them, but for the hands; 1.20.1 and NeoForge do not):
 * the file is rewritten to today's names before the 1.20.1 conversion ({@code DataConverter1201}) renames the loaders. Names and defaults were read from
 * the loaders of Forge 36.2.42, 40.3.12 and 43.5.2.
 * <ul>
 * <li>{@code forge:obj}: {@code detectCullableFaces} is {@code automatic_culling}, {@code diffuseLighting} (default <b>false</b> up to 1.18.2) is
 * {@code shade_quads} (default <b>true</b>), {@code flip-v} is {@code flip_v}, {@code ambientToFullbright} is {@code emissive_ambient},
 * {@code materialLibraryOverride} is {@code mtl_override};</li>
 * <li>{@code forge:bucket}: {@code flipGas}, {@code coverIsMask}, {@code applyFluidLuminosity} are {@code flip_gas}, {@code cover_is_mask},
 * {@code apply_fluid_luminosity}. {@code applyTint} has no successor: the fluid is always tinted;</li>
 * <li>{@code forge:item-layers}: {@code fullbright_layers} (and 1.19.2's {@code emissive_layers}), a list of layer numbers, is {@code neoforge_data}
 * with full light for each of them;</li>
 * <li>{@code forge:separate-perspective}: the hands were {@code first_person_left_hand}, now {@code firstperson_lefthand}, and so on. Forge 1.19.2 no
 * longer took these: a model of that version that has them shows its base, and is left as it is.</li>
 * </ul>
 * An old name wins over a new one beside it, as in Forge 1.19.2.
 */
public final class ForgeModelOptions {
    private ForgeModelOptions() {}

    private static final Map<String, String> OBJ = Map.of(
            "detectCullableFaces", "automatic_culling",
            "diffuseLighting", "shade_quads",
            "flip-v", "flip_v",
            "ambientToFullbright", "emissive_ambient",
            "materialLibraryOverride", "mtl_override");
    private static final Map<String, String> BUCKET = Map.of(
            "flipGas", "flip_gas",
            "coverIsMask", "cover_is_mask",
            "applyFluidLuminosity", "apply_fluid_luminosity");
    private static final Map<String, String> HANDS = Map.of(
            "third_person_left_hand", "thirdperson_lefthand",
            "third_person_right_hand", "thirdperson_righthand",
            "first_person_left_hand", "firstperson_lefthand",
            "first_person_right_hand", "firstperson_righthand");

    /**
     * Every model file of the jar's resources, rewritten when it uses one of these loaders by its old names; the others as they are.
     *
     * @param upTo1182 the jar is for 1.18.2 or older: an OBJ model that says nothing about it is drawn without shading, and the hands have their old names
     */
    public static Map<String, byte[]> convertAll(Map<String, byte[]> entries, DataConverter1201.Stats stats, boolean upTo1182) {
        Map<String, byte[]> out = new LinkedHashMap<>(entries.size());
        for (Map.Entry<String, byte[]> e : entries.entrySet()) {
            String path = e.getKey();
            byte[] data = e.getValue();
            if (path.startsWith("assets/") && path.contains("/models/") && path.endsWith(".json")) {
                byte[] converted = convert(data, upTo1182);
                if (converted != data) {
                    stats.add("forge_model_options");
                    data = converted;
                }
            }
            out.put(path, data);
        }
        return out;
    }

    /** One model file under today's option names, or the same array when there is nothing to change. */
    static byte[] convert(byte[] data, boolean upTo1182) {
        String text = new String(data, StandardCharsets.UTF_8);
        if (!text.contains("\"loader\"") || !text.contains("forge:")) return data;
        JsonElement root;
        try {
            root = JsonParser.parseString(text);
        } catch (RuntimeException e) {
            return data;
        }
        if (!(root instanceof JsonObject model) || !convert(model, upTo1182)) return data;
        return new Gson().toJson(model).getBytes(StandardCharsets.UTF_8);
    }

    /** Rewrites a model object in place, and the models nested in it (layers, parts, perspectives or a mod's own loader); true when anything changed. */
    static boolean convert(JsonObject model, boolean upTo1182) {
        boolean changed = false;
        for (Map.Entry<String, JsonElement> e : model.entrySet()) changed |= convertNested(e.getValue(), upTo1182);
        if (!(model.get("loader") instanceof JsonPrimitive p) || !p.isString()) return changed;
        switch (p.getAsString()) {
            case "forge:obj" -> {
                changed |= rename(model, OBJ);
                if (upTo1182 && !model.has("shade_quads")) {
                    model.addProperty("shade_quads", false);
                    changed = true;
                }
            }
            case "forge:bucket", "forge:fluid_container" -> changed |= rename(model, BUCKET);
            case "forge:item-layers", "forge:item_layers" -> changed |= fullbright(model);
            case "forge:separate-perspective", "forge:separate-transforms", "forge:separate_transforms" -> {
                if (upTo1182 && model.get("perspectives") instanceof JsonObject perspectives) changed |= rename(perspectives, HANDS);
            }
            default -> { }
        }
        return changed;
    }

    private static boolean convertNested(JsonElement element, boolean upTo1182) {
        if (element instanceof JsonObject object) return convert(object, upTo1182);
        boolean any = false;
        if (element instanceof JsonArray array) for (JsonElement e : array) any |= convertNested(e, upTo1182);
        return any;
    }

    private static boolean rename(JsonObject object, Map<String, String> names) {
        boolean any = false;
        for (Map.Entry<String, String> name : names.entrySet()) {
            JsonElement value = object.remove(name.getKey());
            if (value == null) continue;
            object.add(name.getValue(), value);
            any = true;
        }
        return any;
    }

    private static boolean fullbright(JsonObject model) {
        boolean any = false;
        for (String key : new String[] {"emissive_layers", "fullbright_layers"}) {
            if (!(model.get(key) instanceof JsonArray numbers)) continue;
            model.remove(key);
            any = true;
            JsonObject layers = child(child(model, "neoforge_data"), "layers");
            for (JsonElement number : numbers) {
                JsonObject light = child(layers, Integer.toString(number.getAsInt()));
                light.addProperty("block_light", 15);
                light.addProperty("sky_light", 15);
            }
        }
        return any;
    }

    private static JsonObject child(JsonObject parent, String key) {
        if (parent.get(key) instanceof JsonObject there) return there;
        JsonObject made = new JsonObject();
        parent.add(key, made);
        return made;
    }
}

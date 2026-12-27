package org.kylebeep.legacyconnector.compat.kubejs.old;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.SizedIngredientWrapper;
import dev.latvian.mods.kubejs.fluid.FluidWrapper;
import dev.latvian.mods.kubejs.recipe.KubeRecipe;
import dev.latvian.mods.kubejs.util.RegistryAccessContainer;
import dev.latvian.mods.rhino.Context;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** The table compat/kubejs/recipe-types.json: calls of old recipe add-ons as the JSON of the recipe type, where no add-on for 1.21.1 is installed. */
final class RecipeForms {
    /** The recipes made here, for the calls after them. */
    private static final Map<KubeRecipe, JsonObject> MADE = Collections.synchronizedMap(new WeakHashMap<>());
    private static JsonObject table;

    private final OldHost host;
    private final Context cx;

    RecipeForms(OldHost host, Context cx) {
        this.host = host;
        this.cx = cx;
    }

    static synchronized JsonObject get(String id) {
        if (table == null) {
            try (InputStream in = RecipeForms.class.getResourceAsStream("/legacyconnector/compat/kubejs/recipe-types.json")) {
                table = in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (IOException e) {
                table = new JsonObject();
            }
        }
        if (!(table.get(id) instanceof JsonObject form)) return null;
        JsonObject out = form.deepCopy();
        out.addProperty("type", id);
        return out;
    }

    JsonObject json(JsonObject form, Object[] args) {
        JsonObject json = new JsonObject();
        json.add("type", form.get("type"));
        if (form.get("with") instanceof JsonObject with) with.asMap().forEach(json::add);
        JsonArray names = form.getAsJsonArray("args");
        for (int i = 0; i < names.size() && i < args.length; i++) {
            String[] arg = names.get(i).getAsString().split(":");
            json.add(arg[0], value(arg[1], args[i]));
        }
        return json;
    }

    private JsonElement value(String kind, Object o) {
        return switch (kind) {
            case "result" -> result(o);
            case "sized" -> encode(SizedIngredient.FLAT_CODEC, SizedIngredientWrapper.wrap(cx, OldScripts.ingredient(cx, o)));
            case "ingredient" -> ingredient(o);
            case "results", "ingredients" -> {
                JsonArray out = new JsonArray();
                for (Object e : host.list(o)) {
                    if (kind.equals("results")) {
                        out.add(result(e));
                        continue;
                    }
                    JsonElement in = ingredient(e);
                    int count = in instanceof JsonObject && !(OldValues.unwrap(e) instanceof FluidStack)
                            ? SizedIngredientWrapper.wrap(cx, OldScripts.ingredient(cx, e)).count() : 1;
                    for (int i = 0; i < count; i++) out.add(in.deepCopy());
                }
                yield out;
            }
            case "keys" -> {
                JsonObject out = new JsonObject();
                if (o instanceof Map<?, ?> keys) keys.forEach((k, v) -> out.add(String.valueOf(k), ingredient(v)));
                yield out;
            }
            case "steps" -> {  // recipes made for this one, not recipes of their own
                JsonArray out = new JsonArray();
                for (Object e : host.list(o)) {
                    if (!(OldValues.unwrap(e) instanceof KubeRecipe step)) continue;
                    out.add(step.json.deepCopy());
                    step.newRecipe = false;
                }
                yield out;
            }
            default -> host.plainJson(cx, o);
        };
    }

    private <T> JsonElement encode(com.mojang.serialization.Codec<T> codec, T value) {
        return codec.encodeStart(RegistryAccessContainer.of(cx).json(), value).getOrThrow();
    }

    private JsonElement ingredient(Object o) {
        if (OldValues.unwrap(o) instanceof FluidStack f) return encode(SizedFluidIngredient.FLAT_CODEC, SizedFluidIngredient.of(f));
        return host.ingredientJson(cx, o);
    }

    private JsonElement result(Object o) {
        Object v = OldValues.unwrap(o);
        if (v instanceof FluidStack f) return encode(FluidStack.CODEC, f);
        if (v instanceof Chanced c) {
            JsonElement json = encode(ItemStack.CODEC, c.item());
            json.getAsJsonObject().addProperty("chance", c.chance());
            return json;
        }
        return encode(ItemStack.CODEC, dev.latvian.mods.kubejs.plugin.builtin.wrapper.ItemWrapper.wrap(cx, OldValues.item(cx, o)));
    }

    static void made(KubeRecipe recipe, JsonObject form) {
        if (recipe != null) MADE.put(recipe, form);
    }

    /** {@code .heated()} and the like after such a recipe; false when it is not one of its calls. */
    static boolean then(OldHost host, Context cx, KubeRecipe recipe, String name, Object[] args) {
        JsonObject form = MADE.get(recipe);
        JsonElement what = form == null ? null : form.getAsJsonObject("then").get(name);
        if (what == null) return false;
        if (what instanceof JsonObject o) o.asMap().forEach(recipe.json::add);
        else {
            String[] key = what.getAsString().split(":");
            recipe.json.add(key[0], new RecipeForms(host, cx).value(key.length > 1 ? key[1] : "value", args.length == 0 ? Boolean.TRUE : args[0]));
        }
        recipe.save();
        return true;
    }
}

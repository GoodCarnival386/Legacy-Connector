package org.kylepitcock.legacyconnector.core.pack;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MigrateContext;

/**
 * A modern stack as recipe JSON. Enchantments are data since 1.21: the registries a data pack is generated with may have none, or those of
 * the world before, and the whole recipe was lost with them (a mod's tool that is crafted enchanted). They are written by name here.
 */
public final class RecipeStacks {
    private RecipeStacks() {}

    /** The result JSON of {@code stack} (item, count, components). */
    public static JsonElement encode(ItemStack stack) {
        ItemStack plain = stack.copy();
        JsonObject named = new JsonObject();
        for (DataComponentType<ItemEnchantments> type : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
            ItemEnchantments enchantments = plain.get(type);
            if (enchantments == null || enchantments.isEmpty()) continue;
            named.add(String.valueOf(BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type)), byName(enchantments));
            plain.set(type, ItemEnchantments.EMPTY);
        }
        JsonElement json = ItemStack.CODEC.encodeStart(ops(), plain).getOrThrow();
        if (named.isEmpty()) return json;
        JsonObject out = json.getAsJsonObject();
        JsonObject components = out.has("components") ? out.getAsJsonObject("components") : new JsonObject();
        // the emptied component was written too, or left out where empty is the item's default
        named.entrySet().forEach(e -> components.add(e.getKey(), e.getValue()));
        out.add("components", components);
        return out;
    }

    /** JSON with the registries of the world being loaded or running, else the built-in ones. */
    public static RegistryOps<JsonElement> ops() {
        return RegistryOps.create(JsonOps.INSTANCE, MigrateContext.registries());
    }

    private static JsonObject byName(ItemEnchantments enchantments) {
        JsonObject levels = new JsonObject();
        for (var e : enchantments.entrySet()) {
            e.getKey().unwrapKey().ifPresent(key -> levels.addProperty(key.location().toString(), e.getIntValue()));
        }
        JsonObject out = new JsonObject();
        out.add("levels", levels);
        return out;
    }
}

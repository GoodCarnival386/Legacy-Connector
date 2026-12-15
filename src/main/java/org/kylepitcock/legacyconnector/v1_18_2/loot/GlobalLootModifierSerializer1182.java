package org.kylepitcock.legacyconnector.v1_18_2.loot;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;

/**
 * Forge 1.18.2's {@code GlobalLootModifierSerializer} (Forge 43 replaced it with codecs): the loader renames the class to this one. A registered
 * serializer becomes the map codec of NeoForge's loot modifier registry ({@link #codec()}): the modifier file is read through the mod's
 * {@link #read}, with its {@code conditions} decoded first, as Forge 40 did.
 */
public abstract class GlobalLootModifierSerializer1182<T extends IGlobalLootModifier> {
    private volatile MapCodec<T> codec;

    public GlobalLootModifierSerializer1182() {}

    /** Forge 1.18.2's registry entry methods (the serializer was a {@code ForgeRegistryEntry}): the name goes where every 1.18.2 entry's name goes. */
    public final GlobalLootModifierSerializer1182<T> setRegistryName(ResourceLocation name) {
        org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.setRegistryName(this, name);
        return this;
    }

    public final GlobalLootModifierSerializer1182<T> setRegistryName(String name) {
        org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.setRegistryName(this, name);
        return this;
    }

    public final GlobalLootModifierSerializer1182<T> setRegistryName(String namespace, String path) {
        org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.setRegistryName(this, namespace, path);
        return this;
    }

    public final ResourceLocation getRegistryName() {
        return org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.getRegistryName(this);
    }

    public abstract T read(ResourceLocation location, JsonObject object, LootItemCondition[] conditions);

    public abstract JsonObject write(T instance);

    /** Forge 40's helper for {@link #write}: an object holding the {@code conditions} array. */
    public JsonObject makeConditions(LootItemCondition[] conditions) {
        JsonObject out = new JsonObject();
        JsonArray list = new JsonArray();
        for (LootItemCondition c : conditions) {
            JsonElement e = LootItemCondition.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, c).result().orElse(null);
            if (e != null) list.add(e);
        }
        out.add("conditions", list);
        return out;
    }

    /**
     * Forge's {@code ForgeRegistryEntry.setRegistryName}, typed as this class: Forge 36 mods compiled the call with this return type, which the
     * rows on {@code Object} (1.18.2 stage) do not match.
     */
    public GlobalLootModifierSerializer1182<T> setRegistryName(ResourceLocation name) {
        org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.setRegistryName(this, name);
        return this;
    }

    public GlobalLootModifierSerializer1182<T> setRegistryName(String name) {
        org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.setRegistryName(this, name);
        return this;
    }

    public GlobalLootModifierSerializer1182<T> setRegistryName(String namespace, String path) {
        org.kylepitcock.legacyconnector.v1_18_2.migrate.RegistryNames1182.setRegistryName(this, namespace, path);
        return this;
    }

    /** The codec NeoForge registers for this serializer (one per serializer). */
    public final MapCodec<T> codec() {
        MapCodec<T> c = codec;
        if (c == null) {
            synchronized (this) {
                if (codec == null) codec = Loot1182.codecOf(this);
                c = codec;
            }
        }
        return c;
    }
}

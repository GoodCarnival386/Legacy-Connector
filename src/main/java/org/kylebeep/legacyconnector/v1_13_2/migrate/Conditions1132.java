package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonObject;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.CraftingHelper;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions.IConditionSerializer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Forge 25's recipe conditions of the mods' own: {@code CraftingHelper.register(id, json -> () -> yes or no)}. Forge 28 gave conditions a class with an id, a
 * reader and a writer; an old one becomes such a condition that keeps the JSON object it was read from and asks the mod's function when it is tested.
 */
public final class Conditions1132 {
    private static final Map<ResourceLocation, ConditionSerializer1132> OWN = new ConcurrentHashMap<>();

    private Conditions1132() {}

    /** {@code CraftingHelper.register(ResourceLocation, IConditionSerializer)}: a second one under an id was refused. */
    public static ConditionSerializer1132 register(ResourceLocation id, ConditionSerializer1132 serializer) {
        if (OWN.putIfAbsent(id, serializer) != null) throw new IllegalStateException("Duplicate recipe condition serializer: " + id);
        CraftingHelper.register(new Serializer(id));
        return serializer;
    }

    /** {@code CraftingHelper.getCondition(JsonObject)}: the mods' own as they answer, the game's and the newer ones in the context of the running reload. */
    public static BooleanSupplier getCondition(JsonObject json) {
        ICondition condition = CraftingHelper.getCondition(json);
        return () -> org.kylebeep.legacyconnector.v1_18_2.migrate.Misc1182.testCondition(condition);
    }

    private record Own(ResourceLocation id, JsonObject json, BooleanSupplier answer) implements ICondition {
        @Override
        public boolean test(IContext context) {
            return answer.getAsBoolean();
        }

        @Override
        @SuppressWarnings("unchecked")
        public MapCodec<? extends ICondition> codec() {
            return CraftingHelper.conditionCodecOf(id);
        }
    }

    private record Serializer(ResourceLocation id) implements IConditionSerializer<Own> {
        @Override
        public void write(JsonObject json, Own value) {
            for (var member : value.json().entrySet()) if (!member.getKey().equals("type")) json.add(member.getKey(), member.getValue());
        }

        @Override
        public Own read(JsonObject json) {
            JsonObject whole = json.deepCopy(); // the function was handed the whole object, its type with it
            whole.addProperty("type", id.toString());
            return new Own(id, whole, OWN.get(id).parse(whole));
        }

        @Override
        public ResourceLocation getID() {
            return id;
        }
    }
}

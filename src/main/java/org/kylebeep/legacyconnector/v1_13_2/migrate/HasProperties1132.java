package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyLootSerializer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LootCompat;

/**
 * 1.13.2's loot condition {@code entity_properties}: an entity of the context has every listed property. The loader names it
 * {@code legacyconnector:entity_has_properties} in the tables of 1.13.2 mods, as the game's own condition of the old name reads an entity predicate now.
 */
public record HasProperties1132(List<EntityProperty1132> properties, LootContext.EntityTarget target) implements LootItemCondition {
    public static final LootItemConditionType TYPE = new LootItemConditionType(LootCompat.codec(new Serializer()));

    @Override
    public boolean test(LootContext context) {
        Entity entity = context.getParamOrNull(target.getParam());
        if (entity == null) return false;
        Random random = Calls1132.random(context);
        for (EntityProperty1132 property : properties) {
            if (!property.func_186657_a(random, entity)) return false;
        }
        return true;
    }

    @Override
    public LootItemConditionType getType() {
        return TYPE;
    }

    static final class Serializer implements LegacyLootSerializer<HasProperties1132> {
        @Override
        public void serialize(JsonObject json, HasProperties1132 value, JsonSerializationContext context) {
            JsonObject properties = new JsonObject();
            for (EntityProperty1132 property : value.properties) {
                var serializer = EntityProperties1132.func_186645_a(property);
                properties.add(serializer.func_186649_a().toString(), serializer.func_186650_a(property, context));
            }
            json.add("properties", properties);
            json.addProperty("entity", value.target.getName());
        }

        @Override
        public HasProperties1132 deserialize(JsonObject json, JsonDeserializationContext context) {
            List<EntityProperty1132> properties = new ArrayList<>();
            for (var e : GsonHelper.getAsJsonObject(json, "properties").entrySet()) {
                properties.add(EntityProperties1132.func_186646_a(ResourceLocation.parse(e.getKey())).func_186652_a(e.getValue(), context));
            }
            return new HasProperties1132(List.copyOf(properties), LootContext.EntityTarget.getByName(GsonHelper.getAsString(json, "entity")));
        }
    }
}

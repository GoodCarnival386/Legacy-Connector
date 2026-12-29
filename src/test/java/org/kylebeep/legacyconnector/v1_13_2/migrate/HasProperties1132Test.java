package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import java.util.List;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.loot.LootContext;
import org.junit.jupiter.api.Test;

/** 1.13.2's {@code entity_properties} with a property of a mod's own (Scaling Health's {@code scalinghealth:difficulty}). */
class HasProperties1132Test {
    private record Level(int min) implements EntityProperty1132 {
        @Override
        public boolean func_186657_a(Random random, Entity entity) {
            return true;
        }
    }

    private static final class LevelSerializer extends EntityProperty1132.Serializer<Level> {
        LevelSerializer() {
            super(ResourceLocation.parse("legacyconnector_test:level"), Level.class);
        }

        @Override
        public JsonElement func_186650_a(Level property, JsonSerializationContext context) {
            return new JsonPrimitive(property.min);
        }

        @Override
        public Level func_186652_a(JsonElement json, JsonDeserializationContext context) {
            return new Level(json.getAsInt());
        }
    }

    @Test
    void aModsPropertyIsReadAndWritten() {
        EntityProperties1132.func_186644_a(new LevelSerializer());
        var serializer = new HasProperties1132.Serializer();
        JsonObject json = JsonParser.parseString("{\"properties\":{\"legacyconnector_test:level\":7,\"on_fire\":true},\"entity\":\"attacker\"}").getAsJsonObject();
        HasProperties1132 read = serializer.deserialize(json, null);
        assertEquals(LootContext.EntityTarget.ATTACKER, read.target());
        assertEquals(new Level(7), read.properties().get(0));
        assertEquals(2, read.properties().size());
        JsonObject written = new JsonObject();
        serializer.serialize(written, read, null);
        assertEquals(JsonParser.parseString("{\"properties\":{\"legacyconnector_test:level\":7,\"minecraft:on_fire\":true},\"entity\":\"attacker\"}"), written);
        assertThrows(IllegalArgumentException.class, () -> EntityProperties1132.func_186644_a(new LevelSerializer()), "a name counts once");
    }

    @Test
    void anUnknownPropertyIsAnError() {
        assertThrows(IllegalArgumentException.class, () -> EntityProperties1132.func_186646_a(ResourceLocation.parse("legacyconnector_test:none")));
        assertFalse(new HasProperties1132(List.of(), LootContext.EntityTarget.THIS).properties().iterator().hasNext());
    }
}

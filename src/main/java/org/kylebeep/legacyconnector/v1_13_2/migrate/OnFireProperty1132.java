package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.Entity;

/** 1.13.2's {@code EntityOnFire}, the only property the game had itself. */
public class OnFireProperty1132 implements EntityProperty1132 {
    private final boolean onFire;

    public OnFireProperty1132(boolean onFire) {
        this.onFire = onFire;
    }

    @Override
    public boolean func_186657_a(Random random, Entity entity) {
        return entity.isOnFire() == onFire;
    }

    public static class Serializer extends EntityProperty1132.Serializer<OnFireProperty1132> {
        protected Serializer() {
            super(ResourceLocation.withDefaultNamespace("on_fire"), OnFireProperty1132.class);
        }

        @Override
        public JsonElement func_186650_a(OnFireProperty1132 property, JsonSerializationContext context) {
            return new JsonPrimitive(property.onFire);
        }

        @Override
        public OnFireProperty1132 func_186652_a(JsonElement json, JsonDeserializationContext context) {
            return new OnFireProperty1132(GsonHelper.convertToBoolean(json, "on_fire"));
        }
    }
}

package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonSerializationContext;
import java.util.Random;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * 1.13.2's {@code EntityProperty}: one thing the loot condition {@code entity_properties} asked of an entity (1.14 replaced the properties by an entity
 * predicate). Mods registered their own ({@link EntityProperties1132}); members keep their SRG ids, as 1.14 has no names for them.
 */
public interface EntityProperty1132 {
    /** {@code testProperty}. */
    boolean func_186657_a(Random random, Entity entity);

    /** {@code EntityProperty.Serializer}: the property's name and class, and its JSON. */
    abstract class Serializer<T extends EntityProperty1132> {
        private final ResourceLocation name;
        private final Class<T> type;

        protected Serializer(ResourceLocation name, Class<T> type) {
            this.name = name;
            this.type = type;
        }

        /** {@code getName}. */
        public ResourceLocation func_186649_a() {
            return name;
        }

        /** {@code getPropertyClass}. */
        public Class<T> func_186651_b() {
            return type;
        }

        /** {@code serialize}. */
        public abstract JsonElement func_186650_a(T property, JsonSerializationContext context);

        /** {@code deserialize}. */
        public abstract T func_186652_a(JsonElement json, JsonDeserializationContext context);
    }
}

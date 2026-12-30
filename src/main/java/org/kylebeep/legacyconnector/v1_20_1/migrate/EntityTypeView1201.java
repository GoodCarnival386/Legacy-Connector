package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/**
 * 1.20.1's {@code EntityTypePredicate.TypePredicate} and {@code TagPredicate}, seen on 1.21.1's one record (a holder set: entries, or a tag). The loader
 * turns a mod's {@code instanceof} and casts to the two classes into these tests and views.
 */
public final class EntityTypeView1201 {
    private EntityTypeView1201() {}

    public static final class Type {
        public final EntityType<?> type;

        Type(EntityType<?> type) {
            this.type = type;
        }

        public boolean matches(EntityType<?> other) {
            return type == other;
        }

        public JsonElement serializeToJson() {
            return new JsonPrimitive(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        }
    }

    public static final class Tag {
        public final TagKey<EntityType<?>> tag;

        Tag(TagKey<EntityType<?>> tag) {
            this.tag = tag;
        }

        public boolean matches(EntityType<?> other) {
            return other.is(tag);
        }

        public JsonElement serializeToJson() {
            return new JsonPrimitive("#" + tag.location());
        }
    }

    private static boolean single(Object o) {
        return o instanceof EntityTypePredicate p && p.types().unwrapKey().isEmpty() && p.types().size() == 1;
    }

    public static boolean isType(Object o) {
        return o instanceof Type || single(o);
    }

    public static boolean isTag(Object o) {
        return o instanceof Tag || o instanceof EntityTypePredicate p && p.types().unwrapKey().isPresent();
    }

    public static Type asType(Object o) {
        if (o == null || o instanceof Type) return (Type) o;
        if (single(o)) return new Type(((EntityTypePredicate) o).types().get(0).value());
        throw new ClassCastException(o.getClass().getName() + " is not a TypePredicate");
    }

    public static Tag asTag(Object o) {
        if (o == null || o instanceof Tag) return (Tag) o;
        if (o instanceof EntityTypePredicate p && p.types().unwrapKey().isPresent()) return new Tag(p.types().unwrapKey().get());
        throw new ClassCastException(o.getClass().getName() + " is not a TagPredicate");
    }
}

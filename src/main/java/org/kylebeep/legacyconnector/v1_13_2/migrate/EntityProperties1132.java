package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;

/** 1.13.2's {@code EntityPropertyManager}: the properties the loot condition {@code entity_properties} knows, by name and by class. */
public class EntityProperties1132 {
    // mods load side by side
    private static final Map<ResourceLocation, EntityProperty1132.Serializer<?>> BY_NAME = new ConcurrentHashMap<>();
    private static final Map<Class<?>, EntityProperty1132.Serializer<?>> BY_CLASS = new ConcurrentHashMap<>();

    static {
        func_186644_a(new OnFireProperty1132.Serializer());
    }

    /** {@code registerProperty}. */
    public static void func_186644_a(EntityProperty1132.Serializer<?> serializer) {
        ResourceLocation name = serializer.func_186649_a();
        Class<?> type = serializer.func_186651_b();
        if (BY_NAME.containsKey(name)) throw new IllegalArgumentException("Can't re-register entity property name " + name);
        if (BY_CLASS.containsKey(type)) throw new IllegalArgumentException("Can't re-register entity property class " + type.getName());
        BY_NAME.put(name, serializer);
        BY_CLASS.put(type, serializer);
    }

    /** {@code getSerializerForName}. */
    public static EntityProperty1132.Serializer<?> func_186646_a(ResourceLocation name) {
        EntityProperty1132.Serializer<?> serializer = BY_NAME.get(name);
        if (serializer == null) throw new IllegalArgumentException("Unknown loot entity property '" + name + "'");
        return serializer;
    }

    /** {@code getSerializerFor}. */
    @SuppressWarnings("unchecked")
    public static EntityProperty1132.Serializer<EntityProperty1132> func_186645_a(EntityProperty1132 property) {
        var serializer = (EntityProperty1132.Serializer<EntityProperty1132>) BY_CLASS.get(property.getClass());
        if (serializer == null) throw new IllegalArgumentException("Unknown loot entity property " + property);
        return serializer;
    }
}

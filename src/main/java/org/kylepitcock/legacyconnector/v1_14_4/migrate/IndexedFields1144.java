package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import java.lang.reflect.Field;

/**
 * Forge 28's {@code ObfuscationReflectionHelper.getPrivateValue(class, instance, index)} and {@code setPrivateValue(class, instance, value, index)}: the
 * field is the index-th the class declares. That holds for the classes of mods; a class of the game may declare other fields today, and then a value of
 * another type is refused.
 */
public final class IndexedFields1144 {
    private IndexedFields1144() {}

    private static Field field(Class<?> owner, int index) {
        Field[] fields = owner.getDeclaredFields();
        if (index < 0 || index >= fields.length) throw new IllegalArgumentException(owner.getName() + " has no field #" + index);
        fields[index].setAccessible(true);
        return fields[index];
    }

    public static Object getPrivateValue(Class<?> owner, Object instance, int index) {
        try {
            return field(owner, index).get(instance);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void setPrivateValue(Class<?> owner, Object instance, Object value, int index) {
        try {
            field(owner, index).set(instance, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}

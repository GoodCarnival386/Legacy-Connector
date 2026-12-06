package org.kylepitcock.legacyconnector.compat.mods.ports;

import java.lang.reflect.Field;
import java.util.concurrent.ConcurrentHashMap;

/** Field access for the port-fix hooks, which cannot name the mods' classes at compile time. Lookups are cached per class and name. */
public final class Reflect {
    private static final ConcurrentHashMap<String, Field> FIELDS = new ConcurrentHashMap<>();

    private Reflect() {}

    public static Field field(Class<?> cls, String name) {
        return FIELDS.computeIfAbsent(cls.getName() + '#' + name, k -> {
            for (Class<?> c = cls; c != null; c = c.getSuperclass()) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    return f;
                } catch (NoSuchFieldException e) {
                    // look in the superclass
                }
            }
            throw new IllegalStateException("no field " + name + " in " + cls.getName());
        });
    }

    private static final ConcurrentHashMap<String, java.lang.reflect.Method> METHODS = new ConcurrentHashMap<>();

    /** Calls the instance method {@code name} with one argument of type {@code argType}, looked up in the class hierarchy. */
    public static Object call(Object self, String name, Class<?> argType, Object arg) {
        java.lang.reflect.Method m = METHODS.computeIfAbsent(self.getClass().getName() + '#' + name + '(' + argType.getName(), k -> {
            for (Class<?> c = self.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    java.lang.reflect.Method found = c.getDeclaredMethod(name, argType);
                    found.setAccessible(true);
                    return found;
                } catch (NoSuchMethodException e) {
                    // look in the superclass
                }
            }
            throw new IllegalStateException("no method " + name + " in " + self.getClass().getName());
        });
        try {
            return m.invoke(self, arg);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            if (e.getCause() instanceof Error r) throw r;
            throw new IllegalStateException(e.getCause());
        }
    }

    public static Object get(Object self, String name) {
        try {
            return field(self.getClass(), name).get(self);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void set(Object self, String name, Object value) {
        try {
            field(self.getClass(), name).set(self, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}

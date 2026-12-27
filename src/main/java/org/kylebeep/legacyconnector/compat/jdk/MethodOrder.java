package org.kylebeep.legacyconnector.compat.jdk;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;

/**
 * {@code Class.getDeclaredMethods()} and {@code getMethods()} of the legacy coremod pass, in one order. The JVM returns them in an order that changes
 * from start to start, and a coremod that writes one method for each (a world proxy) wrote another class file each time.
 */
public final class MethodOrder {
    private static final Comparator<Method> ORDER = Comparator.comparing(Method::getName)
            .thenComparing(m -> Arrays.toString(m.getParameterTypes()))
            .thenComparing(m -> m.getReturnType().getName())
            .thenComparing(m -> m.getDeclaringClass().getName());

    private MethodOrder() {}

    public static Method[] getDeclaredMethods(Class<?> owner) {
        return sorted(owner.getDeclaredMethods());
    }

    public static Method[] getMethods(Class<?> owner) {
        return sorted(owner.getMethods());
    }

    private static Method[] sorted(Method[] methods) {
        Arrays.sort(methods, ORDER);
        return methods;
    }
}

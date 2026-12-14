package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The run-time half of the loader's enum extension pass ({@code EnumExtensions1201}): Forge 1.20.1's {@code create} of an extensible enum made the
 * constant with the mod's arguments; on NeoForge 1.21.1 the constant was declared ahead with placeholder arguments (the jar's enum extension file).
 * When the mod's call runs, the helper looks the declared constant up by its field name (the loader rewrote the call's constant name to it) and
 * writes the mod's arguments into the fields the 1.20.1 constructor filled, so the constant behaves as the mod's own.
 */
public final class EnumBind {
    private EnumBind() {}

    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Enums");
    private static final Map<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    /** The constant the jar declared under that field name, or null (no declaration: a computed name, or a jar translated before the pass existed). */
    public static <E extends Enum<E>> E declared(Class<E> type, String field) {
        for (E e : type.getEnumConstants()) if (e.name().equals(field)) return e;
        return null;
    }

    /** Writes a field the enum's constructor fills (final: set reflectively, once, before the game reads it). */
    public static void set(Enum<?> constant, String field, Object value) {
        Class<?> owner = constant.getDeclaringClass();
        Field f = FIELDS.computeIfAbsent(owner.getName() + "#" + field, k -> {
            try {
                Field found = owner.getDeclaredField(field);
                found.setAccessible(true);
                return found;
            } catch (ReflectiveOperationException | RuntimeException e) {
                throw new IllegalStateException("Legacy Connector: " + owner.getName() + " has no field " + field, e);
            }
        });
        try {
            f.set(constant, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Legacy Connector: cannot set " + owner.getName() + "." + field, e);
        }
    }

    /**
     * A {@code create} call without a declared constant: the enum cannot grow at run time on NeoForge, so the nearest existing constant stands in. This
     * is an approximation and is reported as an error once per name, so it is never silent.
     */
    public static <E extends Enum<E>> E undeclared(Class<E> type, String name, E standIn) {
        if (REPORTED.add(type.getName() + "." + name)) LOG.error(
                "Legacy Connector: {}.create(\"{}\") was not declared to NeoForge's enum extender (its name is not a constant in the mod's code); "
                        + "{} stands in and the mod's own values are not used", type.getSimpleName(), name, standIn);
        return standIn;
    }
}

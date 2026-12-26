package org.kylebeep.legacyconnector.v1_7_10.entity;

import org.kylebeep.legacyconnector.util.LegacyCallers;

/**
 * How a mob got its first health. 1.7.10's constructor calls {@code setHealth(getMaxHealth())}, so the mob's own method runs in it. Before 1.6 health was a
 * plain number of the mob, and the constructor of 1.4.7 writes {@code getMaxHealth()} into it: a mod's {@code setEntityHealth} never ran that early and
 * may need what its own constructor sets later.
 */
public final class StartHealth {
    private static final ClassValue<Boolean> THROUGH_METHOD = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return throughMethod(LegacyCallers.writtenFor(type));
        }
    };

    private StartHealth() {}

    /** Whether the constructor of the game the mob was written for calls its {@code setHealth}. */
    public static boolean throughMethod(Class<?> mob) {
        return THROUGH_METHOD.get(mob);
    }

    /** The empty string is a class of no translated jar: 1.7.10's rule. */
    static boolean throughMethod(String version) {
        if (version.startsWith("b")) return false;
        String[] v = version.split("[^0-9]+");
        return v.length < 2 || !v[0].equals("1") || Integer.parseInt(v[1]) >= 6;
    }
}

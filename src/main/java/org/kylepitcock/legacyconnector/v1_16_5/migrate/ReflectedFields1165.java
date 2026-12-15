package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import java.lang.reflect.Field;
import net.minecraft.server.MinecraftServer;

/**
 * Fields that 1.16 mods read by reflection and whose type changed since: the loader turns their SRG id into a name of this class
 * ({@code Mcp1165Names.REFLECTED_STAND_INS}), the lookup on the game class fails and answers this class's field, and {@code Field.get} in mod code (routed
 * through {@code Early1201}) gives the value in the 1.16 type.
 */
public final class ReflectedFields1165 {
    /** {@code MinecraftServer.resources} of 1.16 ({@code ServerResources}); never holds a value. */
    public static Object legacy$serverResources;

    private ReflectedFields1165() {}

    /** The stand-in for {@code owner.name}, or null when it is not one. */
    public static Field standIn(Class<?> owner, String name) {
        if (owner == null || !"legacy$serverResources".equals(name) || !MinecraftServer.class.isAssignableFrom(owner)) return null;
        try {
            return ReflectedFields1165.class.getField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    public static Object get(Field field, Object target) {
        return target instanceof MinecraftServer server ? Misc1165.serverResourcesOf(server) : null;
    }

    /** 1.16 mods only read these; a write has nothing to change. */
    public static void set(Field field, Object target, Object value) {
    }
}

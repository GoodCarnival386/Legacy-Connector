package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import legacyconnector.v1_20_1.Caps1201;
import org.kylepitcock.legacyconnector.util.LegacyCallers;

/**
 * Forge's end of a capability (1.13.2 to 1.20.1): {@code BlockEntity.setRemoved()} and {@code Entity.remove()} called {@code invalidateCaps()}, which mods
 * override to invalidate the {@code LazyOptional}s they handed out, so that a neighbour that keeps one learns that the machine is gone, or to tell another
 * mod (Create takes its ComputerCraft peripheral down there). It also ran the listeners a mod gave to {@code AttachCapabilitiesEvent.addListener}. NeoForge
 * has no such method, so nothing called either.
 *
 * <p>Players are left out by the caller: 1.16's Forge kept a dead player's capabilities until the clone event had copied them, 1.17 and later mods revive
 * them first; the layer keeps them readable for both.</p>
 */
public final class CapsInvalidation1201 {
    private CapsInvalidation1201() {}

    /** Per class: the {@code invalidateCaps()} of a translated mod's class, or one a mod's mixin added to a game class; else null. */
    private static final ClassValue<MethodHandle> OVERRIDE = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            return find(type, c -> c.getName().startsWith("net.minecraft.") || LegacyCallers.fromTranslatedJar(c));
        }
    };

    static MethodHandle find(Class<?> type, java.util.function.Predicate<Class<?>> forge) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            Method m;
            try {
                m = c.getDeclaredMethod("invalidateCaps");
            } catch (NoSuchMethodException | LinkageError e) {
                continue;
            }
            if (m.getReturnType() != void.class || Modifier.isStatic(m.getModifiers()) || !forge.test(c)) return null;
            try {
                m.setAccessible(true);
                return MethodHandles.lookup().unreflect(m);
            } catch (RuntimeException | IllegalAccessException e) {
                return null;
            }
        }
        return null;
    }

    /** The object left the world. */
    public static void removed(Object object) {
        Caps1201.invalidate(object);
        run(OVERRIDE.get(object.getClass()), object);
    }

    static void run(MethodHandle override, Object object) {
        if (override == null) return;
        try {
            override.invoke(object);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}

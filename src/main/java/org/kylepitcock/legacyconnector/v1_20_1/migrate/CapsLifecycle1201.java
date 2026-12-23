package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.kylepitcock.legacyconnector.core.degraded.Ledgers;
import org.kylepitcock.legacyconnector.util.LegacyCallers;

/**
 * Forge's {@code BlockEntity.setRemoved()} called {@code invalidateCaps()} (1.13.2 to 1.20.1; since 1.16.5 {@code onChunkUnloaded()} did too, which a
 * chunk's unload follows with {@code setRemoved()} here). Mods override it to invalidate the {@code LazyOptional}s they handed out: a pipe that keeps a
 * neighbour's handler learns from that alone that the neighbour is gone. NeoForge's block entity has no such method, so nothing called the override.
 * {@code Entity.remove} did the same in all these versions, for an entity that is killed or discarded; an entity whose chunk unloads kept them.
 */
public final class CapsLifecycle1201 {
    private CapsLifecycle1201() {}

    /** Per block entity or entity class: the {@code invalidateCaps()} of a translated mod, or null. */
    private static final ClassValue<MethodHandle> INVALIDATE = new ClassValue<>() {
        @Override
        protected MethodHandle computeValue(Class<?> type) {
            Method m = override(type);
            if (m == null || !LegacyCallers.fromTranslatedJar(m.getDeclaringClass())) return null;
            try {
                m.setAccessible(true);
                return MethodHandles.lookup().unreflect(m);
            } catch (RuntimeException | IllegalAccessException e) {
                return null;
            }
        }
    };

    /** The nearest {@code invalidateCaps()} a class below the game's own declares; a call of it is virtual. */
    static Method override(Class<?> type) {
        for (Class<?> c = type; c != null && c != Object.class && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod("invalidateCaps");
                if (!Modifier.isStatic(m.getModifiers()) && m.getReturnType() == void.class) return m;
            } catch (NoSuchMethodException | LinkageError e) {
                // the class above may have it
            }
        }
        return null;
    }

    /** The block entity or entity has been marked as removed: the mod's own {@code invalidateCaps()} runs, if it has one. */
    public static void removed(Object owner) {
        MethodHandle invalidate = INVALIDATE.get(owner.getClass());
        if (invalidate != null) run(invalidate, owner);
    }

    /** A failure is written down and goes no further: the block entity is on its way out, and its chunk's other ones still have to go. */
    static void run(MethodHandle invalidate, Object blockEntity) {
        try {
            invalidate.invoke(blockEntity);
        } catch (RuntimeException | LinkageError e) {
            Ledgers.swallowed("invalidateCaps", blockEntity, e);
        } catch (Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}

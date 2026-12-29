package org.kylebeep.legacyconnector.core;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * An item asked for its subtypes while the mods still load must not go through every block or item of the game: old Forge asked for them when the creative
 * tabs were filled, after every mod's init. Some items (facades) ask each block of each mod for its stacks and keep the answer: asked early, they miss
 * the blocks that are not ready, and classes of mods that are not ready are initialized out of order and fail for the whole session.
 * Such a question ends at the start of the walk, what the item kept is put back, and it is asked again once every mod has loaded.
 */
public final class RegistryWalk {
    private RegistryWalk() {}

    /** Ends the question; without a stack, for it is no fault. */
    private static final class Started extends RuntimeException {
        Started() {
            super("goes through the whole registry before every mod has loaded", null, false, false);
        }
    }

    private static final class Watch {
        boolean walked;
    }

    private static final ThreadLocal<Watch> WATCH = new ThreadLocal<>();

    /** The registry of blocks or of items is about to be gone through. */
    public static void starts() {
        Watch watch = WATCH.get();
        if (watch == null) return;
        watch.walked = true;
        throw new Started();
    }

    /**
     * Runs {@code question}, code of {@code item}'s own. True when it went through a registry: it ended there (or carried on without, when the mod caught it),
     * and {@code item} holds what it held before. Any other failure is the caller's.
     */
    public static boolean asks(Object item, Runnable question) {
        Watch outer = WATCH.get(), watch = new Watch();
        List<Kept> kept = kept(item);
        WATCH.set(watch);
        try {
            question.run();
        } catch (RuntimeException | Error e) {
            if (!watch.walked) throw e;
        } finally {
            if (outer == null) WATCH.remove();
            else WATCH.set(outer);
        }
        if (watch.walked) for (Kept k : kept) k.putBack();
        return watch.walked;
    }

    private record Kept(Field field, Object holder, Object value) {
        void putBack() {
            try {
                field.set(holder, value);
            } catch (IllegalAccessException | RuntimeException e) {
                // stays as the mod left it
            }
        }
    }

    /** What the fields of the mod's own classes hold, the item's and theirs. */
    private static List<Kept> kept(Object item) {
        List<Kept> out = new ArrayList<>();
        for (Class<?> c = item.getClass(); c != null && c != Object.class && !c.getName().startsWith("legacyconnector."); c = c.getSuperclass()) {
            Field[] fields;
            try {
                fields = c.getDeclaredFields();
            } catch (LinkageError e) {
                continue; // a field of a type that is not there
            }
            for (Field f : fields) {
                if (Modifier.isFinal(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object holder = Modifier.isStatic(f.getModifiers()) ? null : item;
                    out.add(new Kept(f, holder, f.get(holder)));
                } catch (IllegalAccessException | RuntimeException e) {
                    // cannot be read, so not put back either
                }
            }
        }
        return out;
    }
}

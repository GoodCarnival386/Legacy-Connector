package org.kylebeep.legacyconnector.core;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * An item asked for its subtypes while the mods still load must not go through every block or item of the game: old Forge asked for them when the creative
 * tabs were filled, after every mod's init. Some items (facades) ask each block of each mod for its stacks and keep the answer: asked early, they miss
 * the blocks that are not ready, and classes of mods that are not ready are initialized out of order and fail for the whole session.
 * Such a question ends at the start of the walk, what the item kept is put back, and it is asked again once every mod has loaded.
 * It ends only where all that was begun can be put back, in the item's own code: a helper class or object keeps what it began, and a class whose static
 * initializer is ended stays broken for the session. Such a walk goes on over what is there so far; the item is asked again all the same.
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
        final Class<?> asked;
        boolean walked;

        Watch(Class<?> asked) {
            this.asked = asked;
        }
    }

    private static final StackWalker STACK = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    /** The layer and libraries: what they hold is no mod's list. */
    private static final String[] NO_MOD = {"legacyconnector.", "org.kylebeep.legacyconnector.", "java.", "javax.", "jdk.", "sun.", "com.google.common.", "it.unimi.dsi.",
            "org.apache.commons.", "scala.", "kotlin."};

    private static final ThreadLocal<Watch> WATCH = new ThreadLocal<>();

    /** The registry of blocks or of items is about to be gone through. */
    public static void starts() {
        Watch watch = WATCH.get();
        if (watch == null) return;
        watch.walked = true;
        if (onlyItsOwnCode(watch.asked)) throw new Started();
    }

    /** Whether nothing but the asked item's own classes runs between the question and the walk, and none of them is being initialized. */
    private static boolean onlyItsOwnCode(Class<?> asked) {
        return STACK.walk(frames -> frames.takeWhile(f -> f.getDeclaringClass() != RegistryWalk.class || !f.getMethodName().equals("asks"))
                .allMatch(f -> !f.getMethodName().equals("<clinit>") && (f.getDeclaringClass().isAssignableFrom(asked) || !ofAMod(f.getClassName()))));
    }

    private static boolean ofAMod(String name) {
        for (String prefix : NO_MOD) if (name.startsWith(prefix)) return false;
        return true;
    }

    /**
     * Runs {@code question}, code of {@code item}'s own. True when it went through a registry: it ended there (or carried on, see above),
     * and {@code item} holds what it held before. Any other failure is the caller's.
     */
    public static boolean asks(Object item, Runnable question) {
        Watch outer = WATCH.get(), watch = new Watch(item.getClass());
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

    /** What a map held; not a map itself, for one by identity may hold equal keys. */
    private record Entries(List<Object> keys, List<Object> values) {}

    /** A field with its value; {@code held} is what a collection or map of Java's held, which the item may have changed in place. */
    private record Kept(Field field, Object holder, Object value, Object held) {
        void putBack() {
            try {
                if (!Modifier.isFinal(field.getModifiers())) field.set(holder, value);
                refill();
            } catch (IllegalAccessException | RuntimeException e) {
                // stays as the mod left it
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void refill() {
            if (value instanceof Collection now && held instanceof List before) {
                if (same(now, before)) return;
                now.clear();
                now.addAll(before);
            } else if (value instanceof Map now && held instanceof Entries before) {
                if (same(now.keySet(), before.keys) && same(now.values(), before.values)) return;
                now.clear();
                for (int i = 0; i < before.keys.size(); i++) now.put(before.keys.get(i), before.values.get(i));
            }
        }

        /** The very same objects in the same order: a mod's {@code equals} is not asked. */
        private static boolean same(Collection<?> now, Collection<?> before) {
            if (now.size() != before.size()) return false;
            var b = before.iterator();
            for (Object o : now) if (!b.hasNext() || o != b.next()) return false;
            return true;
        }

        static Object heldIn(Object value) {
            if (value == null || !value.getClass().getName().startsWith("java.util.")) return null;
            if (value instanceof Collection<?> c) return new ArrayList<>(c);
            return value instanceof Map<?, ?> m ? new Entries(new ArrayList<>(m.keySet()), new ArrayList<>(m.values())) : null;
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
                boolean fixed = Modifier.isFinal(f.getModifiers());
                if (fixed && f.getType().isPrimitive()) continue;
                try {
                    f.setAccessible(true);
                    Object holder = Modifier.isStatic(f.getModifiers()) ? null : item, value = f.get(holder), held = Kept.heldIn(value);
                    if (!fixed || held != null) out.add(new Kept(f, holder, value, held));
                } catch (IllegalAccessException | RuntimeException e) {
                    // cannot be read, so not put back either
                }
            }
        }
        return out;
    }
}

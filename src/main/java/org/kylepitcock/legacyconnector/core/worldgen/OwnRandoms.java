package org.kylepitcock.legacyconnector.core.worldgen;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Runs a legacy chunk generator's terrain code in the middle of its own population without moving the population's random numbers.
 *
 * <p>A legacy generator keeps one {@code Random} in a field: {@code generateChunk}/{@code provideChunk} seeds it for the terrain, {@code populate} seeds it for
 * the decoration and goes on drawing from it. When a populator reads a block far away, the layer may have to make that chunk's terrain first to answer
 * ({@code GenerationFarReads}); whether it has to depends on how far the other worker threads are. Without this class the terrain run seeded the random anew, and
 * everything the populator placed afterwards came out differently from one run to the next in the same world. The random fields hold other objects while the
 * terrain is made, and get their own back after it. What the populator took from the field before keeps its object.
 */
public final class OwnRandoms {
    private OwnRandoms() {}

    /** Per class: a class is asked again for every such chunk. */
    private static final ClassValue<List<Field>> FIELDS = new ClassValue<>() {
        @Override
        protected List<Field> computeValue(Class<?> type) {
            List<Field> out = new ArrayList<>();
            for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType() != Random.class || Modifier.isStatic(f.getModifiers())) continue;
                    try {
                        org.kylepitcock.legacyconnector.compat.jdk.ReflectionCompat.setAccessible(f, true);
                        f.setAccessible(true);
                        out.add(f);
                    } catch (RuntimeException e) {
                        // not reachable: this random is shared, as before
                    }
                }
            }
            return out;
        }
    };

    /** Runs {@code terrain} with other randoms, seeded with {@code seed}, in the generator's fields. The caller holds the generator's lock. */
    public static <T> T run(Object generator, long seed, Supplier<T> terrain) {
        List<Field> fields = FIELDS.get(generator.getClass());
        Object[] own = new Object[fields.size()];
        try {
            for (int i = 0; i < own.length; i++) {
                Object random = get(fields.get(i), generator);
                if (random == null || !set(fields.get(i), generator, new Random(seed))) continue;
                own[i] = random;
            }
            return terrain.get();
        } finally {
            for (int i = 0; i < own.length; i++) {
                if (own[i] != null) set(fields.get(i), generator, own[i]);
            }
        }
    }

    private static Object get(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    private static boolean set(Field field, Object target, Object value) {
        try {
            field.set(target, value);
            return true;
        } catch (IllegalAccessException e) {
            return false;
        }
    }
}

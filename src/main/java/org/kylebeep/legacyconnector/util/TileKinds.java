package org.kylebeep.legacyconnector.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Whether a block makes tile entities of two kinds for two of its states although their class is the same: the constructor got the kind from the state
 * (a totem's effect, a hatch's size) and the tile entity never asks the state again. The old game made a new tile entity there.
 */
public final class TileKinds {
    private TileKinds() {}

    /**
     * Compares fresh tile entities by the numbers, texts and enum constants in the fields of their classes below {@code base}. A value that differs between two
     * tile entities made for the same state (a random number, a counter) says nothing about the kind.
     */
    public static boolean differ(Supplier<?> before, Supplier<?> now, Class<?> base) {
        Object b = now.get(), a = before.get();
        if (a == null || b == null || a.getClass() != b.getClass()) return true;
        List<Object> va = values(a, base), vb = values(b, base);
        if (va.equals(vb)) return false;
        Object again = now.get();
        if (again == null || again.getClass() != b.getClass()) return true;
        List<Object> vc = values(again, base);
        for (int i = 0; i < va.size(); i++) if (vb.get(i).equals(vc.get(i)) && !va.get(i).equals(vb.get(i))) return true;
        return false;
    }

    private static List<Object> values(Object tile, Class<?> base) {
        List<Object> out = new ArrayList<>();
        for (Class<?> c = tile.getClass(); c != null && c != base && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                Object v = null;
                try {
                    f.setAccessible(true);
                    v = f.get(tile);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    // not comparable
                }
                out.add(v instanceof Number || v instanceof Boolean || v instanceof Character || v instanceof String || v instanceof Enum<?> ? v : "");
            }
        }
        return out;
    }
}

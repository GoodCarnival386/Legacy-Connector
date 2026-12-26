package org.kylebeep.legacyconnector.compat.kubejs.old;

import dev.latvian.mods.rhino.Callable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The members old scripts call on Java objects and that KubeJS 2101 (or Minecraft 1.21.1) does not have, by class: methods, and properties with a getter
 * and a setter. An addition answers only where the object itself has nothing under the name; a replacement goes first, for the few calls that kept their
 * name and changed their meaning. The definitions are JavaScript (old-scripts.js); a class this game does not have is left out.
 */
final class OldMembers {
    static final int METHOD = 0;
    static final int GETTER = 1;
    static final int SETTER = 2;

    /** One class's rows: member name to its function. */
    private record Row(Class<?> type, Callable function) {}

    /** What answers a name: a method to hand out, or a getter/setter to call ({@code property} tells). */
    record Found(Callable function, boolean property) {}

    @SuppressWarnings("unchecked")
    private final Map<String, List<Row>>[] added = new Map[] {new HashMap<>(), new HashMap<>(), new HashMap<>()};
    @SuppressWarnings("unchecked")
    private final Map<String, List<Row>>[] replaced = new Map[] {new HashMap<>(), new HashMap<>(), new HashMap<>()};
    final Set<String> replacedNames = new HashSet<>();

    void put(boolean replaces, int kind, Class<?> type, String name, Callable function) {
        (replaces ? replaced : added)[kind].computeIfAbsent(name, k -> new ArrayList<>()).add(new Row(type, function));
        if (!replaces) return;
        replacedNames.add(name);
        if (kind == GETTER) replacedNames.add("get" + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1));
    }

    Found replacement(Object o, String name) {
        return find(replaced, o, name);
    }

    Found addition(Object o, String name) {
        return find(added, o, name);
    }

    Callable setter(Object o, String name) {
        Callable r = row(replaced[SETTER], o, name);
        return r != null ? r : row(added[SETTER], o, name);
    }

    private static Found find(Map<String, List<Row>>[] rows, Object o, String name) {
        Callable f = row(rows[METHOD], o, name);
        if (f != null) return new Found(f, false);
        f = row(rows[GETTER], o, name);
        if (f != null) return new Found(f, true);
        // a getter's property is also its Java method: getWorld() for world
        int cut = name.startsWith("get") ? 3 : name.startsWith("is") ? 2 : 0;
        if (cut == 0 || name.length() <= cut || !Character.isUpperCase(name.charAt(cut))) return null;
        f = row(rows[GETTER], o, Character.toLowerCase(name.charAt(cut)) + name.substring(cut + 1));
        return f == null ? null : new Found(f, false);
    }

    /** The row of the most derived class the object is an instance of. */
    private static Callable row(Map<String, List<Row>> rows, Object o, String name) {
        List<Row> list = rows.get(name);
        if (list == null || o == null) return null;
        Row best = null;
        for (Row r : list) if (r.type.isInstance(o) && (best == null || best.type.isAssignableFrom(r.type))) best = r;
        return best == null ? null : best.function;
    }
}

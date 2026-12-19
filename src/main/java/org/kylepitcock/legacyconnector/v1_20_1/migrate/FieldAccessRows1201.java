package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The forward stages' access rows of game fields that 1.21.1 no longer has, read so that a REFLECTIVE access by name answers as a direct one does.
 * A mod that reads {@code SpawnEggItem.color1} directly is sent to a helper by the row {@code $get$color1} of {@code mc-calls.tsv}; the same mod
 * looking the field up by name ({@code ObfuscationReflectionHelper.findField}, {@code getPrivateValue}) found nothing, and the lookup failed, often in a
 * class initializer. Rows taken:
 * <ul>
 *   <li>{@code mc-calls.tsv} {@code owner $get$name ()T helper method [desc]} and {@code $set$name (T)V}: a static helper that takes the object the
 *   field was read of first (an instance field) or nothing (a static field);</li>
 *   <li>{@code mc-fields.tsv} {@code owner name desc - none Helper.method}: a static field whose value a helper without arguments produces.</li>
 * </ul>
 * A row names its owner as its stage's source version named the class (1.21.1 keeps most of these names); a lookup matches the class asked for or one
 * of its super classes. Only fields the game class does not have come here: a lookup that finds a real field never asks.
 */
public final class FieldAccessRows1201 {
    /** Each forward stage's table directory and helper package (the loader's {@code ForwardStage.ALL}; {@code FieldAccessRows1201Test} compares). */
    static final List<String[]> STAGES = List.of(
            new String[] {"1.16.5", "org.kylepitcock.legacyconnector.v1_16_5.migrate."},
            new String[] {"1.17.1", "org.kylepitcock.legacyconnector.v1_17_1.migrate."},
            new String[] {"1.18.2", "org.kylepitcock.legacyconnector.v1_18_2.migrate."},
            new String[] {"1.19.2", "org.kylepitcock.legacyconnector.v1_19_2.migrate."},
            new String[] {"1.20.1", "org.kylepitcock.legacyconnector.v1_20_1.migrate."});

    /** A field's helpers: class and method names, and the method descriptor when the row gives one (null: by name and argument count). */
    record Row(String owner, String getterClass, String getter, String getterDesc, String setterClass, String setter, String setterDesc) {
        Row withGetter(String c, String m, String d) {
            return getter != null ? this : new Row(owner, c, m, d, setterClass, setter, setterDesc);
        }

        Row withSetter(String c, String m, String d) {
            return setter != null ? this : new Row(owner, getterClass, getter, getterDesc, c, m, d);
        }
    }

    /** How a reflective access reaches the field's helpers; {@code instance}: the helpers take the object the field belongs to first. */
    public record Accessor(String field, Method getter, Method setter, boolean instance) {
        public Object get(Object target) {
            if (getter == null) throw new IllegalStateException("Legacy Connector: " + field + " cannot be read (no helper)");
            try {
                return instance ? getter.invoke(null, target) : getter.invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Legacy Connector: reading " + field, e.getCause() != null ? e.getCause() : e);
            }
        }

        public void set(Object target, Object value) {
            // a field the layer only answers reads of: a 1.21.1 game has nothing a write could change (as for the stand-ins of ReflectedFields1165)
            if (setter == null) return;
            try {
                if (instance) setter.invoke(null, target, value);
                else setter.invoke(null, value);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Legacy Connector: writing " + field, e.getCause() != null ? e.getCause() : e);
            }
        }
    }

    /** The helper package of {@code mc-fields.tsv} rows of every stage: the last stage's ({@code Mc1201Tables.HELPER_PACKAGE}). */
    static final String FIELD_HELPERS = "org.kylepitcock.legacyconnector.v1_20_1.migrate.";

    private static volatile Map<String, Row> rows;
    private static final Map<String, java.util.Optional<Accessor>> ACCESSORS = new java.util.concurrent.ConcurrentHashMap<>();

    private FieldAccessRows1201() {}

    /** The accessor of {@code owner.name} (or a super class's field of that name) from the access rows, or null when no row names it. */
    public static Accessor find(Class<?> owner, String name) {
        if (owner == null || name == null) return null;
        for (Class<?> c = owner; c != null && c != Object.class; c = c.getSuperclass()) {
            String key = c.getName().replace('.', '/') + "." + name;
            Row row = rows().get(key);
            if (row == null) continue;
            return ACCESSORS.computeIfAbsent(key, k -> java.util.Optional.ofNullable(accessor(k, row))).orElse(null);
        }
        return null;
    }

    private static Accessor accessor(String field, Row row) {
        Method getter = row.getter == null ? null : helper(row.owner, row.getterClass, row.getter, row.getterDesc, 0);
        Method setter = row.setter == null ? null : helper(row.owner, row.setterClass, row.setter, row.setterDesc, 1);
        if (getter == null && setter == null) return null;
        // the getter of an instance field takes the object; a static one nothing (the setter: one more, the value)
        boolean instance = getter != null ? getter.getParameterCount() == 1 : setter.getParameterCount() == 2;
        return new Accessor(field, getter, setter, instance);
    }

    /**
     * The static helper {@code cls.name}: by its descriptor when known, else the one taking {@code values} values, with or without the object first;
     * of overloads, the one taking the field's {@code owner} first (a helper's typed overload beside its {@code Object} one).
     */
    static Method helper(String owner, String cls, String name, String desc, int values) {
        Class<?> type;
        try {
            type = Class.forName(cls, false, FieldAccessRows1201.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
        Method found = null;
        boolean ambiguous = false;
        String ownerName = owner == null ? null : owner.replace('/', '.');
        for (Method m : type.getMethods()) {
            if (!m.getName().equals(name) || !Modifier.isStatic(m.getModifiers())) continue;
            if (desc != null) {
                if (descriptor(m).equals(desc)) return m;
                continue;
            }
            int n = m.getParameterCount();
            if (n != values && n != values + 1) continue;
            if (n == values + 1 && m.getParameterTypes()[0].getName().equals(ownerName)) return m;
            if (found != null) ambiguous = true;
            found = m;
        }
        // ambiguous without a descriptor or the owner's own overload: answer nothing rather than a wrong helper
        return ambiguous ? null : found;
    }

    static String descriptor(Method m) {
        return java.lang.invoke.MethodType.methodType(m.getReturnType(), m.getParameterTypes()).toMethodDescriptorString();
    }

    static Map<String, Row> rows() {
        Map<String, Row> r = rows;
        if (r != null) return r;
        Map<String, Row> map = new HashMap<>();
        for (String[] stage : STAGES) {
            for (String[] p : table(stage[0], "mc-calls.tsv")) {
                if (p.length < 5) continue;
                boolean get = p[1].startsWith("$get$"), set = p[1].startsWith("$set$");
                if (!get && !set) continue;
                String key = p[0] + "." + p[1].substring(5);
                String cls = helperClass(p[3], stage[1]);
                String desc = p.length > 5 && !p[5].equals("-") && p[5].startsWith("(") ? p[5] : null;
                Row row = map.getOrDefault(key, new Row(p[0], null, null, null, null, null, null));
                // an earlier stage's row is the one the mod's own direct access reaches first: it wins
                map.put(key, get ? row.withGetter(cls, p[4], desc) : row.withSetter(cls, p[4], desc));
            }
            for (String[] p : table(stage[0], "mc-fields.tsv")) {
                if (p.length < 6 || !p[4].equals("none") || p[5].indexOf('.') < 0) continue;
                int dot = p[5].lastIndexOf('.');
                String key = p[0] + "." + p[1];
                Row row = map.getOrDefault(key, new Row(p[0], null, null, null, null, null, null));
                // the loader calls these as {@code ()old type} in the last stage's helper package, whichever stage's table has the row (Mc1201ApiMappings)
                map.put(key, row.withGetter(helperClass(p[5].substring(0, dot), FIELD_HELPERS), p[5].substring(dot + 1), "()" + p[2]));
            }
        }
        rows = map;
        return map;
    }

    /** A row's helper class: an internal name with a package as given, a bare class name in the stage's helper package. */
    static String helperClass(String name, String stagePackage) {
        return name.contains("/") ? name.replace('/', '.') : stagePackage + name;
    }

    private static List<String[]> table(String dir, String file) {
        List<String[]> out = new java.util.ArrayList<>();
        try (InputStream in = FieldAccessRows1201.class.getClassLoader().getResourceAsStream("legacyconnector/forward/" + dir + "/" + file)) {
            if (in == null) return out;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (l.isBlank() || l.startsWith("#")) continue;
                out.add(l.split("\t"));
            }
        } catch (IOException e) {
            // no table: no rows from it
        }
        return out;
    }
}

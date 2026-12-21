package org.kylepitcock.legacyconnector.compat.jdk;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The order a legacy game class declared its fields in, from {@code legacyconnector/v<version>/field-order.txt}
 * ({@code tools/gen_field_order.py}). The shim declares its fields in another order, so mods that address a field by its position see the
 * wrong one: FML's index-based {@code ReflectionHelper} calls, and plain {@code getDeclaredFields()[n]} (SpeedsterHeroes reads
 * {@code EntityLivingBase} field 49, {@code isJumping}, to keep a running speedster on the ground).
 *
 * <p>A table whose first line is {@code # forge-order} holds the order of Forge's patched classes, the classes the mods ran on; only those
 * reorder {@link #declaredFields} (a vanilla-order table would move Forge's own fields). Each entry is {@code name:K}, K the first letter of
 * the field's descriptor and {@code s} after it for a static field. A field of the table the shim does not declare keeps its slot as a
 * stand-in of its kind that holds its value per object ({@code CoremodFields.standIn}, as fields legacy coremods added), so every later
 * index still names the right field; fields the shim declares on top (its bookkeeping) come last, in their own order.</p>
 */
public final class LegacyFieldOrder {
    private static final String[][] SHIMS = {
            {"legacyconnector.v1_12_2.", "1.12.2"}, {"legacyconnector_synth.v1_12_2.", "1.12.2"},
            {"legacyconnector.v1_7_10.", "1.7.10"}, {"legacyconnector_synth.v1_7_10.", "1.7.10"}};

    /** One class's fields: names, and per field its descriptor kind and whether it is static. */
    record Entry(String[] names, char[] kinds, boolean[] statics) {
    }

    private record Table(Map<String, Entry> entries, Map<String, String[]> names, boolean forge) {
    }

    private static final Map<String, Table> TABLES = new HashMap<>();

    private static final Field[] AS_DECLARED = new Field[0];

    private static final ClassValue<Field[]> ORDERED = new ClassValue<>() {
        @Override
        protected Field[] computeValue(Class<?> type) {
            Entry entry = forgeOrder(type);
            return entry == null ? AS_DECLARED : reorder(type, type.getDeclaredFields(), entry);
        }
    };

    private LegacyFieldOrder() {
    }

    /** The table of a legacy version ({@code 1.12.2}, {@code 1.7.10}): internal class name to field names; empty without one. */
    public static Map<String, String[]> table(String version) {
        return load(version).names();
    }

    /** Whether the version's table is in the order of Forge's patched classes. */
    public static boolean isForgeOrder(String version) {
        return load(version).forge();
    }

    /**
     * {@code type.getDeclaredFields()}, for a shim class of a game class whose version has a Forge-order table in the order Forge's class
     * declared them; any other class as the JVM answers.
     */
    public static Field[] declaredFields(Class<?> type) {
        Field[] ordered = ORDERED.get(type);
        return ordered == AS_DECLARED ? type.getDeclaredFields() : ordered.clone();
    }

    /** The legacy version and internal game class name of a shim class, or null for any other class. */
    static String[] legacyName(Class<?> type) {
        String name = type.getName();
        for (String[] shim : SHIMS) {
            if (name.startsWith(shim[0]) && name.startsWith("net.minecraft.", shim[0].length())) {
                return new String[] {shim[1], name.substring(shim[0].length()).replace('.', '/')};
            }
        }
        return null;
    }

    private static Entry forgeOrder(Class<?> type) {
        String[] legacy = legacyName(type);
        if (legacy == null) return null;
        Table table = load(legacy[0]);
        return table.forge() ? table.entries().get(legacy[1]) : null;
    }

    static Field[] reorder(Class<?> owner, Field[] raw, Entry entry) {
        Map<String, Field> byName = new LinkedHashMap<>();
        for (Field f : raw) byName.putIfAbsent(f.getName(), f);
        List<Field> out = new ArrayList<>(raw.length);
        for (int i = 0; i < entry.names().length; i++) {
            String name = entry.names()[i];
            Field f = byName.remove(name);
            if (f == null) {
                String desc = entry.kinds()[i] == 'L' ? "Ljava/lang/Object;" : String.valueOf(entry.kinds()[i]);
                f = org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodFields.standIn(owner, name, desc, entry.statics()[i]);
            }
            out.add(f);
        }
        out.addAll(byName.values());
        return out.toArray(new Field[0]);
    }

    static Entry parse(String[] tokens, int from) {
        int n = tokens.length - from;
        String[] names = new String[n];
        char[] kinds = new char[n];
        boolean[] statics = new boolean[n];
        for (int i = 0; i < n; i++) {
            String t = tokens[from + i];
            int colon = t.indexOf(':');
            names[i] = colon < 0 ? t : t.substring(0, colon);
            kinds[i] = colon < 0 || colon + 1 >= t.length() ? 'L' : t.charAt(colon + 1);
            statics[i] = colon >= 0 && t.endsWith("s") && t.length() > colon + 2;
        }
        return new Entry(names, kinds, statics);
    }

    private static synchronized Table load(String version) {
        Table table = TABLES.get(version);
        if (table != null) return table;
        Map<String, Entry> entries = new HashMap<>();
        Map<String, String[]> names = new HashMap<>();
        boolean forge = false;
        String path = "/legacyconnector/v" + version.replace('.', '_') + "/field-order.txt";
        try (InputStream in = LegacyFieldOrder.class.getResourceAsStream(path)) {
            if (in != null) {
                for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    if (line.startsWith("#")) {
                        forge |= line.startsWith("# forge-order");
                        continue;
                    }
                    String[] p = line.trim().split(" ");
                    if (p.length < 2) continue;
                    Entry entry = parse(p, 1);
                    entries.put(p[0], entry);
                    names.put(p[0], entry.names());
                }
            }
        } catch (IOException ignored) {
            // no table: the shim's declaration order
        }
        table = new Table(entries, names, forge);
        TABLES.put(version, table);
        return table;
    }
}

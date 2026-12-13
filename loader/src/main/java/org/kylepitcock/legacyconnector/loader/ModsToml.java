package org.kylepitcock.legacyconnector.loader;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One tolerant reader for the parts of a {@code mods.toml} / {@code neoforge.mods.toml} the loader needs (mod ids, dependencies). The files are hand written
 * and templates ship with comments everywhere: {@code [[mods]] #mandatory}, {@code modId = "x" # comment}, {@code modId='x'}, keys with any spacing, values in
 * multi-line strings and multi-line arrays, commented-out keys. A line-based reader per call site broke on each of these in turn (a native mod with
 * {@code [[mods]] #mandatory} was invisible, #519); everything that needs ids goes through here.
 */
public final class ModsToml {
    private ModsToml() {}

    /** A table: {@code name} without brackets ({@code mods}, {@code dependencies.citadel}), the scalar string/boolean values of its keys (unquoted). */
    public record Table(String name, boolean array, Map<String, String> values) {}

    /** All tables in file order; keys before the first header are in a table named "". */
    public static List<Table> parse(String toml) {
        String text = toml.replaceAll("(?s)'''.*?'''|\"\"\".*?\"\"\"", "\"\"");
        List<Table> out = new ArrayList<>();
        Table cur = new Table("", false, new LinkedHashMap<>());
        out.add(cur);
        int depth = 0; // inside a multi-line array
        for (String raw : text.split("\\R")) {
            String line = stripComment(raw).strip();
            if (line.isEmpty()) continue;
            if (depth > 0) {
                depth += bracketDelta(line);
                continue;
            }
            if (line.startsWith("[")) {
                boolean array = line.startsWith("[[");
                int end = line.indexOf(array ? "]]" : "]");
                if (end < 0) continue;
                String name = line.substring(array ? 2 : 1, end).replace(" ", "").replace("\t", "");
                cur = new Table(name, array, new LinkedHashMap<>());
                out.add(cur);
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) continue;
            String key = line.substring(0, eq).strip();
            if (key.length() >= 2 && (key.startsWith("\"") && key.endsWith("\"") || key.startsWith("'") && key.endsWith("'"))) key = key.substring(1, key.length() - 1);
            String value = line.substring(eq + 1).strip();
            if (value.startsWith("[")) {
                depth = bracketDelta(value);
                continue;
            }
            if (value.length() >= 2 && (value.startsWith("\"") && value.endsWith("\"") || value.startsWith("'") && value.endsWith("'"))) value = value.substring(1, value.length() - 1);
            cur.values().putIfAbsent(key, value);
        }
        return out;
    }

    /** Ids of the {@code [[mods]]} tables, in order (case kept). */
    public static List<String> modIds(String toml) {
        List<String> out = new ArrayList<>();
        for (Table t : parse(toml)) if (t.name().equals("mods") && t.values().containsKey("modId")) out.add(t.values().get("modId"));
        return out;
    }

    /** Ids named by the dependency tables ({@code [[dependencies.x]]}), in order, repeats kept. */
    public static List<String> dependencyIds(String toml) {
        List<String> out = new ArrayList<>();
        for (Table t : parse(toml)) if (t.name().startsWith("dependencies") && t.values().containsKey("modId")) out.add(t.values().get("modId"));
        return out;
    }

    /** Dependency id (lower case) to mandatory: Forge {@code mandatory = true}, NeoForge {@code type = "required"}. */
    public static Map<String, Boolean> dependencies(String toml) {
        Map<String, Boolean> out = new LinkedHashMap<>();
        for (Table t : parse(toml)) {
            if (!t.name().startsWith("dependencies") || !t.values().containsKey("modId")) continue;
            boolean mandatory = "true".equalsIgnoreCase(t.values().get("mandatory")) || "required".equalsIgnoreCase(t.values().get("type"));
            out.merge(t.values().get("modId").toLowerCase(Locale.ROOT), mandatory, (a, b) -> a || b);
        }
        return out;
    }

    /** Every {@code modId} the file mentions: declared mods and dependencies. */
    public static List<String> allModIds(String toml) {
        List<String> out = new ArrayList<>();
        for (Table t : parse(toml)) if (t.values().containsKey("modId")) out.add(t.values().get("modId"));
        return out;
    }

    private static String stripComment(String line) {
        char quote = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quote != 0) {
                if (c == '\\' && quote == '"') i++;
                else if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') quote = c;
            else if (c == '#') return line.substring(0, i);
        }
        return line;
    }

    private static int bracketDelta(String s) {
        int d = 0;
        char quote = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) { if (c == quote) quote = 0; }
            else if (c == '"' || c == '\'') quote = c;
            else if (c == '[') d++;
            else if (c == ']') d--;
        }
        return d;
    }
}

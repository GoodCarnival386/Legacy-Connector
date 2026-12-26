package org.kylebeep.legacyconnector.loader.transform;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The values of a Forge {@code .cfg} file by category and name, read as text: a booter library decides about mixins before the game's own configuration
 * classes may load. {@link #meets} compares a value with a mixin toggle's condition; null means the condition does not fit the value.
 */
final class ForgeConfigText {
    private static final String NAME = "(?:\"([^\"]*)\"|([^\\s\"=<{}]+))";
    private static final Pattern VALUE = Pattern.compile("\\s*(L?[A-Z]):" + NAME + "=(.*)");
    private static final Pattern LIST = Pattern.compile("\\s*(L?[A-Z]):" + NAME + "\\s*<\\s*");
    private static final Pattern CATEGORY = Pattern.compile("\\s*" + NAME + "\\s*\\{\\s*");

    /** One property ({@code value}, or {@code list} for a list) or one category ({@code type} null, {@code list} its entries' names). */
    record Entry(String type, String value, List<String> list, boolean plainList) {}

    private final Map<String, Map<String, Entry>> properties = new HashMap<>();
    private final Map<String, Entry> byName = new HashMap<>();
    private final Map<String, Entry> categories = new LinkedHashMap<>();

    static ForgeConfigText parse(List<String> lines) {
        ForgeConfigText out = new ForgeConfigText();
        Deque<String> path = new ArrayDeque<>();
        String type = null, name = null;
        List<String> items = null;
        boolean plain = true;
        int depth = 0;   // of the maps and lists inside a list
        for (String line : lines) {
            String t = line.trim();
            Matcher m;
            if (items != null) {
                boolean opens = t.equals("{") || t.equals("<") || depth > 0 && (LIST.matcher(line).matches() || CATEGORY.matcher(line).matches());
                if (depth == 0 && t.equals(">")) {
                    out.add(path, name, new Entry(type, null, items, plain));
                    items = null;
                } else if (opens) {
                    if (depth++ == 0) items.add(t);
                    plain = false;
                } else if (depth > 0) {
                    if (t.equals("}") || t.equals(">")) depth--;
                } else if (!t.isEmpty()) {
                    items.add(t);
                }
            } else if (t.isEmpty() || t.startsWith("#") || t.startsWith("~")) {
                continue;
            } else if (t.equals("}")) {
                path.pollLast();
            } else if ((m = VALUE.matcher(line)).matches()) {
                out.add(path, name(m, 2), new Entry(m.group(1), m.group(4).trim(), null, false));
            } else if ((m = LIST.matcher(line)).matches()) {
                type = m.group(1);
                name = name(m, 2);
                items = new ArrayList<>();
                plain = true;
                depth = 0;
            } else if ((m = CATEGORY.matcher(line)).matches()) {
                String own = name(m, 1);
                out.inCategory(path, own);
                path.addLast(own);
                out.categories.putIfAbsent(key(path), new Entry(null, null, new ArrayList<>(), false));
            }
        }
        return out;
    }

    private static String name(Matcher m, int quoted) {
        return m.group(quoted) != null ? m.group(quoted) : m.group(quoted + 1);
    }

    private static String key(Deque<String> path) {
        return String.join(".", path).toLowerCase(Locale.ENGLISH);
    }

    private void add(Deque<String> path, String name, Entry e) {
        properties.computeIfAbsent(key(path), k -> new HashMap<>()).putIfAbsent(name, e);
        byName.putIfAbsent(name, e);
        inCategory(path, name);
    }

    private void inCategory(Deque<String> path, String name) {
        Entry c = categories.get(key(path));
        if (c != null) c.list.add(name);
    }

    /** The property, or (for a condition on emptiness) the category of that name; {@code category} null: the first of the name in the file. */
    Entry find(String category, String name, boolean orCategory) {
        Entry e = category == null ? byName.get(name) : properties.getOrDefault(category.toLowerCase(Locale.ENGLISH), Map.of()).get(name);
        if (e != null || !orCategory) return e;
        String own = name.toLowerCase(Locale.ENGLISH);
        if (category != null) return categories.get(category.isEmpty() ? own : category.toLowerCase(Locale.ENGLISH) + "." + own);
        for (var c : categories.entrySet()) if (c.getKey().equals(own) || c.getKey().endsWith("." + own)) return c.getValue();
        return null;
    }

    static boolean aboutEmptiness(String condition) {
        return condition.equals("EMPTY") || condition.equals("NOT_EMPTY");
    }

    static Boolean meets(Entry e, String condition, String other) {
        switch (condition) {
            case "TRUE", "FALSE" -> {
                if (e.value == null || !e.value.equalsIgnoreCase("true") && !e.value.equalsIgnoreCase("false")) return null;
                return Boolean.parseBoolean(e.value) == condition.equals("TRUE");
            }
            case "EQUALS", "NOT_EQUALS" -> {
                if (e.value == null) return null;
                BigDecimal a = number(e.value), b = number(other);
                boolean equal = a != null && b != null ? a.compareTo(b) == 0 : e.value.equals(other);
                return equal == condition.equals("EQUALS");
            }
            case "GREATER", "GREATER_OR_EQUAL", "LESS", "LESS_OR_EQUAL" -> {
                BigDecimal a = e.value == null ? null : number(e.value), b = number(other);
                if (a == null || b == null) return null;
                int c = a.compareTo(b);
                return switch (condition) {
                    case "GREATER" -> c > 0;
                    case "GREATER_OR_EQUAL" -> c >= 0;
                    case "LESS" -> c < 0;
                    default -> c <= 0;
                };
            }
            case "EMPTY", "NOT_EMPTY" -> {
                if (e.list == null && !"S".equals(e.type)) return null;
                return (e.list != null ? e.list.isEmpty() : e.value.isEmpty()) == condition.equals("EMPTY");
            }
            case "CONTAINS" -> {
                return e.list != null && e.plainList ? e.list.contains(other.trim()) : null;
            }
            default -> {
                return null;
            }
        }
    }

    private static BigDecimal number(String s) {
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * Mods that load with their copies of Minecraft 1.21.1 content switched off ({@code backport-copies.tsv}): they bring content of their own beside it, so
 * leaving them out ({@link BackportMods}) would lose that. The loader decides which mods it applies to, by id and mod version, and tells the runtime
 * ({@link LoaderFlags#BACKPORT_COPIES}), which answers the mod's switches and translates what a world holds of the copies. One switch can add copies and, with
 * another mod there, content of the mod's own ({@code backport-own.tsv}): the loader sees the mods and the jar, so it names those switches too.
 */
public final class BackportCopies {
    /** {@code true} (default) switches the copies off, {@code false} keeps them, a comma separated list of the mod's own switches keeps those. */
    public static final String KEY = "mods.disableBackportCopies";
    private static final String CONFIG = "config/legacyconnector.properties";

    /** {@code first} and {@code last}: the oldest and the newest version of the mod compared with the game. The oldest one's successors are taken too. */
    record Row(String id, Set<String> versions, String first, String last, String content) {}

    /** The {@code switches} add content of the mod's own when one of {@code mods} loads (none named: always) and the jar has {@code file}. */
    record Own(String id, List<String> switches, Set<String> mods, String file) {}

    private static final Map<String, Row> ROWS = new LinkedHashMap<>();
    private static final List<Own> OWN = new ArrayList<>();

    static {
        for (String[] c : lines("backport-copies.tsv")) {
            String[] compared = c[2].trim().split("\\.\\.(?=\\d)");
            ROWS.put(lower(c[0]), new Row(lower(c[0]), Set.of(c[1].trim().split(",")), compared[0], compared[compared.length - 1], c[3].trim()));
        }
        for (String[] c : lines("backport-own.tsv")) {
            OWN.add(new Own(lower(c[0]), List.of(c[1].trim().split(",")), c[2].isBlank() ? Set.of() : Set.of(lower(c[2]).split(",")), c[3].trim()));
        }
    }

    private static volatile boolean disable = true;
    private static volatile Set<String> keep = Set.of();

    private BackportCopies() {}

    private static List<String[]> lines(String table) {
        List<String[]> out = new ArrayList<>();
        try (java.io.InputStream in = BackportCopies.class.getResourceAsStream("/legacyconnector/" + table)) {
            if (in == null) throw new IllegalStateException(table + " is missing from the loader");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] c = line.split("\t", -1);
                if (c.length != 4) throw new IllegalStateException(table + ": " + line);
                out.add(c);
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return out;
    }

    private static String lower(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }

    static Map<String, Row> table() {
        return ROWS;
    }

    static List<Own> own() {
        return OWN;
    }

    /** The numbers a version starts with ({@code 2.7.12-GTNH}: 2, 7, 12); empty when it starts with none. */
    private static List<Integer> numbers(String version) {
        List<Integer> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\G\\.?(\\d{1,9})").matcher(version.trim());
        while (m.find()) out.add(Integer.parseInt(m.group(1)));
        return out;
    }

    /** Whether the version {@code a} is older than {@code b}. */
    static boolean older(String a, String b) {
        List<Integer> x = numbers(a), y = numbers(b);
        for (int i = 0; i < Math.max(x.size(), y.size()); i++) {
            int d = Integer.compare(i < x.size() ? x.get(i) : 0, i < y.size() ? y.get(i) : 0);
            if (d != 0) return d < 0;
        }
        return false;
    }

    /** The switches that must stay on for content of the mod's own. */
    private static Set<String> own(Row r, LegacyJar jar, List<LegacyJar> loading) {
        Set<String> out = new TreeSet<>();
        for (Own own : OWN) {
            if (!own.id().equals(r.id()) || !has(jar, own.file())) continue;
            boolean there = own.mods().isEmpty();
            for (LegacyJar other : loading) {
                for (LegacyModDecl mod : other.mods) there |= other.version == jar.version && mod.legacyId != null && own.mods().contains(lower(mod.legacyId));
            }
            if (there) for (String s : own.switches()) if (!keep.contains(s)) out.add("+" + s);
        }
        return out;
    }

    private static boolean has(LegacyJar jar, String file) {
        if (jar.path == null) return false;
        java.nio.file.Path path = jar.existing();
        if (!java.nio.file.Files.isRegularFile(path)) return false;
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(path.toFile())) {
            return zip.getEntry(file) != null;
        } catch (IOException e) {
            return false;
        }
    }

    /** Reads {@link #KEY} (called when the config is read at startup). */
    static void configure(Properties config) {
        String prop = LoaderFlags.DISABLE_BACKPORT_COPIES.get();
        String value = (prop != null && !prop.isBlank() ? prop : config.getProperty(KEY, "true")).trim();
        disable = !value.equalsIgnoreCase("false");
        Set<String> kept = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (disable && !value.equalsIgnoreCase("true")) for (String s : value.split(",")) if (!s.isBlank()) kept.add(s.trim());
        keep = Collections.unmodifiableSet(kept);
    }

    private static Row row(LegacyModDecl mod, LegacyJar jar) {
        Row r = mod.legacyId == null ? null : ROWS.get(mod.legacyId.toLowerCase(Locale.ROOT));
        LegacyVersion mc = jar.sourceVersion != null ? jar.sourceVersion : jar.version;
        return r != null && mc != null && r.versions().contains(mc.id()) ? r : null;
    }

    /**
     * Notes in the report for every listed mod among the jars that load, and the value the runtime reads: {@code id}, or {@code id:kept,+standing} (see {@link #own}), one per mod,
     * separated by {@code ;}. Empty when no mod is concerned or the pack keeps the copies.
     */
    static String apply(List<LegacyJar> loading, java.util.function.BiConsumer<LegacyJar, String> note) {
        StringBuilder out = new StringBuilder();
        for (LegacyJar jar : loading) {
            for (LegacyModDecl mod : jar.mods) {
                Row r = row(mod, jar);
                if (r == null || !disable) continue;
                String version = BackportMods.version(mod, jar);
                if (version == null || numbers(version).isEmpty() || older(version, r.first())) {
                    note.accept(jar, "brings copies of Minecraft 1.21.1 content (" + r.content() + "); its version " + version + " has not been compared with Minecraft"
                            + " 1.21.1, so they stay on and may double the game's");
                    continue;
                }
                note.accept(jar, "its copies of Minecraft 1.21.1 content (" + r.content() + ") are off, the game's own are used, and the ones saved in a world become"
                        + " the game's for good" + (older(r.last(), version) ? " (version " + version + " is newer than the last one compared with the game, " + r.last()
                        + ": what is new in it is judged by its name, so a copy may still double the game's)" : "") + (keep.isEmpty() ? "" : " (kept on: " + String.join(", ", keep) + ")") + "; " + KEY + " = false in " + CONFIG + " keeps them");
                if (out.length() > 0) out.append(';');
                out.append(r.id());
                List<String> named = new ArrayList<>(keep);
                named.addAll(own(r, jar, loading));
                if (!named.isEmpty()) out.append(':').append(String.join(",", named));
            }
        }
        return out.toString();
    }
}

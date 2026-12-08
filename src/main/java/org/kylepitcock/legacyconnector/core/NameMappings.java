package org.kylepitcock.legacyconnector.core;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Readable names for legacy content whose own name is a number or unreadable (docs/wiki/Name-Mappings.md). One mechanism for every
 * kind: a legacy mod's dimension 100, its biome 40, its block {@code B12} each get a name under the mod's namespace.
 *
 * <p>Lookup order for one piece of content: the user's config entry ({@link Kind#configKey}, comma separated {@code modid:legacy:name}),
 * then the shipped list ({@code legacyconnector/names/<kind>.tsv}, columns modid, legacy id or name, readable name; mod-specific lists
 * under {@code legacyconnector/names/compat/}, named in its {@code index.txt}), then nothing: the caller derives the name from the
 * mod's own data as before. {@code default} in the config value stands for the shipped list, {@code none} turns names of that kind off.
 * A later entry for the same mod and legacy key replaces an earlier one. The names the layer used before stay aliases (each kind's
 * caller registers them), so existing worlds keep working.
 *
 * <p>Keyed by the legacy mod (its declared id or its NeoForge id, either matches), so two mods using the same number never collide.
 * Version neutral: 1.7.10, 1.12.2 and the versions running on their shims ask it.
 */
public final class NameMappings {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Names");

    /** A kind of named content; {@code numeric}: the legacy key is a number (a dimension id), else a number or a legacy name. */
    public enum Kind {
        DIMENSION("dimension", "dimensions.names", true),
        BIOME("biome", "biomes.names", false),
        /** Blocks and items share one list: a legacy block and its item block have one name. */
        BLOCK_ITEM("block-item", "blocks.names", false),
        /** Status effects of legacy potions ({@code <mod>:legacy_potion_<id>}). */
        EFFECT("effect", "effects.names", true);

        public final String file;
        public final String configKey;
        final boolean numeric;

        Kind(String file, String configKey, boolean numeric) {
            this.file = file;
            this.configKey = configKey;
            this.numeric = numeric;
        }
    }

    /** One mapping: the legacy mod (lower case), its legacy key (a number or a legacy name, lower case) and the readable name. */
    public record Entry(String mod, String legacy, String name) {}

    private static final Map<Kind, List<Entry>> SHIPPED = new EnumMap<>(Kind.class);
    private static final Map<Kind, Map<String, String>> ACTIVE = new EnumMap<>(Kind.class);

    private NameMappings() {}

    /**
     * The readable name (a resource path) of the content with one of the legacy keys (an id, a legacy name; either form) of the legacy
     * mod with the given ids (declared id, e.g. {@code MyMod}, and NeoForge id, e.g. {@code mymod}; either may be null), or null.
     */
    public static String name(Kind kind, String legacyModId, String modernModId, Object... legacyKeys) {
        String key = match(kind, legacyModId, modernModId, legacyKeys);
        return key == null ? null : active(kind).get(key);
    }

    /** Where the name of that content comes from: {@code config} (the user's entry), {@code list} (a shipped list) or {@code derived}. */
    public static String source(Kind kind, String legacyModId, String modernModId, Object... legacyKeys) {
        String key = match(kind, legacyModId, modernModId, legacyKeys);
        if (key == null) return "derived";
        int tab = key.indexOf('\t');
        return shipped(kind).contains(new Entry(key.substring(0, tab), key.substring(tab + 1), active(kind).get(key))) ? "list" : "config";
    }

    /** The active map key ({@code mod<TAB>legacy}) naming that content, or null. */
    private static String match(Kind kind, String legacyModId, String modernModId, Object... legacyKeys) {
        Map<String, String> active = active(kind);
        if (active.isEmpty()) return null;
        for (String mod : new String[] {lower(legacyModId), lower(modernModId)}) {
            if (mod == null) continue;
            for (Object key : legacyKeys) {
                if (key == null) continue;
                String k = mod + "\t" + lower(key.toString());
                if (active.containsKey(k)) return k;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ the resolved table (config/legacyconnector/names.txt)

    /** kind -> "mod<TAB>legacy" -> {id, source}: every piece of named content resolved so far (blocks and items only when renamed). */
    private static final Map<Kind, Map<String, String[]>> RESOLVED = new EnumMap<>(Kind.class);

    /** Records the id a piece of content resolved to, for {@link #writeResolved}. */
    public static void record(Kind kind, String mod, Object legacy, ResourceLocation id, String source) {
        if (mod == null || legacy == null || id == null) return;
        synchronized (RESOLVED) {
            RESOLVED.computeIfAbsent(kind, k -> new java.util.TreeMap<>(NameMappings::compareKeys))
                    .put(lower(mod) + "\t" + lower(legacy.toString()), new String[] {id.toString(), source});
        }
    }

    /** The resolved rows of a kind: mod, legacy key, id, source; sorted by mod, then key (numbers numerically). */
    public static List<String[]> resolved(Kind kind) {
        List<String[]> out = new ArrayList<>();
        synchronized (RESOLVED) {
            RESOLVED.getOrDefault(kind, Map.of()).forEach((k, v) -> {
                int tab = k.indexOf('\t');
                out.add(new String[] {k.substring(0, tab), k.substring(tab + 1), v[0], v[1]});
            });
        }
        return out;
    }

    /**
     * Writes every legacy dimension and biome and every renamed block or item resolved so far, with its mod, legacy id or key, the id it
     * resolved to and where the name came from, to a readable file (config/legacyconnector/names.txt): look names up there, not numbers.
     */
    public static void writeResolved(java.nio.file.Path file) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Legacy Connector: the names legacy content resolved to on the last start (docs/wiki/Name-Mappings.md). Written on every\n")
                .append("# server start; edits here are overwritten. To rename, set dimensions.names / biomes.names / blocks.names / effects.names in\n")
                .append("# config/legacyconnector.properties (modid:legacy:name). source: config (your entry), list (shipped), name (the mod's own name key),\n")
                .append("# derived (none: the id the layer always gave it).\n");
        for (Kind kind : Kind.values()) {
            List<String[]> rows = resolved(kind);
            sb.append("\n[").append(kind.file).append("] ").append(rows.size()).append(kind == Kind.BLOCK_ITEM ? " renamed\n" : "\n");
            int w0 = 3, w1 = 6, w2 = 2;
            for (String[] r : rows) {
                w0 = Math.max(w0, r[0].length());
                w1 = Math.max(w1, r[1].length());
                w2 = Math.max(w2, r[2].length());
            }
            String fmt = "%-" + w0 + "s  %-" + w1 + "s  %-" + w2 + "s  %s%n";
            sb.append(String.format(Locale.ROOT, fmt, "mod", "legacy", "id", "source"));
            for (String[] r : rows) sb.append(String.format(Locale.ROOT, fmt, (Object[]) r));
        }
        try {
            java.nio.file.Files.createDirectories(file.getParent());
            java.nio.file.Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Could not write {}", file, e);
        }
    }

    /**
     * A legacy name key as a resource path: formatting codes ({@code §o}) dropped, only the part after the last {@code prefix} or else
     * after the last dot (a key's own name, without the mod's or a category's qualifier), camel case split, lower case, other characters
     * as {@code _} ({@code potion.warpWard} -> {@code warp_ward}, {@code botania.potion.beer} -> {@code beer}, {@code Warp Ward} ->
     * {@code warp_ward}); null when nothing is left.
     */
    public static String readablePath(String raw, String prefix) {
        if (raw == null) return null;
        String s = raw.replaceAll("(?i)§[0-9a-fk-or]", "").strip();
        int at = prefix == null ? -1 : s.lastIndexOf(prefix);
        if (at >= 0) s = s.substring(at + prefix.length());
        if (s.lastIndexOf('.') >= 0 && !s.contains(" ")) s = s.substring(s.lastIndexOf('.') + 1);
        s = s.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
        s = s.replaceAll("[^a-z0-9/._-]+", "_").replaceAll("_+", "_").replaceAll("^[_./-]+|[_./-]+$", "");
        return s.isEmpty() || !ResourceLocation.isValidPath(s) ? null : s;
    }

    private static int compareKeys(String a, String b) {
        int ta = a.indexOf('\t'), tb = b.indexOf('\t');
        int c = a.substring(0, ta).compareTo(b.substring(0, tb));
        if (c != 0) return c;
        String ka = a.substring(ta + 1), kb = b.substring(tb + 1);
        Integer na = number(ka), nb = number(kb);
        if (na != null && nb != null) return Integer.compare(na, nb);
        if (na != null || nb != null) return na != null ? -1 : 1;
        return ka.compareTo(kb);
    }

    private static Integer number(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static final Map<Kind, Map<ResourceLocation, ResourceLocation>> ALIASES = new EnumMap<>(Kind.class);

    /**
     * The id of a piece of content whose derived id (the name the layer gave it before, from the mod's own data) is {@code derived}:
     * the mapped name in the same namespace when a list names it, else {@code derived}. A renamed id keeps {@code derived} as an alias
     * ({@link #aliases}), so saved worlds and recipes still resolve.
     */
    public static ResourceLocation mapped(Kind kind, ResourceLocation derived, String legacyModId, Object... legacyKeys) {
        String name = name(kind, legacyModId, derived.getNamespace(), legacyKeys);
        Object first = null;
        for (Object k : legacyKeys) if (first == null) first = k;
        if (name == null || name.equals(derived.getPath())) {
            if (kind != Kind.BLOCK_ITEM) record(kind, derived.getNamespace(), first, derived, name == null ? "derived" : source(kind, legacyModId, derived.getNamespace(), legacyKeys));
            return derived;
        }
        ResourceLocation now = ResourceLocation.fromNamespaceAndPath(derived.getNamespace(), name);
        synchronized (ALIASES) {
            ALIASES.computeIfAbsent(kind, k -> new LinkedHashMap<>()).putIfAbsent(derived, now);
        }
        record(kind, derived.getNamespace(), first, now, source(kind, legacyModId, derived.getNamespace(), legacyKeys));
        return now;
    }

    /** The id the layer derived for a renamed id (its alias), or the id itself. */
    public static ResourceLocation derived(Kind kind, ResourceLocation id) {
        synchronized (ALIASES) {
            for (var e : ALIASES.getOrDefault(kind, Map.of()).entrySet()) if (e.getValue().equals(id)) return e.getKey();
        }
        return id;
    }

    /**
     * The id of subtype {@code sub} of content whose (possibly mapped) id is {@code base} ({@code <base>_<sub>}: an item's damage
     * variant, a flattened block subtype): the list's name for the derived subtype path ({@code b3_1}) when it has one, else the
     * base's name with the suffix. Sub 0 is the base itself. A renamed subtype keeps its derived id as an alias.
     */
    public static ResourceLocation subtype(Kind kind, ResourceLocation base, int sub, String legacyModId) {
        if (sub == 0) return base;
        ResourceLocation from = derived(kind, base);
        ResourceLocation derivedSub = ResourceLocation.fromNamespaceAndPath(from.getNamespace(), from.getPath() + "_" + sub);
        String name = name(kind, legacyModId, base.getNamespace(), derivedSub.getPath());
        ResourceLocation now = name != null ? ResourceLocation.fromNamespaceAndPath(base.getNamespace(), name)
                : ResourceLocation.fromNamespaceAndPath(base.getNamespace(), base.getPath() + "_" + sub);
        if (!now.equals(derivedSub)) {
            synchronized (ALIASES) {
                ALIASES.computeIfAbsent(kind, k -> new LinkedHashMap<>()).putIfAbsent(derivedSub, now);
            }
            record(kind, base.getNamespace(), derivedSub.getPath(), now,
                    name != null ? source(kind, legacyModId, base.getNamespace(), derivedSub.getPath()) : source(kind, legacyModId, base.getNamespace(), from.getPath())); // follows its base
        }
        return now;
    }

    /** Old id -> mapped id of the content of a kind renamed so far. */
    public static Map<ResourceLocation, ResourceLocation> aliases(Kind kind) {
        synchronized (ALIASES) {
            return Map.copyOf(ALIASES.getOrDefault(kind, Map.of()));
        }
    }

    /**
     * Adds the aliases of a kind to a registry (old id -> mapped id), skipping an old id the registry holds itself. Static registries take
     * them at registration; data pack registries (biomes) each time the server has loaded them, before any level reads a chunk.
     */
    public static void addAliases(Kind kind, net.minecraft.core.Registry<?> registry) {
        aliases(kind).forEach((old, now) -> {
            if (registry.containsKey(old)) return;
            try {
                registry.addAlias(old, now);
            } catch (IllegalArgumentException e) {
                LOG.debug("{} alias {} -> {} not added: {}", kind.file, old, now, e.getMessage());
            }
        });
    }

    /** The entries in force for a kind (config value expanded), parsed once. */
    public static List<Entry> entries(Kind kind) {
        List<Entry> out = new ArrayList<>();
        active(kind).forEach((k, name) -> {
            int tab = k.indexOf('\t');
            out.add(new Entry(k.substring(0, tab), k.substring(tab + 1), name));
        });
        return out;
    }

    private static Map<String, String> active(Kind kind) {
        synchronized (ACTIVE) {
            Map<String, String> m = ACTIVE.get(kind);
            if (m == null) {
                m = new HashMap<>();
                for (Entry e : parse(kind, LegacyConfig.names(kind.configKey))) m.put(e.mod + "\t" + e.legacy, e.name);
                ACTIVE.put(kind, m);
            }
            return m;
        }
    }

    /** The shipped list of a kind ({@code default}). */
    public static List<Entry> shipped(Kind kind) {
        synchronized (SHIPPED) {
            return SHIPPED.computeIfAbsent(kind, NameMappings::readShipped);
        }
    }

    /** Parses a config value of a kind: entries, {@code default}, {@code none}. For tests and {@link #active}. */
    public static List<Entry> parse(Kind kind, String value) {
        Map<String, Entry> out = new LinkedHashMap<>(); // mod + key -> entry; a later entry replaces an earlier one
        List<Entry> parts = new ArrayList<>();
        for (String p : value.split(",")) {
            String t = p.trim();
            if (t.isEmpty()) continue;
            if (t.equalsIgnoreCase("none")) return List.of();
            if (t.equalsIgnoreCase("default")) {
                parts.addAll(shipped(kind));
                continue;
            }
            // modid:legacy:name; a numeric legacy id may be negative
            int first = t.indexOf(':'), last = t.lastIndexOf(':');
            if (first <= 0 || last <= first + 1 || last == t.length() - 1) {
                LOG.warn("{}: '{}' is not modid:legacyId:name; ignored", kind.configKey, t);
                continue;
            }
            Entry e = entry(kind, t.substring(0, first), t.substring(first + 1, last), t.substring(last + 1), kind.configKey);
            if (e != null) parts.add(e);
        }
        for (Entry e : parts) out.put(e.mod + "\t" + e.legacy, e);
        return List.copyOf(out.values());
    }

    /** A checked entry, or null (logged) when the key or the name is not valid for the kind. */
    static Entry entry(Kind kind, String mod, String legacy, String name, String source) {
        String m = mod.trim().toLowerCase(Locale.ROOT), l = legacy.trim().toLowerCase(Locale.ROOT), n = name.trim().toLowerCase(Locale.ROOT);
        if (m.isEmpty() || l.isEmpty()) {
            LOG.warn("{}: '{}:{}:{}' has no mod or legacy key; ignored", source, mod, legacy, name);
            return null;
        }
        if (kind.numeric) {
            try {
                l = Integer.toString(Integer.parseInt(l));
            } catch (NumberFormatException ex) {
                LOG.warn("{}: '{}:{}:{}' has no numeric id; ignored", source, mod, legacy, name);
                return null;
            }
        }
        if (!ResourceLocation.isValidPath(n) || n.isEmpty() || (kind == Kind.DIMENSION && n.startsWith("dim_"))) {
            LOG.warn("{}: '{}' is not a valid name (lower case letters, digits, _ - . /{}); ignored", source, n,
                    kind == Kind.DIMENSION ? ", not dim_..." : "");
            return null;
        }
        return new Entry(m, l, n);
    }

    private static List<Entry> readShipped(Kind kind) {
        List<Entry> out = new ArrayList<>();
        read("/legacyconnector/names/" + kind.file + ".tsv", kind, out);
        // mod-specific lists (a compat path, labelled per mod and easy to remove): legacyconnector/names/compat/index.txt names them
        String index = text("/legacyconnector/names/compat/index.txt");
        if (index != null) {
            for (String line : index.split("\\R")) {
                String f = line.strip();
                if (!f.isEmpty() && !f.startsWith("#") && f.endsWith("-" + kind.file + ".tsv")) read("/legacyconnector/names/compat/" + f, kind, out);
            }
        }
        return List.copyOf(out);
    }

    private static void read(String resource, Kind kind, List<Entry> out) {
        String text = text(resource);
        if (text == null) return;
        for (String line : text.split("\\R")) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] cols = line.split("\t");
            if (cols.length < 3) {
                LOG.warn("{}: '{}' is not modid<TAB>legacy<TAB>name; ignored", resource, line);
                continue;
            }
            Entry e = entry(kind, cols[0], cols[1], cols[2], resource);
            if (e != null) out.add(e);
        }
    }

    private static String text(String resource) {
        try (InputStream in = NameMappings.class.getResourceAsStream(resource)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Could not read {}", resource, e);
            return null;
        }
    }

    private static String lower(String s) {
        return s == null ? null : s.toLowerCase(Locale.ROOT);
    }

    /** For tests: the config value of a kind (null: forget it, read the config again), and no aliases recorded so far. */
    static void configureForTest(Kind kind, String value) {
        synchronized (ACTIVE) {
            if (value == null) ACTIVE.remove(kind);
            else {
                Map<String, String> m = new HashMap<>();
                for (Entry e : parse(kind, value)) m.put(e.mod + "\t" + e.legacy, e.name);
                ACTIVE.put(kind, m);
            }
        }
        synchronized (RESOLVED) {
            RESOLVED.remove(kind);
        }
        synchronized (ALIASES) {
            ALIASES.remove(kind);
        }
    }
}

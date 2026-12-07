package org.kylepitcock.legacyconnector.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Names of legacy mod dimensions ({@code dimensions.names}). A legacy dimension is known by a number; without a name it becomes the level
 * {@code legacyconnector:dim_<id>}. An entry {@code modid:id:name} gives the dimension {@code id}, when mod {@code modid} registers it, the
 * level {@code <mod namespace>:<name>} instead ({@code mymod:7:deep_realm} makes {@code mymod:deep_realm}). The mod namespace is the
 * NeoForge id of that legacy mod (its registry namespace, or the separate id it gets when a modern mod already uses the name), so a name
 * never takes the key of a modern mod's own dimension. {@code default} in the list stands for the built-in entries ({@code legacyconnector/dimension-names.txt} (mods' default
 * dimension ids, checked against their jars); {@code none} turns names off. An entry for the same mod and id replaces a default one.
 *
 * <p>The old {@code legacyconnector:dim_<id>} key stays an alias: commands, saved players and the folder of an existing world keep working
 * (see the 1.7.10 {@code LegacyDimensions}). Version neutral: the 1.7.10 layer (and the versions running on its shim) asks it today.
 */
public final class DimensionNames {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");

    /** Built-in names ({@code default}): data, read from {@code legacyconnector/dimension-names.txt} (one entry per line, # comments). */
    static final List<String> DEFAULTS = readDefaults();

    private static List<String> readDefaults() {
        List<String> out = new ArrayList<>();
        try (var in = DimensionNames.class.getResourceAsStream("/legacyconnector/dimension-names.txt")) {
            if (in == null) return List.of();
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                String t = line.strip();
                if (!t.isEmpty() && !t.startsWith("#")) out.add(t);
            }
        } catch (java.io.IOException e) {
            LOG.warn("Could not read the built-in dimension names", e);
        }
        return List.copyOf(out);
    }

    record Entry(String mod, int id, String name) {}

    private static volatile List<Entry> entries;

    private DimensionNames() {}

    /** The configured entries ({@code dimensions.names}, {@code default} expanded), parsed once. */
    static List<Entry> entries() {
        List<Entry> e = entries;
        if (e == null) entries = e = parse(LegacyConfig.dimensionNames());
        return e;
    }

    /** For tests: parses a {@code dimensions.names} value. */
    static List<Entry> parse(String value) {
        Map<String, Entry> out = new LinkedHashMap<>(); // mod:id -> entry; a later entry replaces an earlier one
        List<String> parts = new ArrayList<>();
        for (String p : value.split(",")) {
            String t = p.trim();
            if (t.isEmpty()) continue;
            if (t.equalsIgnoreCase("none")) return List.of();
            if (t.equalsIgnoreCase("default")) parts.addAll(DEFAULTS);
            else parts.add(t);
        }
        for (String t : parts) {
            // modid:id:name; the id may be negative
            int first = t.indexOf(':'), last = t.lastIndexOf(':');
            if (first <= 0 || last <= first + 1 || last == t.length() - 1) {
                LOG.warn("dimensions.names: '{}' is not modid:dimensionId:name; ignored", t);
                continue;
            }
            String mod = t.substring(0, first).trim().toLowerCase(Locale.ROOT);
            String name = t.substring(last + 1).trim().toLowerCase(Locale.ROOT);
            int id;
            try {
                id = Integer.parseInt(t.substring(first + 1, last).trim());
            } catch (NumberFormatException ex) {
                LOG.warn("dimensions.names: '{}' has no numeric dimension id; ignored", t);
                continue;
            }
            if (!ResourceLocation.isValidPath(name) || name.startsWith("dim_")) {
                LOG.warn("dimensions.names: '{}' is not a valid dimension name (lower case letters, digits, _ - . /, not dim_...); ignored", name);
                continue;
            }
            out.put(mod + ":" + id, new Entry(mod, id, name));
        }
        return List.copyOf(out.values());
    }

    /**
     * The name of dimension {@code id} registered by the legacy mod with the given ids (legacy id as declared, e.g. {@code MyMod}, and
     * NeoForge id, e.g. {@code mymod}; either may be null), or null when no entry names it.
     */
    public static String name(int id, String legacyModId, String modernModId) {
        String a = legacyModId == null ? null : legacyModId.toLowerCase(Locale.ROOT);
        String b = modernModId == null ? null : modernModId.toLowerCase(Locale.ROOT);
        for (Entry e : entries()) {
            if (e.id == id && (e.mod.equals(a) || e.mod.equals(b))) return e.name;
        }
        return null;
    }
}

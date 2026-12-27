package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A Fabric mod with a {@code mods.toml} that only asks Forge players for Sinytra Connector: it says {@code "connector:placeholder" = true} and there is no Forge
 * mod in it (Yttr, Continuity and Origins for 1.20.1). Every part of the layer that takes a {@code mods.toml} for a Forge mod asks here first.
 * <p>
 * The marker alone decides. A mandatory dependency on {@code connectormod} without it does not: a Forge mod may really need Connector, and no jar of the probe
 * sets has that dependency without the marker.
 */
public final class ConnectorPlaceholder {
    private static final Pattern MARK = Pattern.compile("(?m)^[^#\\r\\n]*[\"']connector:placeholder[\"']\\s*=\\s*true\\b");
    private static final List<String> TOMLS = List.of("META-INF/mods.toml", "META-INF/neoforge.mods.toml");
    /** The versions a placeholder's range is asked about: those the Fabric lane takes, and the host. */
    private static final List<String> VERSIONS = List.of("1.16.2", "1.16.3", "1.16.4", "1.16.5", "1.18", "1.18.1", "1.18.2", "1.19", "1.19.1", "1.19.2", "1.20", "1.20.1", "1.21.1");

    private ConnectorPlaceholder() {}

    public static boolean is(ZipFile zip) throws IOException {
        if (zip.getEntry("fabric.mod.json") == null) return false; // nothing for Connector to load: whatever it says, it is read as before
        for (String toml : TOMLS) if (MARK.matcher(text(zip, toml)).find()) return true;
        return false;
    }

    public static boolean is(java.nio.file.Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return is(zip);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** The versions of {@code VERSIONS} the placeholder's {@code minecraft} dependency admits; empty when it names none. */
    public static List<String> minecraft(ZipFile zip) throws IOException {
        List<String> out = new ArrayList<>();
        List<String> ranges = new ArrayList<>();
        for (String toml : TOMLS) {
            String range = LegacyJarInspector.dependencyRange(text(zip, toml), "minecraft");
            if (range != null) ranges.add(range);
        }
        // both files of a jar count: one that says 1.21.1 for NeoForge is Connector's own on this host
        for (String v : VERSIONS) {
            int[] parts = java.util.Arrays.stream((v.length() - v.replace(".", "").length() == 1 ? v + ".0" : v).split("\\.")).mapToInt(Integer::parseInt).toArray();
            if (ranges.stream().anyMatch(r -> LegacyJarInspector.rangeContains(r, parts))) out.add(v);
        }
        return out;
    }

    /** The id the placeholder's {@code [[mods]]} table declares, which is that of the mod inside; null when there is none. */
    public static String modId(ZipFile zip) throws IOException {
        for (String toml : TOMLS) for (String id : Forge1201Holdbacks.modIds(text(zip, toml))) return id;
        return null;
    }

    private static String text(ZipFile zip, String name) throws IOException {
        ZipEntry e = zip.getEntry(name);
        if (e == null) return "";
        try (InputStream in = zip.getInputStream(e)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}

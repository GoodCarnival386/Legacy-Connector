package org.kylebeep.legacyconnector.loader.resource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * The packs inside a jar besides its own {@code data/} and {@code assets/}: a mod adds them itself through Forge's pack finder event (an option the player
 * turns on, a data pack that is always on and overrides another mod's files). They hold the same old formats, so every conversion of the jar's data runs
 * over each of them as well, as a pack of its own.
 *
 * <p>A pack is a folder with its own {@code pack.mcmeta}, or one outside {@code data/} and {@code assets/} that holds {@code data/<namespace>/} or
 * {@code assets/<namespace>/} (a mod may describe the pack in code), or a zip with a {@code pack.mcmeta}. An overlay folder the {@code pack.mcmeta} of the
 * jar names belongs to the jar's own pack.
 */
public final class JarPacks {
    private static final Pattern INNER = Pattern.compile("(?!data/|assets/|META-INF/)(.+?)/(?:data|assets)/[a-z0-9_.-]+/.+\\.(?:json|mcfunction|mcmeta|nbt|png)");

    private JarPacks() {}

    /** Runs a conversion over the jar's own pack and over each pack inside it (paths as in a pack of its own); everything keeps its place in the jar. */
    public static Map<String, byte[]> convertEach(Map<String, byte[]> entries, UnaryOperator<Map<String, byte[]>> conversion) {
        List<String> roots = roots(entries);
        Map<String, byte[]> own = new LinkedHashMap<>();
        Map<String, Map<String, byte[]>> inner = new LinkedHashMap<>();
        for (var e : entries.entrySet()) {
            String root = rootOf(e.getKey(), roots);
            if (root == null) own.put(e.getKey(), e.getValue());
            else inner.computeIfAbsent(root, r -> new LinkedHashMap<>()).put(e.getKey().substring(root.length() + 1), e.getValue());
        }
        Map<String, byte[]> out = new LinkedHashMap<>(conversion.apply(own));
        for (var pack : inner.entrySet()) {
            for (var e : conversion.apply(pack.getValue()).entrySet()) out.put(pack.getKey() + "/" + e.getKey(), e.getValue());
        }
        for (var e : out.entrySet()) if (e.getKey().endsWith(".zip")) e.setValue(convertZip(e.getValue(), conversion));
        return out;
    }

    private static String rootOf(String name, List<String> roots) {
        for (String r : roots) if (name.startsWith(r) && name.length() > r.length() && name.charAt(r.length()) == '/') return r;
        return null;
    }

    /** The folders of the packs inside the jar, none within another. */
    static List<String> roots(Map<String, byte[]> entries) {
        Collection<String> names = entries.keySet();
        byte[] own = entries.get("pack.mcmeta");
        String ownMeta = own == null ? "" : new String(own, StandardCharsets.UTF_8);
        Set<String> found = new TreeSet<>(Comparator.comparingInt(String::length).thenComparing(Comparator.naturalOrder()));
        for (String n : names) {
            if (n.endsWith("/pack.mcmeta")) {
                String root = n.substring(0, n.length() - "/pack.mcmeta".length());
                if (holdsPack(root + "/", names)) found.add(root);
            } else {
                Matcher m = INNER.matcher(n);
                if (m.matches()) found.add(m.group(1));
            }
        }
        List<String> roots = new ArrayList<>();
        for (String r : found) if (rootOf(r, roots) == null && !ownMeta.contains("\"" + r + "\"")) roots.add(r);
        return roots;
    }

    private static boolean holdsPack(String folder, Collection<String> names) {
        for (String n : names) {
            if (n.startsWith(folder) && (n.startsWith("/data/", folder.length() - 1) || n.startsWith("/assets/", folder.length() - 1)
                    || n.indexOf("/data/", folder.length()) > 0 || n.indexOf("/assets/", folder.length()) > 0)) return true;
        }
        return false;
    }

    /** A zip that is a pack, converted; any other file, and one the conversion does not change, as it is. */
    private static byte[] convertZip(byte[] zip, UnaryOperator<Map<String, byte[]>> conversion) {
        try {
            Map<String, byte[]> entries = new LinkedHashMap<>();
            Set<String> folders = new LinkedHashSet<>();
            try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
                for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                    if (e.isDirectory()) folders.add(e.getName());
                    else entries.put(e.getName(), in.readAllBytes());
                }
            }
            if (!entries.containsKey("pack.mcmeta")) return zip;
            Map<String, byte[]> converted = conversion.apply(entries);
            if (same(entries, converted)) return zip;
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(zip.length);
            try (ZipOutputStream out = new ZipOutputStream(bytes)) {
                for (String folder : folders) put(out, folder, new byte[0]);
                for (var e : converted.entrySet()) put(out, e.getKey(), e.getValue());
            }
            return bytes.toByteArray();
        } catch (IOException | RuntimeException e) {
            return zip; // not a zip this can read: the mod's own business
        }
    }

    private static void put(ZipOutputStream out, String name, byte[] data) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        entry.setTime(0L); // the same jar gives the same bytes
        out.putNextEntry(entry);
        out.write(data);
        out.closeEntry();
    }

    private static boolean same(Map<String, byte[]> a, Map<String, byte[]> b) {
        if (!a.keySet().equals(b.keySet())) return false;
        for (var e : a.entrySet()) if (!java.util.Arrays.equals(e.getValue(), b.get(e.getKey()))) return false;
        return true;
    }
}

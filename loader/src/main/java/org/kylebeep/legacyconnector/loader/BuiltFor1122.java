package org.kylebeep.legacyconnector.loader;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Which of 1.8.9 to 1.12.2 a jar was built for when the versions it accepts span several of them ({@code [1.11.2,)}, {@code [1.9.4,1.10.2]}): such a range
 * says where the mod may start, not whose names and signatures its classes carry. The version folder it lies in does (the user's own word), unless its
 * {@code mcmod.info} names a later one, or else the one version {@code mcmod.info} names. Classes that use names or member ids of a later version
 * contradict both (an {@code mcmod.info} nobody updated), and the jar stays with the range's newest version.
 */
final class BuiltFor1122 {
    private BuiltFor1122() {}

    private static final Pattern VERSION = Pattern.compile("(?<![\\d.])1\\.(\\d+)(?:\\.\\d+)*");

    record Found(LegacyVersion version, String evidence) {}

    /** The older version with the reason; null when the jar accepts one version only, or nothing tells. */
    static Found find(ZipFile zip, LegacyJar jar, Map<String, JsonObject> infos) {
        String spec = null;
        for (LegacyModDecl decl : jar.mods) {
            if (decl.acceptedMinecraftVersions == null || !spansSeveral(decl.acceptedMinecraftVersions)) continue;
            spec = decl.acceptedMinecraftVersions;
            break;
        }
        if (spec == null) return null;
        TreeSet<Integer> named = new TreeSet<>();
        String mcversion = null;
        for (JsonObject info : infos.values()) {
            if (!info.has("mcversion") || !info.get("mcversion").isJsonPrimitive()) continue;
            String text = info.get("mcversion").getAsString().strip();
            Matcher m = VERSION.matcher(text);
            while (m.find()) {
                named.add(Integer.parseInt(m.group(1)));
                mcversion = text;
            }
            if (text.indexOf('[') >= 0 || text.indexOf('(') >= 0) return null; // a range again
        }
        var folder = jar.path == null || jar.path.toAbsolutePath().getParent() == null ? null : jar.path.toAbsolutePath().getParent().getFileName();
        int minor = folder == null ? -1 : switch (folder.toString()) {
            case Mc189Jars.FOLDER -> 8;
            case Mc194Jars.FOLDER -> 9;
            case Mc1102Jars.FOLDER -> 10;
            case Mc1112Jars.FOLDER -> 11;
            default -> -1;
        };
        String said = "the file is in mods/" + folder + "/";
        if (minor < 0 || !named.isEmpty() && named.last() > minor) {
            minor = named.size() == 1 ? named.first() : -1;
            said = "mcmod.info mcversion=" + mcversion;
        }
        LegacyVersion version = switch (minor) {
            case 8 -> Mc189Jars.enabled() ? LegacyVersion.V1_8_9 : null;
            case 9 -> Mc194Jars.enabled() ? LegacyVersion.V1_9_4 : null;
            case 10 -> Mc1102Jars.enabled() ? LegacyVersion.V1_10_2 : null;
            case 11 -> Mc1112Jars.enabled() ? LegacyVersion.V1_11_2 : null;
            default -> null;
        };
        if (version == null || !covers(spec, minor) || usesNewerNames(zip, minor) || usesLaterIds(zip, version)) return null;
        return new Found(version, said + ", accepted versions " + spec);
    }

    private static final LegacyVersion[] OLDEST_FIRST = {LegacyVersion.V1_8_9, LegacyVersion.V1_9_4, LegacyVersion.V1_10_2, LegacyVersion.V1_11_2, LegacyVersion.V1_12_2};

    private static boolean usesLaterIds(ZipFile zip, LegacyVersion version) {
        try {
            return hasLaterId(SrgIdVersion1122.usedIds(zip), version);
        } catch (IOException | RuntimeException unreadable) {
            return true; // nothing can be said
        }
    }

    /** Whether one of the member ids is in the name table of a version after {@code version} and in none up to it. A build without the tables says no. */
    static boolean hasLaterId(java.util.Set<String> used, LegacyVersion version) {
        var known = new java.util.HashSet<String>();
        var later = new java.util.HashSet<String>();
        boolean after = false;
        for (LegacyVersion v : OLDEST_FIRST) {
            var ids = org.kylebeep.legacyconnector.loader.mapping.McpMappings.ids(v);
            if (v == version && ids.isEmpty()) return false;
            (after ? later : known).addAll(ids);
            after |= v == version;
        }
        for (String id : used) if (later.contains(id) && !known.contains(id)) return true;
        return false;
    }

    static boolean spansSeveral(String spec) {
        int lines = 0;
        for (int minor = 8; minor <= 12; minor++) if (covers(spec, minor)) lines++;
        return lines > 1;
    }

    /** Whether a version of the line {@code 1.<minor>} is accepted. */
    static boolean covers(String spec, int minor) {
        if (spec.indexOf('[') < 0 && spec.indexOf('(') < 0) return Pattern.compile("(?<![\\d.])1\\." + minor + "(?!\\d)").matcher(spec).find();
        for (int patch = 0; patch <= 9; patch++) if (LegacyJarInspector.rangeContains(spec, new int[] {1, minor, patch})) return true;
        return false;
    }

    /** Game and Forge classes that came with 1.12, 1.11 and 1.9. */
    private static final String[] OF_12 = {"net/minecraft/client/util/ITooltipFlag", "net/minecraft/client/renderer/BufferBuilder", "net/minecraftforge/registries/"};
    private static final String[] OF_11 = {"net/minecraft/util/NonNullList"};
    private static final String[] OF_9 = {"net/minecraft/util/EnumHand", "net/minecraft/util/math/BlockPos", "net/minecraft/util/text/ITextComponent"};

    private static boolean usesNewerNames(ZipFile zip, int minor) {
        var names = new java.util.ArrayList<byte[]>();
        for (String s : OF_12) names.add(s.getBytes(StandardCharsets.ISO_8859_1));
        if (minor < 11) for (String s : OF_11) names.add(s.getBytes(StandardCharsets.ISO_8859_1));
        if (minor < 9) for (String s : OF_9) names.add(s.getBytes(StandardCharsets.ISO_8859_1));
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class")) continue;
            byte[] bytes;
            try (var in = zip.getInputStream(e)) {
                bytes = in.readAllBytes();
            } catch (IOException | RuntimeException unreadable) {
                return true; // nothing can be said
            }
            for (byte[] name : names) if (indexOf(bytes, name)) return true;
        }
        return false;
    }

    private static boolean indexOf(byte[] in, byte[] what) {
        outer:
        for (int i = 0; i + what.length <= in.length; i++) {
            if (in[i] != what[0]) continue;
            for (int j = 1; j < what.length; j++) if (in[i + j] != what[j]) continue outer;
            return true;
        }
        return false;
    }
}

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
 * says where the mod may start, not whose names and signatures its classes carry. The one version its {@code mcmod.info} names does, or the version
 * folder it lies in when that names none. Classes that use names of a later version contradict both, and the jar stays with the range's newest version.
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
        int minor;
        String said;
        if (named.isEmpty()) {
            var folder = jar.path == null || jar.path.toAbsolutePath().getParent() == null ? null : jar.path.toAbsolutePath().getParent().getFileName();
            minor = folder == null ? -1 : switch (folder.toString()) {
                case Mc189Jars.FOLDER -> 8;
                case Mc194Jars.FOLDER -> 9;
                case Mc1102Jars.FOLDER -> 10;
                case Mc1112Jars.FOLDER -> 11;
                default -> -1;
            };
            said = "the file is in mods/" + folder + "/";
        } else {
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
        if (version == null || !covers(spec, minor) || usesNewerNames(zip, minor)) return null;
        return new Found(version, said + ", accepted versions " + spec);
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

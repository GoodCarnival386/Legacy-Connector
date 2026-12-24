package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.loader.mapping.SrgMojangTable;

/**
 * The Minecraft version a Forge 1.17 to 1.20.1 jar was compiled against, read from the SRG member ids ({@code m_118983_}) in its classes: such a jar can
 * only name ids its own version's table has. The per-version detectors ({@link Mc1171Jars}, {@link Mc1182Jars}, {@link Mc1192Jars}) go by the metadata
 * first, and many jars declare nothing usable ({@code loaderVersion="[20,)"}, no {@code minecraft} dependency) or a left-over of another version; the
 * inspector asks this class last, and it changes their answer only when
 * <ul>
 *   <li>the chosen version's table lacks two ids or more that the jar uses (one alone may be a name in a string, see {@link Mc1192Jars}) and another
 *       version's table has them all, or</li>
 *   <li>the tables of both have them all, the metadata allows both, and the folder ({@code mods/1.17.1/}) or else the file name names the other one.</li>
 * </ul>
 * Several versions that fit equally well: the folder, then the file name, then the newest. A jar whose ids fit no single version (a jar with code for many
 * versions, or one of a version between these) keeps the detectors' answer.
 */
final class SrgIdVersion {
    private SrgIdVersion() {}

    /** The versions whose jars carry {@code m_}/{@code f_} ids and have a table here, newest first, with the highest Forge major of each. */
    private static final List<LegacyVersion> VERSIONS = List.of(LegacyVersion.V1_20_1, LegacyVersion.V1_19_2, LegacyVersion.V1_18_2, LegacyVersion.V1_17_1);

    /** The answer: a version of {@link #VERSIONS} other than the one asked about, and the report text. */
    record Found(LegacyVersion version, String evidence) {}

    private static int newestForge(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> 37;
            case V1_18_2 -> 40;
            case V1_19_2 -> 43;
            default -> 47;
        };
    }

    private static int[][] releases(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> new int[][] {{1, 17, 1}, {1, 17, 0}};
            case V1_18_2 -> new int[][] {{1, 18, 2}, {1, 18, 1}, {1, 18, 0}};
            case V1_19_2 -> new int[][] {{1, 19, 2}, {1, 19, 1}, {1, 19, 0}};
            default -> new int[][] {{1, 20, 1}, {1, 20, 0}};
        };
    }

    private static boolean enabled(LegacyVersion v) {
        return switch (v) {
            case V1_17_1 -> Mc1171Jars.enabled();
            case V1_18_2 -> Mc1182Jars.enabled();
            case V1_19_2 -> Mc1192Jars.enabled();
            default -> true;
        };
    }

    /**
     * A better version than {@code chosen} (the detectors' answer; {@link LegacyVersion#V1_20_1} when none of them claimed the jar), or null to keep it.
     * {@code mc} is the declared {@code minecraft} range (null: none), {@code forgeMajor} the lower bound of the Forge or loader range (-1: none).
     */
    static Found better(ZipFile zip, Path path, LegacyVersion chosen, String mc, int forgeMajor) throws IOException {
        if (chosen != LegacyVersion.V1_16_5 && !VERSIONS.contains(chosen)) return null;   // 1.15.2 and older jars: func_ ids, their own detectors
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*") || mc.contains("${");
        if (!wide && chosen != LegacyVersion.V1_16_5 && namesOnly(mc, chosen)) return null;
        Set<String> ids = ids(zip);
        if (ids == null || ids.isEmpty()) return null;
        List<LegacyVersion> fit = new ArrayList<>();
        for (LegacyVersion v : VERSIONS) if (enabled(v) && missing(v, ids).isEmpty()) fit.add(v);
        if (fit.isEmpty()) return null;
        LegacyVersion folder = folder(path), name = name(path);
        if (!fit.contains(chosen)) {
            LegacyVersion v = fit.contains(folder) ? folder : fit.contains(name) ? name : fit.get(0);
            List<String> without = chosen == LegacyVersion.V1_16_5 ? List.copyOf(ids) : missing(chosen, ids);
            if (without.size() < 2) return null;   // none: the chosen version is switched off here but fits
            String lacks = chosen == LegacyVersion.V1_16_5 ? "names of the form " + without.get(0) : without.get(0) + ", " + without.get(1);
            return new Found(v, "classes use only SRG ids " + v.id() + " has (" + ids.size() + ") and " + chosen.id() + " lacks " + lacks);
        }
        for (LegacyVersion v : new LegacyVersion[] {folder, name}) {
            if (v == null) continue;
            if (v == chosen) return null;
            if (!fit.contains(v) || forgeMajor > newestForge(v) || !wide && !allows(mc, v)) continue;
            return new Found(v, (v == folder ? "the file is in mods/" + v.id() + "/" : "the file name names it") + " and its " + ids.size() + " SRG ids fit");
        }
        return null;
    }

    private static boolean allows(String mc, LegacyVersion v) {
        for (int[] r : releases(v)) if (LegacyJarInspector.rangeContains(mc, r)) return true;
        return false;
    }

    /** The range allows {@code v} and no other version of the list. */
    private static boolean namesOnly(String mc, LegacyVersion v) {
        for (LegacyVersion o : VERSIONS) if (allows(mc, o) != (o == v)) return false;
        return true;
    }

    /** Up to two ids of the jar the version's table lacks. A build without that table lacks all of them: it cannot be chosen. */
    private static List<String> missing(LegacyVersion v, Set<String> ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            if (v == LegacyVersion.V1_20_1 ? SrgMojangTable.load().containsKey(id) : SrgMojangTable.has(v.id(), id)) continue;
            out.add(id);
            if (out.size() == 2) break;
        }
        return out;
    }

    private static LegacyVersion folder(Path path) {
        Path parent = path == null ? null : path.toAbsolutePath().getParent();
        if (parent == null || parent.getFileName() == null) return null;
        for (LegacyVersion v : VERSIONS) if (parent.getFileName().toString().equals(v.id())) return v;
        return null;
    }

    /** A full release number ({@code 1.17.1}, {@code 1.19.2}) or one marked as Minecraft's ({@code mc1.17}, {@code 1.17.x}); "1.18" alone may be the mod's own version. */
    private static final Pattern NAMED = Pattern.compile("(?i)(?:(?<=mc)|(?<![0-9.a-z]))1\\.(1[6-9]|2[0-9])(?:\\.([0-9]+|x))?(?![0-9])");

    /** The version of the list the file name names; null when it names none, or several, or another one. */
    static LegacyVersion name(Path path) {
        if (path == null || path.getFileName() == null) return null;
        String file = path.getFileName().toString();
        Set<LegacyVersion> named = new LinkedHashSet<>();
        for (Matcher m = NAMED.matcher(file); m.find(); ) {
            boolean marked = m.start() >= 2 && file.substring(m.start() - 2, m.start()).equalsIgnoreCase("mc");
            if (m.group(2) == null && !marked) continue;
            int patch = m.group(2) == null || m.group(2).equalsIgnoreCase("x") ? 0 : m.group(2).length() > 3 ? 999 : Integer.parseInt(m.group(2));
            LegacyVersion hit = null;
            for (LegacyVersion v : VERSIONS) for (int[] r : releases(v)) if (r[1] == Integer.parseInt(m.group(1)) && r[2] == patch) hit = v;
            named.add(hit);
        }
        return named.size() == 1 ? named.iterator().next() : null;
    }

    private static final Pattern ID = Pattern.compile("(?<![A-Za-z0-9_$])(?:[mf]_\\d+_|func_\\d+_[A-Za-z]+_?|field_\\d+_[A-Za-z]+_?)(?![A-Za-z0-9_$])");

    /** The distinct {@code m_}/{@code f_} ids in the jar's classes; null when it also carries {@code func_}/{@code field_} ids (code for 1.16.5 and older). */
    private static Set<String> ids(ZipFile zip) throws IOException {
        Set<String> out = new TreeSet<>();
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) continue;
            String bytes;
            try (InputStream in = zip.getInputStream(e)) {
                bytes = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
            }
            for (Matcher m = ID.matcher(bytes); m.find(); ) {
                if (m.group().startsWith("fu") || m.group().startsWith("fi")) return null;
                out.add(m.group());
            }
        }
        return out;
    }
}

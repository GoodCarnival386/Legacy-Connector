package org.kylepitcock.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.16.5 (Forge 36; 1.16.1 to 1.16.4 jars, Forge 32 to 35, are taken too) jars: recognised among the {@code mods.toml} jars the inspector takes
 * for the in-place Forge chain, and marked {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_16_5}. The hosted version stays
 * {@link LegacyVersion#V1_20_1}; the marker makes the transformer rename the jar's MCP class names and {@code func_}/{@code field_} ids to Mojang's 1.16.5
 * names ({@code transform.Mcp1165Names}) and run forward stage A1 (1.16.5 to 1.17.1, tables in {@code legacyconnector/forward/1.16.5/}) in front of stages
 * A2, B, C and D. See docs/wiki/Legacy-1.16.5.md.
 *
 * <p>The inspector asks this class before {@link Mc1171Jars}. Switching it off ({@code versions.minecraft1165=false}) leaves such jars alone, as before:
 * the game then refuses them.</p>
 */
public final class Mc1165Jars {
    /** The folder {@code mods/1.16.5/} holds 1.16.5 jars only. */
    public static final String FOLDER = "1.16.5";
    public static final String CONFIG_KEY = "versions.minecraft1165";

    private static volatile boolean configured = true;

    private Mc1165Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.16.5 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1165.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.16.x jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>a {@code minecraft} range that contains a 1.16 version and no 1.17 or later one ({@code [1.16.5,1.17)}, {@code 1.16.5});</li>
     *   <li>Forge 37 or later, or a range that names only other versions: not 1.16;</li>
     *   <li>Forge 32 to 36 (the Forge of 1.16.1 to 1.16.5) with no range or a wide one, unless the classes use Mojang-named packages (1.17 and later);</li>
     *   <li>otherwise: classes that use MCP class names only 1.16 has ({@link #classEvidence}), or the file sitting in {@code mods/1.16.5/}.</li>
     * </ol>
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled()) return null;
        if (mc != null && mc.contains("${")) mc = null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*");
        boolean has116 = !wide && names116(mc);
        boolean other = !wide && namesOther(mc);
        if (has116 && !other) return "mods.toml depends on minecraft " + mc.strip();
        if (forgeMajor >= 37) return null;
        if (other && !has116) return null;
        if (forgeMajor >= 32) {
            if (mojangApi(zip) != null) return null;
            return (wide ? "" : "mods.toml depends on minecraft " + mc.strip() + " and ") + "needs Forge " + forgeMajor + " (Minecraft 1.16)";
        }
        String classes = classEvidence(zip);
        if (classes != null) return classes;
        if (wide && forgeMajor < 0 && inFolder(path) && mojangApi(zip) == null) return "the file is in mods/" + FOLDER + "/";
        return null;
    }

    /** True when a Maven range contains a 1.16 version, or a bare version list names one. */
    static boolean names116(String mc) {
        for (int patch = 5; patch >= 0; patch--) if (LegacyJarInspector.rangeContains(mc, new int[] {1, 16, patch})) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.16(\\.[0-5])?")) return true;
        return false;
    }

    /** True when a range contains a version other than 1.16: 1.15.2 and older, or 1.17 and later. */
    static boolean namesOther(String mc) {
        for (int[] v : new int[][] {{1, 14, 4}, {1, 15, 2}, {1, 17, 1}, {1, 18, 2}, {1, 19, 2}, {1, 20, 1}}) if (LegacyJarInspector.rangeContains(mc, v)) return true;
        return false;
    }

    /** Mojang-named packages (1.17 and later): a jar that references one is not a 1.16 jar (Mojang's names arrived at run time with 1.17). */
    static final String[] MOJANG_PACKAGES = {
            "net/minecraft/world/level/", "net/minecraft/world/entity/", "net/minecraft/world/item/", "net/minecraft/network/chat/",
            "net/minecraft/client/gui/screens/", "net/minecraft/world/inventory/"};

    /**
     * MCP class names (the names Forge 1.16 mods run with) that only 1.16 has: 1.16 moved the vectors to {@code util.math.vector}, split
     * {@code AbstractBlock} out of {@code Block}, added {@code RegistryKey} and the formattable text components. 1.15 and older jars do not carry them,
     * 1.17 and later jars use Mojang's names.
     */
    static final String[] MCP_116 = {
            "net/minecraft/util/math/vector/Vector3d", "net/minecraft/util/math/vector/Vector3i", "net/minecraft/util/math/vector/Matrix4f",
            "net/minecraft/block/AbstractBlock", "net/minecraft/util/RegistryKey", "net/minecraft/util/text/IFormattableTextComponent",
            "net/minecraft/world/server/ServerWorld", "net/minecraft/util/math/vector/Quaternion", "net/minecraft/world/ISeedReader"};

    /**
     * The first Mojang-named (1.17+) package the jar's classes reference, or null. Only real references count: class entries and the descriptors of
     * member references in the constant pool. Strings do not: 1.16 mixins name their targets in strings, some in Mojang's names (Architectury's), and
     * such a string is no evidence that the jar was built against 1.17.
     */
    static String mojangApi(ZipFile zip) throws IOException {
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = classRefs(zip, en.nextElement());
            if (refs == null) continue;
            for (String p : MOJANG_PACKAGES) if (refs.contains(p)) return p;
        }
        return null;
    }

    /**
     * The class names and member descriptors a class file references (constant pool class entries and name-and-type descriptors), joined, or null
     * for a non-class entry. A class file ASM cannot read counts as referencing nothing.
     */
    static String classRefs(ZipFile zip, ZipEntry e) throws IOException {
        if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) return null;
        byte[] bytes;
        try (InputStream in = zip.getInputStream(e)) {
            bytes = in.readAllBytes();
        }
        StringBuilder out = new StringBuilder();
        try {
            org.objectweb.asm.ClassReader cr = new org.objectweb.asm.ClassReader(bytes);
            char[] buf = new char[cr.getMaxStringLength()];
            for (int i = 1; i < cr.getItemCount(); i++) {
                int offset = cr.getItem(i);
                if (offset <= 0) continue;
                int tag = bytes[offset - 1];
                if (tag == 7) out.append(cr.readUTF8(offset, buf)).append('\n');                 // CONSTANT_Class
                else if (tag == 12) out.append(cr.readUTF8(offset + 2, buf)).append('\n');       // CONSTANT_NameAndType: the descriptor
            }
        } catch (RuntimeException unreadable) {
            return "";
        }
        return out.toString();
    }

    /** Report text naming the first 1.16-only MCP class the jar's classes use, or null (also when a class references a Mojang-named package; see {@link #mojangApi}). */
    static String classEvidence(ZipFile zip) throws IOException {
        String found = null;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            String refs = classRefs(zip, e);
            if (refs == null) continue;
            for (String p : MOJANG_PACKAGES) if (refs.contains(p)) return null;
            String bytes = classBytes(zip, e);
            if (found == null) {
                for (String marker : MCP_116) {
                    if (bytes.contains(marker)) {
                        found = marker;
                        break;
                    }
                }
            }
        }
        return found != null ? "classes use " + found.replace('/', '.') + " (Minecraft 1.16 MCP names)" : null;
    }

    private static String classBytes(ZipFile zip, ZipEntry e) throws IOException {
        if (e.isDirectory() || !e.getName().endsWith(".class") || e.getName().startsWith("META-INF/")) return null;
        try (InputStream in = zip.getInputStream(e)) {
            return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    private static boolean inFolder(Path path) {
        return path != null && path.getParent() != null && path.getParent().getFileName() != null && path.getParent().getFileName().toString().equals(FOLDER);
    }
}

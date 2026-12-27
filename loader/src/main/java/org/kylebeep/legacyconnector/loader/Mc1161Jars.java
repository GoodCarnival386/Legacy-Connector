package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylebeep.legacyconnector.loader.transform.Mcp1165Names;

/**
 * Minecraft 1.16.1 (Forge 32; 1.16 jars are taken too) jars: recognised among the {@code mods.toml} jars the inspector takes for the in-place Forge chain,
 * and marked {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_16_1}. The hosted version stays {@link LegacyVersion#V1_20_1}; the marker makes the
 * transformer rename the jar's ids with the 1.16.1 names and run forward stage A01 (1.16.1 to 1.16.5: what 1.16.2 changed around biomes, registries and
 * text drawing; tables in {@code legacyconnector/forward/1.16.1/}) in front of stages A1, A2, B, C and D. See docs/wiki/Legacy-1.16.5.md.
 *
 * <p>The inspector asks this class after {@link Mc1152Jars} and before {@link Mc1165Jars}. Switching it off ({@code versions.minecraft1161=false}) leaves
 * the jars to the 1.16.5 rule.</p>
 */
public final class Mc1161Jars {
    /** The folders that hold 1.16 and 1.16.1 jars only. */
    public static final String FOLDER = "1.16.1";
    public static final String FOLDER_116 = "1.16";
    public static final String CONFIG_KEY = "versions.minecraft1161";

    private static volatile boolean configured = true;

    private Mc1161Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.16.1 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1161.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /** MCP classes 1.16.2 added: a jar that uses one was built for 1.16.2 or later. */
    static final String[] SINCE_1162 = {"net/minecraft/util/registry/DynamicRegistries", "net/minecraft/util/registry/WorldGenRegistries",
            "net/minecraft/world/biome/MobSpawnInfo", "net/minecraft/world/biome/BiomeGenerationSettings"};

    /** MCP classes of 1.16.1 (and older) that 1.16.2 removed: evidence where the version range does not decide. */
    static final String[] UNTIL_1161 = {"net/minecraft/world/biome/Biome$SpawnListEntry", "net/minecraft/world/gen/placement/CountRangeConfig",
            "net/minecraft/world/gen/placement/FrequencyConfig", "net/minecraft/world/gen/placement/ChanceRangeConfig"};

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.16.1 jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>a {@code minecraft} range that holds 1.16 or 1.16.1 and no later version;</li>
     *   <li>a range that holds them and later ones, or none: Forge 32 (the Forge of 1.16.1) and classes that use nothing 1.16.2 added, or classes that
     *   use what 1.16.2 removed;</li>
     *   <li>no range and no Forge bound, and the file sitting in {@code mods/1.16.1/} or {@code mods/1.16/}.</li>
     * </ol>
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled()) return null;
        if (mc != null && mc.contains("${")) mc = null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*");
        if (!wide) {
            if (!names1161(mc)) return null;
            if (!namesLater(mc) && Mc1165Jars.mojangApi(zip) == null) return "mods.toml depends on minecraft " + mc.strip();
        }
        if (forgeMajor > 36 || Mc1165Jars.mojangApi(zip) != null || uses(zip, SINCE_1162) != null) return null;
        if (forgeMajor == 32) return (wide ? "" : "mods.toml depends on minecraft " + mc.strip() + " and ") + "needs Forge 32 (Minecraft 1.16.1)";
        String old = uses(zip, UNTIL_1161);
        // those classes are 1.15's as well: a wide-range jar of Forge 31 or older is Mc1152Jars' to judge, which is asked first
        if (old != null && forgeMajor < 32 && !wide) return "classes use " + old.replace('/', '.') + " (a class Minecraft 1.16.2 removed)";
        if (!wide && forgeMajor < 32) {
            String gone = uses1161Name(zip);
            if (gone != null) return "classes use " + gone.replace('/', '.') + " (an MCP class Minecraft 1.16.2 and later do not have)";
        }
        if (wide && forgeMajor < 0 && inFolder(path)) return "the file is in mods/" + path.getParent().getFileName() + "/";
        return null;
    }

    private static boolean inFolder(Path path) {
        if (path == null || path.getParent() == null || path.getParent().getFileName() == null) return false;
        String folder = path.getParent().getFileName().toString();
        return folder.equals(FOLDER) || folder.equals(FOLDER_116);
    }

    /** True when a Maven range contains 1.16 or 1.16.1, or a bare version list names one. */
    static boolean names1161(String mc) {
        if (LegacyJarInspector.rangeContains(mc, new int[] {1, 16, 1}) || LegacyJarInspector.rangeContains(mc, new int[] {1, 16, 0})) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.16(\\.[01])?")) return true;
        return false;
    }

    private static boolean namesLater(String mc) {
        for (int[] v : new int[][] {{1, 16, 2}, {1, 16, 3}, {1, 16, 4}, {1, 16, 5}, {1, 17, 1}, {1, 18, 2}, {1, 19, 2}, {1, 20, 1}}) {
            if (LegacyJarInspector.rangeContains(mc, v)) return true;
        }
        return false;
    }

    /**
     * The first class of the game a class of the jar references that 1.16.1's MCP names have and 1.16.5's do not, or null (also when the build has no
     * name tables): a jar whose range is open to the front, built for 1.16.1 with a Forge of 1.15 or without a Forge bound.
     */
    static String uses1161Name(ZipFile zip) throws IOException {
        Mcp1165Names old = Mcp1165Names.get("1.16.1"), now = Mcp1165Names.get();
        if (!old.available() || !now.available()) return null;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            for (String line : refs.split("\n")) {
                if (line.startsWith("net/minecraft/") && old.namesClass(line) && !now.namesClass(line)) return line;
            }
        }
        return null;
    }

    /** The first of {@code markers} a class of the jar references, or null. */
    private static String uses(ZipFile zip, String[] markers) throws IOException {
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            for (String marker : markers) if (refs.contains(marker)) return marker;
        }
        return null;
    }
}

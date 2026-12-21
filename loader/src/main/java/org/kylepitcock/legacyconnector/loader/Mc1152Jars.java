package org.kylepitcock.legacyconnector.loader;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Properties;
import java.util.zip.ZipFile;

/**
 * Minecraft 1.15.2 (Forge 31; 1.15 and 1.15.1 jars, Forge 29 and 30, are taken too) jars: recognised among the {@code mods.toml} jars the inspector takes
 * for the in-place Forge chain, and marked {@link LegacyJar#sourceVersion} = {@link LegacyVersion#V1_15_2}. The hosted version stays
 * {@link LegacyVersion#V1_20_1}; the marker makes the transformer rename the jar's MCP class names and {@code func_}/{@code field_} ids to Mojang's 1.15.2
 * names ({@code transform.Mcp1165Names.get("1.15.2")}) and run forward stage A0 (1.15.2 to 1.16.5, tables in {@code legacyconnector/forward/1.15.2/}) in front
 * of stages A1, A2, B, C and D. See docs/wiki/Legacy-1.15.2.md.
 *
 * <p>The inspector asks this class before {@link Mc1165Jars}, whose "MCP names, never 1.17+" rule would otherwise take these jars as 1.16.5 ones.
 * Switching it off ({@code versions.minecraft1152=false}) leaves them to that rule, as before.</p>
 */
public final class Mc1152Jars {
    /** The folder {@code mods/1.15.2/} holds 1.15.2 jars only. */
    public static final String FOLDER = "1.15.2";
    public static final String CONFIG_KEY = "versions.minecraft1152";

    private static volatile boolean configured = true;

    private Mc1152Jars() {}

    /** Reads the toggle from the layer's config (next to the mods folder); called once per startup by the locator. */
    public static void configure(Properties config) {
        String v = config.getProperty(CONFIG_KEY);
        configured = v == null || v.isBlank() || !v.trim().equalsIgnoreCase("false");
    }

    /** THE question "is 1.15.2 handling on": the system property when set, else the config key; default true. */
    public static boolean enabled() {
        String prop = LoaderFlags.MC1152.get();
        if (prop != null && !prop.isBlank()) return Boolean.parseBoolean(prop.trim());
        return configured;
    }

    /**
     * Why a {@code mods.toml} jar is a Minecraft 1.15 jar, or null. {@code mc} is the {@code minecraft} dependency range (null: none declared),
     * {@code forgeMajor} the lower bound of the Forge (or loader) range (-1: none).
     * <ol>
     *   <li>a {@code minecraft} range that contains a 1.15 version and no 1.16 or later one ({@code [1.15.2,1.16)}, {@code 1.15.2});</li>
     *   <li>no range (or a wide one), Forge 31 or older, and classes that use an MCP class 1.16 removed ({@link #MCP_ONLY_115}) and none only 1.16 has: a lax Forge range alone is no evidence;</li>
     *   <li>no other evidence and the file sitting in {@code mods/1.15.2/}.</li>
     * </ol>
     * A range that holds 1.16 as well ({@code [1.15.2,)}) is left to {@link Mc1165Jars}, which tells the two apart by the classes.
     */
    static String evidence(ZipFile zip, Path path, String mc, int forgeMajor) throws IOException {
        if (!enabled()) return null;
        if (mc != null && mc.contains("${")) mc = null;
        boolean wide = mc == null || mc.isBlank() || mc.strip().equals("*");
        if (!wide) {
            boolean has115 = names115(mc);
            boolean later = Mc1165Jars.names116(mc) || laterThan116(mc);
            if (!has115 || later) return null;
            if (Mc1165Jars.only116(zip) != null || Mc1165Jars.mojangApi(zip) != null) return null;
            return "mods.toml depends on minecraft " + mc.strip();
        }
        // a lax Forge range alone proves nothing ([28,) and [31,) are also 1.16 builds): only classes that exist in 1.15 and not in 1.16 do
        if (forgeMajor <= 31 && Mc1165Jars.only116(zip) == null && Mc1165Jars.mojangApi(zip) == null) {
            String marker = only115(zip);
            if (marker != null) return "classes use " + marker.replace('/', '.') + " (a Minecraft 1.15 MCP class 1.16 removed)";
        }
        if (forgeMajor < 0 && path != null && path.getParent() != null && path.getParent().getFileName() != null
                && path.getParent().getFileName().toString().equals(FOLDER) && Mc1165Jars.mojangApi(zip) == null) return "the file is in mods/" + FOLDER + "/";
        return null;
    }

    /** MCP classes of 1.15 (and older) that 1.16 renamed or removed: {@code Vec3d} became {@code Vector3d}, {@code Block.Properties} {@code AbstractBlock.Properties}. */
    static final String[] MCP_ONLY_115 = {"net/minecraft/util/math/Vec3d", "net/minecraft/block/Block$Properties", "net/minecraft/entity/SharedMonsterAttributes"};

    /** The first class of {@link #MCP_ONLY_115} the jar's classes reference, or null. */
    static String only115(ZipFile zip) throws IOException {
        for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String refs = ClassRefs.of(zip, en.nextElement());
            if (refs == null) continue;
            for (String marker : MCP_ONLY_115) if (refs.contains(marker)) return marker;
        }
        return null;
    }

    /** True when a Maven range contains a 1.15 version, or a bare version list names one. */
    static boolean names115(String mc) {
        for (int patch = 2; patch >= 0; patch--) if (LegacyJarInspector.rangeContains(mc, new int[] {1, 15, patch})) return true;
        if (mc.indexOf('[') >= 0 || mc.indexOf('(') >= 0) return false;
        for (String part : mc.split(",")) if (part.strip().matches("1\\.15(\\.[0-2])?")) return true;
        return false;
    }

    private static boolean laterThan116(String mc) {
        for (int[] v : new int[][] {{1, 17, 1}, {1, 18, 2}, {1, 19, 2}, {1, 20, 1}}) if (LegacyJarInspector.rangeContains(mc, v)) return true;
        return false;
    }
}

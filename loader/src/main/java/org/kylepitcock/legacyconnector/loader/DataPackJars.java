package org.kylepitcock.legacyconnector.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Data packs in a mod jar (Modrinth wraps a data pack in a jar with a {@code mods.toml} that names no Minecraft version and one empty class): no code tells
 * the version, but {@code pack.mcmeta} does, and the pack's files are in that version's formats. Asked after the version detectors of the in-place chain
 * found nothing; the jar is then converted from that version's data formats.
 */
final class DataPackJars {
    /** The data pack format of Minecraft 1.21 and 1.21.1. */
    private static final int HOST_FORMAT = 48;
    /** Registry folders under {@code data/<namespace>/} as 1.21 names them; older versions have the plural. */
    private static final Set<String> FOLDERS_1_21 = Set.of("recipe", "loot_table", "advancement", "structure", "function", "predicate", "item_modifier");
    private static final Set<String> TAG_FOLDERS_1_21 = Set.of("item", "block", "function", "entity_type", "fluid", "game_event");

    private DataPackJars() {}

    /** The formats a pack.mcmeta declares: its {@code pack_format} and, where it names several, the range of {@code supported_formats}. */
    private record Formats(int format, int min, int max) {}

    /**
     * The version the pack's format belongs to ({@code V1_20_1} for the formats of 1.19.3 to 1.20.1), null when the jar has code that uses the game, ships no
     * data, or its files are newer than the format. A pack for several versions is read as the newest hosted one of them.
     */
    static LegacyVersion version(ZipFile zip) throws IOException {
        Formats f = formats(zip);
        if (f == null) return null;
        int format = f.format();
        LegacyVersion v = null;
        for (int n = Math.min(f.max(), 15); n >= f.min() && v == null; n--) {
            v = of(n);
            format = n;
        }
        if (v == null) return null;
        boolean data = false;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            String n = e.getName();
            if (n.startsWith("data/") && !e.isDirectory()) {
                data = true;
                // a mod jar names its resource format as often as its data format: 9 is 1.18.2's data and 1.19.2's resources, and structures are 1.19's
                if (format == 9 && n.contains("/worldgen/structure/") && Mc1192Jars.enabled()) v = LegacyVersion.V1_19_2;
                // a format number left behind: placed features are 1.18's, structures 1.19's
                else if (format < 8 && n.contains("/worldgen/placed_feature/") || format < 9 && n.contains("/worldgen/structure/")) return null;
            }
            String refs = ClassRefs.of(zip, e);
            if (refs != null && (refs.contains("net/minecraft/") || refs.contains("net/minecraftforge/"))) return null;
        }
        return data ? v : null;
    }

    /** Data formats and resource formats of the hosted versions; they differ from 1.18.2 on (8 and 9, 9 and 10, 12 and 13 around 1.19.4). */
    private static LegacyVersion of(int format) {
        return switch (format) {
            case 4 -> Mc1144Jars.enabled() ? LegacyVersion.V1_14_4 : null;
            case 5 -> Mc1152Jars.enabled() ? LegacyVersion.V1_15_2 : null;
            case 6 -> Mc1165Jars.enabled() ? LegacyVersion.V1_16_5 : null;
            case 7 -> Mc1171Jars.enabled() ? LegacyVersion.V1_17_1 : null;
            case 8, 9 -> Mc1182Jars.enabled() ? LegacyVersion.V1_18_2 : null;
            case 10 -> Mc1192Jars.enabled() ? LegacyVersion.V1_19_2 : null;
            // 1.19.3, 1.19.4 (not hosted, nearest to 1.20.1) and 1.20.1
            case 12, 13, 15 -> LegacyVersion.V1_20_1;
            default -> null;
        };
    }

    /**
     * Whether the game itself can use the pack: it declares 1.21.1's data format, or has a folder as 1.21 names it. Asked for a data pack whose
     * {@code neoforge.mods.toml} (which converters add to every jar) names no Minecraft version.
     */
    static boolean forHost(ZipFile zip) throws IOException {
        Formats f = formats(zip);
        if (f == null || f.min() <= HOST_FORMAT && f.max() >= HOST_FORMAT) return true;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            String[] p = en.nextElement().getName().split("/");
            if (p.length > 3 && p[0].equals("data") && (FOLDERS_1_21.contains(p[2]) || p.length > 4 && p[2].equals("tags") && TAG_FOLDERS_1_21.contains(p[3]))) return true;
        }
        return false;
    }

    private static Formats formats(ZipFile zip) throws IOException {
        ZipEntry meta = zip.getEntry("pack.mcmeta");
        if (meta == null) return null;
        try (InputStream in = zip.getInputStream(meta)) {
            JsonElement root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            if (!(root instanceof JsonObject o) || !(o.get("pack") instanceof JsonObject pack) || !pack.has("pack_format")) return null;
            int format = pack.get("pack_format").getAsInt();
            JsonElement range = pack.get("supported_formats");
            if (range instanceof JsonArray a && a.size() == 2) return new Formats(format, a.get(0).getAsInt(), a.get(1).getAsInt());
            if (range instanceof JsonObject r) return new Formats(format, r.get("min_inclusive").getAsInt(), r.get("max_inclusive").getAsInt());
            return new Formats(format, format, format);
        } catch (RuntimeException e) {
            return null;
        }
    }
}

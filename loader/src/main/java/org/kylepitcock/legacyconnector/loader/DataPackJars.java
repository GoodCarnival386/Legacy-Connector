package org.kylepitcock.legacyconnector.loader;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Data packs in a mod jar (Modrinth wraps a data pack in a jar with a {@code mods.toml} that names no Minecraft version and one empty class): no code tells
 * the version, but {@code pack.mcmeta} does, and the pack's files are in that version's formats. Asked after the version detectors of the in-place chain
 * found nothing; the jar is then converted from that version's data formats.
 */
final class DataPackJars {
    private DataPackJars() {}

    /** The version the pack's format belongs to, null when the jar has code that uses the game, ships no data, or its files are newer than the format. */
    static LegacyVersion version(ZipFile zip) throws IOException {
        ZipEntry meta = zip.getEntry("pack.mcmeta");
        if (meta == null) return null;
        int format;
        try (InputStream in = zip.getInputStream(meta)) {
            JsonElement root = JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            if (!(root instanceof JsonObject o) || !(o.get("pack") instanceof JsonObject pack) || !pack.has("pack_format") || pack.has("supported_formats")) return null;
            format = pack.get("pack_format").getAsInt();
        } catch (RuntimeException e) {
            return null;
        }
        LegacyVersion v = switch (format) {
            case 4 -> Mc1144Jars.enabled() ? LegacyVersion.V1_14_4 : null;
            case 5 -> Mc1152Jars.enabled() ? LegacyVersion.V1_15_2 : null;
            case 6 -> Mc1165Jars.enabled() ? LegacyVersion.V1_16_5 : null;
            case 7 -> Mc1171Jars.enabled() ? LegacyVersion.V1_17_1 : null;
            case 8, 9 -> Mc1182Jars.enabled() ? LegacyVersion.V1_18_2 : null;
            case 10 -> Mc1192Jars.enabled() ? LegacyVersion.V1_19_2 : null;
            default -> null;
        };
        if (v == null) return null;
        boolean data = false;
        for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
            ZipEntry e = en.nextElement();
            String n = e.getName();
            if (n.startsWith("data/") && !e.isDirectory()) {
                data = true;
                // a format number left behind: placed features are 1.18's, structures 1.19's
                if (format < 8 && n.contains("/worldgen/placed_feature/") || format < 10 && n.contains("/worldgen/structure/")) return null;
            }
            String refs = ClassRefs.of(zip, e);
            if (refs != null && (refs.contains("net/minecraft/") || refs.contains("net/minecraftforge/"))) return null;
        }
        return data ? v : null;
    }
}

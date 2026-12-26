package org.kylebeep.legacyconnector.loader.compat;

import java.util.List;
import java.util.Map;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Xaero's 1.12.2 map mods load, but draw no map: their session starts in code their coremod puts into Minecraft's network handler, a class the layer
 * does not run. Both mods have a NeoForge 1.21.1 build, so the player is told about that instead. Labelled, isolated and easy to remove; keyed by mod id.
 */
public final class NativeMaps1122 {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    private static final Map<String, String> BUILDS = Map.of("xaerominimap", "https://modrinth.com/mod/xaeros-minimap", "xaeroworldmap", "https://modrinth.com/mod/xaeros-world-map");

    private NativeMaps1122() {}

    /** Notes for the report and the log of each old jar of these mods. */
    public static void apply(List<LegacyJar> legacy) {
        for (LegacyJar jar : legacy) {
            if (jar.version != LegacyVersion.V1_12_2) continue;
            for (var mod : jar.mods) {
                String note = note(mod.modernId(), mod.name);
                if (note == null) continue;
                jar.notes.add(note);
                LOG.warn("Legacy Connector: {}: {}", jar.fileName(), note);
            }
        }
    }

    static String note(String id, String name) {
        String url = BUILDS.get(id);
        return url == null ? null : name + " shows no map in its 1.12.2 version. Use its NeoForge 1.21.1 version instead: " + url;
    }
}

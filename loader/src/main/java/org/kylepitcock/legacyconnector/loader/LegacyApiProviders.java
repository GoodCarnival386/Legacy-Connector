package org.kylepitcock.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Native mods that back a legacy mod's API with another mod (a provider: legacy add-ons call the original API, the provider answers with
 * a modern mod's content). Such a jar names the legacy mod in its {@code neoforge.mods.toml}:
 *
 * <pre>[modproperties.&lt;its mod id&gt;]
 * legacyconnector-legacy-api-for = "&lt;legacy mod id&gt;"</pre>
 *
 * When the pack also holds that legacy mod itself, the add-ons run on the real one: the provider is kept out of the game (it would claim the
 * same mod id, and as a native mod of that id it would make {@link NativeSuccessorApis1122} demote the real mod to an API library).
 */
public final class LegacyApiProviders {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    static final String KEY = "legacyconnector-legacy-api-for";
    private static final Pattern PROPERTY = Pattern.compile("(?m)^\\s*" + Pattern.quote(KEY) + "\\s*=\\s*\"([^\"]+)\"");
    /** Jars kept out by the last {@link #standDown} call: their mod ids are not native mods of the pack. */
    private static final Set<Path> KEPT_OUT = ConcurrentHashMap.newKeySet();

    private LegacyApiProviders() {}

    /** The legacy mod id whose API this native jar provides, or null. */
    static String providedFor(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry e = zip.getEntry("META-INF/neoforge.mods.toml");
            if (e == null) return null;
            try (InputStream in = zip.getInputStream(e)) {
                Matcher m = PROPERTY.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                return m.find() ? m.group(1).strip() : null;
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /**
     * Removes from {@code nativeArchives} every provider whose legacy mod a jar of {@code legacy} holds, hands each to {@code claim} (so
     * NeoForge's own scan of the mods folder leaves it alone) and returns them.
     */
    public static List<Path> standDown(List<LegacyJar> legacy, List<Path> nativeArchives, Consumer<Path> claim) {
        KEPT_OUT.clear();
        List<Path> out = new ArrayList<>();
        for (Path p : List.copyOf(nativeArchives)) {
            String id = providedFor(p);
            if (id == null) continue;
            LegacyJar real = holder(legacy, id);
            if (real == null) continue;
            nativeArchives.remove(p);
            KEPT_OUT.add(p.toAbsolutePath().normalize());
            claim.accept(p);
            out.add(p);
            LOG.info("Legacy Connector: {} is not loaded: it backs the API of '{}' with another mod, and the pack holds the real '{}' ({}), "
                    + "so add-ons of '{}' run on that one", p.getFileName(), id, id, real.fileName(), id);
        }
        return out;
    }

    /** Whether the last {@link #standDown} call kept this jar out. */
    static boolean keptOut(Path jar) {
        return !KEPT_OUT.isEmpty() && KEPT_OUT.contains(jar.toAbsolutePath().normalize());
    }

    private static LegacyJar holder(List<LegacyJar> legacy, String id) {
        String want = id.toLowerCase(Locale.ROOT);
        for (LegacyJar j : legacy) {
            for (LegacyModDecl m : j.mods) {
                if (m.legacyId != null && (m.legacyId.equalsIgnoreCase(want) || m.modernId().equalsIgnoreCase(want))) return j;
            }
        }
        return null;
    }
}

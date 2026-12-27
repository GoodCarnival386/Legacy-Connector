package org.kylebeep.legacyconnector.loader.transform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Which mod set the coremod lists of a Minecraft version ({@link CoremodHookScan}) were written for ({@code coremod-lists-<mc>.txt}). The note goes before
 * the lists are written and comes back after the last one, so a start that was broken off in between, or that wrote them for another set, is seen by the
 * next one, which scans again although every translation of its own set is there.
 */
public final class CoremodLists {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector");

    private final Path cacheDir;
    private volatile Map<LegacyVersion, byte[]> sets;

    public CoremodLists(Path cacheDir) {
        this.cacheDir = cacheDir;
    }

    /** What this launch's lists are made from, by version (mod set, runtime, loader build); known only after the coremod loader is set up. */
    public void sets(Map<LegacyVersion, byte[]> sets) {
        this.sets = sets;
    }

    public Path note(String mc) {
        return cacheDir.resolve("coremod-lists-" + mc + ".txt");
    }

    /** The lists of this version are about to be written. */
    public void begin(String mc) throws IOException {
        Files.deleteIfExists(note(mc));
    }

    /** They are written, for the mod set of this launch. */
    public void done(String mc) {
        String key = key(mc);
        if (key == null) return;
        try {
            Files.writeString(note(mc), key, StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.debug("Legacy Connector: {} not written, the next start scans again", note(mc).getFileName(), e);
        }
    }

    /** Whether the lists are complete and those of this launch's mod set. */
    public boolean current(String mc) {
        String key = key(mc);
        try {
            return key != null && key.equals(Files.readString(note(mc), StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /** The sets of all versions whose coremods run in the same loader: each of them sees the game classes of every version there. */
    private String key(String mc) {
        Map<LegacyVersion, byte[]> now = sets;
        if (now == null) return null;
        LegacyVersion api = null;
        for (LegacyVersion v : LegacyVersion.values()) if (v.id().equals(mc)) api = LegacyCoreModTransformers.apiFor(v);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            for (LegacyVersion v : LegacyVersion.values()) {
                byte[] set = now.get(v);
                if (set == null || !LegacyCoreModTransformers.supports(v) || LegacyCoreModTransformers.apiFor(v) != api) continue;
                md.update((v.id() + "|" + set.length + "|").getBytes(StandardCharsets.UTF_8));
                md.update(set);
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

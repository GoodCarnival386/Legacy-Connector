package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** A version whose jars are sorted into {@code mods/<version>/} is read from there: a folder missing in the scan lost its mods at the second launch. */
class ScannedFoldersTest {
    @Test
    void everyVersionFolderIsScanned() {
        Path mods = Path.of("mods");
        List<Path> scanned = LegacyModLocator.scannedFolders(mods);
        assertEquals(mods, scanned.get(0));
        var missing = new TreeSet<String>();
        for (String folder : LegacyModLocator.VERSION_FOLDERS) if (!scanned.contains(mods.resolve(folder))) missing.add(folder);
        assertTrue(missing.isEmpty(), "mods folders jars are sorted into but never read from: " + missing);
    }

    @Test
    void theFolderOfAnyReleaseIsScanned() {
        Path mods = Path.of("mods");
        List<Path> scanned = LegacyModLocator.scannedFolders(mods);
        for (String release : new String[] {"1.2.1", "1.4", "1.6.2", "1.7.4", "1.8", "1.9.3", "1.12", "1.12.1", "1.16.4", "1.18.1", "1.19.4", "1.20"}) {
            assertTrue(scanned.contains(mods.resolve(release)), release);
        }
        assertEquals(scanned.size(), new java.util.HashSet<>(scanned).size(), "a folder is scanned twice");
        assertTrue(!scanned.contains(mods.resolve("1.21.1")), "native mods' folders are left alone");
    }

    @Test
    void everyHostedVersionIsScanned() {
        Path mods = Path.of("mods");
        var missing = new TreeSet<String>();
        for (LegacyVersion v : LegacyVersion.values()) if (!LegacyModLocator.scannedFolders(mods).contains(mods.resolve(v.id()))) missing.add(v.id());
        assertTrue(missing.isEmpty(), "versions without a mods folder in the scan: " + missing);
    }
}

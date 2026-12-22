package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** A legacy jar is moved from mods/ into mods/(version)/ on its first launch: every such folder must also be scanned, or the mod is gone on the second. */
class ScannedFoldersTest {
    @Test
    void everyFolderJarsAreSortedIntoIsScanned() {
        Path mods = Path.of("mods");
        Set<String> scanned = LegacyModLocator.scannedFolders(mods).stream().map(p -> p.getFileName().toString()).collect(Collectors.toSet());
        Set<String> missing = new TreeSet<>(LegacyModLocator.VERSION_FOLDERS);
        missing.removeAll(scanned);
        assertEquals(Set.of(), missing, "folders jars are sorted into but never scanned");
    }
}

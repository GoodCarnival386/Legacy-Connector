package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoremodScanNotesTest {
    private static final Path JAR = Path.of("there.jar");
    @TempDir
    Path cache;

    private CoremodScanNotes nextStart() {
        return new CoremodScanNotes(cache);
    }

    @Test
    void aScanWithoutTheClientJarIsRepeatedOnceTheJarIsThere() {
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        assertTrue(nextStart().incomplete("1.7.10"));
        assertEquals(Set.of(), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(null, null, mc)), "still offline");
        assertTrue(nextStart().incomplete("1.7.10"));
        assertEquals(Set.of("1.7.10"), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(JAR, JAR, mc)));
        assertFalse(nextStart().incomplete("1.7.10"));
        assertEquals(Set.of(), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(JAR, JAR, mc)), "once");
    }

    @Test
    void aMissingForgeJarCountsWhereTheScanUsesOne() {
        assertEquals(Set.of("forge"), CoremodScanNotes.missing(JAR, null, "1.12.2"));
        assertEquals(Set.of(), CoremodScanNotes.missing(JAR, null, "1.6.4"));
        nextStart().scanned("1.12.2", CoremodScanNotes.missing(JAR, null, "1.12.2"));
        assertTrue(nextStart().incomplete("1.12.2"));
        assertEquals(Set.of("1.12.2"), nextStart().retry(List.of("1.12.2"), mc -> CoremodScanNotes.missing(JAR, JAR, mc)));
    }

    @Test
    void oneOfTwoMissingJarsIsWorthANewScan() {
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        assertEquals(Set.of("1.7.10"), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(JAR, null, mc)));
    }

    @Test
    void theForgeJarAloneIsNotWorthANewScan() {
        // as the scan notes it: Forge's jar is not looked for without Minecraft's
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        for (int start = 0; start < 2; start++) {
            assertEquals(Set.of(), nextStart().retry(List.of("1.7.10"), mc -> CoremodScanNotes.missing(null, JAR, mc)), "no scan without the Minecraft jar");
            assertTrue(nextStart().incomplete("1.7.10"));
        }
    }

    @Test
    void withoutCoremodsThereIsNothingToRepeat() {
        nextStart().scanned("1.7.10", CoremodScanNotes.missing(null, null, "1.7.10"));
        assertEquals(Set.of(), nextStart().retry(List.of("1.12.2"), mc -> Set.of()));
        assertFalse(nextStart().incomplete("1.7.10"));
    }

    @Test
    void aCompleteScanLeavesNoFile() {
        nextStart().scanned("1.7.10", Set.of("forge"));
        nextStart().scanned("1.7.10", Set.of());
        assertFalse(Files.exists(cache.resolve(CoremodScanNotes.FILE)));
    }
}

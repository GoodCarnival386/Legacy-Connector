package legacyconnector.v1_12_2.net.minecraftforge.fml.common.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** A candidate knows its packages at once and reads the class names of the scan when a mod asks for them, once. */
class ModCandidateScanTest {
    @Test
    void classNamesAreReadWhenAsked() {
        AtomicInteger read = new AtomicInteger();
        ModCandidate candidate = new ModCandidate(null);
        candidate.mcc$scanned(() -> {
            read.incrementAndGet();
            return List.of("a/b/C", "a/b/D", "a/e/F", "G").stream();
        });
        assertEquals(List.of("a.b", "a.e"), candidate.getContainedPackages());
        assertEquals(1, read.get());
        assertEquals(List.of("a/b/C", "a/b/D", "a/e/F", "G"), List.copyOf(candidate.getClassList()));
        assertSame(candidate.getClassList(), candidate.getClassList());
        assertEquals(2, read.get());
        assertEquals(List.of("a.b", "a.e"), candidate.getContainedPackages());
    }
}

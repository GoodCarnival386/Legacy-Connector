package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** tools/dev/HeapPaths.java names what holds an old world, from a dump of a small program of our own. */
class HeapPathsTest {
    private static String java(Path out, String... args) throws Exception {
        var command = new java.util.ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Xmx300m"));
        command.addAll(List.of(args));
        var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(out.toFile()).start();
        assertTrue(process.waitFor(120, java.util.concurrent.TimeUnit.SECONDS));
        String text = Files.readString(out);
        assertEquals(0, process.exitValue(), text);
        return text;
    }

    @Test
    void theHoldersOfOldWorldsAreNamed(@TempDir Path dir) throws Exception {
        String classes = new File(testheap.HeldWorlds.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
        String dump = dir.resolve("small.hprof").toString();
        java(dir.resolve("made.txt"), "-cp", classes, "testheap.HeldWorlds", dump);
        String text = java(dir.resolve("paths.txt"), "tools/dev/HeapPaths.java", dump, "--live", "testheap.HeldWorlds$Game.instance.current",
                "testheap.HeldWorlds$Server", "testheap.HeldWorlds$Level");
        assertTrue(text.contains("; 2 live and 6 old:"), text);
        String[] groups = text.split("ONLY THROUGH ");
        assertEquals(3, groups.length, text);
        assertTrue(groups[0].contains("static testheap.HeldWorlds.VIEWS"), text);
        assertTrue(groups[0].contains("testheap.HeldWorlds$View.level"), text);
        assertTrue(groups[0].contains("thread 'main'"), text);
        assertTrue(groups[0].contains("(thread local testheap.HeldWorlds.LAST)"), text);
        assertFalse(groups[0].contains("HeldWorlds.soft"), text);
        assertTrue(groups[2].contains("static testheap.HeldWorlds.soft"), text);
        assertFalse(text.contains("HeldWorlds.weak"), text);
        assertFalse(text.contains("HeldWorlds$Game"), "the live server is not an old one: " + text);
    }
}

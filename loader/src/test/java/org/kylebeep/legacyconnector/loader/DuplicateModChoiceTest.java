package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Which of two files with one mod id is kept: the one for the newer Minecraft, then the higher version, and the file's date only when both are equal. */
class DuplicateModChoiceTest {
    @TempDir Path dir;

    /** A jar that leaves its version to the manifest, as most Forge 1.16+ jars do. */
    private LegacyJar jar(String name, String declared, String manifestVersion, LegacyVersion host, LegacyVersion source, long date) throws IOException {
        Path file = dir.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(file))) {
            z.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
            z.write(("Manifest-Version: 1.0\r\nImplementation-Version: " + manifestVersion + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        Files.setLastModifiedTime(file, FileTime.fromMillis(date));
        LegacyJar jar = new LegacyJar(file);
        jar.version = host;
        jar.sourceVersion = source;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = "library";
        mod.version = declared;
        jar.mods.add(mod);
        return jar;
    }

    private static void wins(LegacyJar better, LegacyJar other) {
        String id = better.mods.get(0).modernId();
        assertTrue(LegacyModLocator.compareDeclared(better, id, other, id) > 0, better.fileName() + " over " + other.fileName());
        assertTrue(LegacyModLocator.compareDeclared(other, id, better, id) < 0, other.fileName() + " under " + better.fileName());
    }

    @Test
    void aVersionLeftToTheManifestIsReadThere() throws IOException {
        LegacyJar old = jar("old.jar", "${file.jarVersion}", "3.0.106", LegacyVersion.V1_20_1, null, 2_000_000_000_000L);
        LegacyJar recent = jar("recent.jar", "${file.jarVersion}", "3.1.40", LegacyVersion.V1_20_1, null, 1_000_000_000_000L);
        wins(recent, old);
    }

    @Test
    void theCopyForTheNewerMinecraftIsKept() throws IOException {
        LegacyJar mc1165 = jar("mc1165.jar", "${file.jarVersion}", "9.0", LegacyVersion.V1_20_1, LegacyVersion.V1_16_5, 2_000_000_000_000L);
        LegacyJar mc1192 = jar("mc1192.jar", "${file.jarVersion}", "3.1.40", LegacyVersion.V1_20_1, LegacyVersion.V1_19_2, 1_000_000_000_000L);
        LegacyJar mc1201 = jar("mc1201.jar", "1.0", "1.0", LegacyVersion.V1_20_1, null, 1_000_000_000_000L);
        wins(mc1192, mc1165);
        wins(mc1201, mc1192);
        LegacyJar mc194 = jar("mc194.jar", "5.0", "5.0", LegacyVersion.V1_12_2, LegacyVersion.V1_9_4, 2_000_000_000_000L);
        LegacyJar mc1102 = jar("mc1102.jar", "4.0", "4.0", LegacyVersion.V1_12_2, LegacyVersion.V1_10_2, 1_000_000_000_000L);
        LegacyJar mc1122 = jar("mc1122.jar", "3.0", "3.0", LegacyVersion.V1_12_2, null, 1_000_000_000_000L);
        wins(mc1102, mc194);
        wins(mc1122, mc1102);
    }

    @Test
    void theNewerFileIsKeptWhenNothingElseTellsThemApart() throws IOException {
        LegacyJar first = jar("first.jar", "1.0", "1.0", LegacyVersion.V1_12_2, null, 1_000_000_000_000L);
        LegacyJar second = jar("second.jar", "1.0", "1.0", LegacyVersion.V1_12_2, null, 2_000_000_000_000L);
        wins(second, first);
    }
}

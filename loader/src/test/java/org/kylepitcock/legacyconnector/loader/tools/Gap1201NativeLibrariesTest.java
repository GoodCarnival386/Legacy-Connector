package org.kylepitcock.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The gap survey leaves a 1.20.1 library jar out (as replaced by its native 1.21.1 build) the way the game decides: with {@code -Dgap.nativeMods} only when
 * that build is installed beside the set, otherwise it is translated as the fallback its callers link against.
 */
class Gap1201NativeLibrariesTest {
    @TempDir
    Path dir;

    @AfterEach
    void clear() {
        System.clearProperty("gap.nativeMods");
        System.clearProperty("gap.keepNativeLibs");
    }

    private Path jar(String name, String toml, String modId) throws IOException {
        Path p = dir.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            z.putNextEntry(new ZipEntry("META-INF/" + toml));
            OutputStream o = z;
            o.write(("modLoader=\"javafml\"\n[[mods]]\nmodId=\"" + modId + "\"\nversion=\"1\"\n").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        return p;
    }

    @Test
    void withoutNativeModsEveryLibraryOfTheTableIsAssumedReplaced() throws IOException {
        Path legacy = jar("architectury-1.20.1.jar", "mods.toml", "architectury");
        assertTrue(Gap1201.nativeReplaced(legacy));
        System.setProperty("gap.keepNativeLibs", "true");
        assertFalse(Gap1201.nativeReplaced(legacy));
    }

    @Test
    void withNativeModsALibraryIsReplacedOnlyWhenItsNativeBuildIsInstalled() throws IOException {
        Path legacy = jar("architectury-1.20.1.jar", "mods.toml", "architectury");
        Path natives = Files.createDirectories(dir.resolve("native"));
        System.setProperty("gap.nativeMods", natives.toString());
        assertFalse(Gap1201.nativeReplaced(legacy), "no native build beside the set: translated as the fallback");

        Path other = Files.createDirectories(dir.resolve("native2"));
        Files.move(jar("architectury-neoforge-1.21.1.jar", "neoforge.mods.toml", "architectury"), other.resolve("architectury-neoforge-1.21.1.jar"));
        System.setProperty("gap.nativeMods", other.toString());
        assertTrue(Gap1201.nativeReplaced(legacy), "native build installed: left out");
    }

    @Test
    void aJarThatIsNoLibraryOfTheTableIsNeverReplaced() throws IOException {
        assertFalse(Gap1201.nativeReplaced(jar("somemod-1.20.1.jar", "mods.toml", "somecontentmod")));
    }
}

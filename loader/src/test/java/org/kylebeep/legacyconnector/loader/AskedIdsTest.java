package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AskedIdsTest {
    /** A constant pool entry as a class file writes it. */
    private static String constant(String text) {
        return "" + (char) 1 + (char) 0 + (char) text.length() + text;
    }

    @Test
    void onlyAClassThatAsksTheModListCounts(@TempDir Path dir) throws IOException {
        Path jar = dir.resolve("modern.jar");
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            put(out, "a/Asks.class", constant("net/neoforged/fml/ModList") + constant("isLoaded") + constant("alpha"));
            put(out, "a/Names.class", constant("beta"));
            put(out, "a/Longer.class", constant("isModLoaded") + constant("gammaray"));
        }
        try (var zip = new ZipFile(jar.toFile())) {
            assertEquals(Set.of("alpha"), LegacyModLocator.askedIds(zip, Set.of("alpha", "beta", "gamma")));
        }
    }

    private static void put(ZipOutputStream out, String name, String content) throws IOException {
        out.putNextEntry(new ZipEntry(name));
        out.write(content.getBytes(StandardCharsets.ISO_8859_1));
        out.closeEntry();
    }
}

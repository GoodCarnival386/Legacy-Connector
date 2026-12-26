package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import cpw.mods.jarhandling.SecureJar;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModuleReadersTest {
    @TempDir Path dir;

    private SecureJar jar(String name, String... entries) throws Exception {
        Path file = dir.resolve(name);
        try (var out = new ZipOutputStream(Files.newOutputStream(file))) {
            for (String e : entries) {
                out.putNextEntry(new ZipEntry(e));
                out.write(e.getBytes());
                out.closeEntry();
            }
        }
        return SecureJar.from(file);
    }

    @Test
    void aJarIsListedOnceAndEachJarHasItsOwnListing() throws Exception {
        SecureJar one = jar("one.jar", "a/A.class", "a/b/B.class", "assets/x.png");
        SecureJar two = jar("two.jar", "c/C.class");
        List<String> first = ModuleReaders.listing(one);
        assertEquals(List.of("a/A.class", "a/b/B.class", "assets/x.png"), first.stream().sorted().toList());
        assertEquals(List.of("c/C.class"), ModuleReaders.listing(two));
        assertSame(first, ModuleReaders.listing(one));
    }
}

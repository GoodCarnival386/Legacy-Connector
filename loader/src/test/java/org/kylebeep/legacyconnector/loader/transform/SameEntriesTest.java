package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The jar that cannot be replaced (another process holds it) is used only when it is the same translation. */
class SameEntriesTest {
    @TempDir Path dir;

    @Test void aLockedJarOfAnotherSetIsNotKept() throws Exception {
        Path a = jar("a.jar", "one"), same = jar("same.jar", "one"), b = jar("b.jar", "two");
        assertTrue(LegacyJarTransformer.sameEntries(a, same));
        assertFalse(LegacyJarTransformer.sameEntries(a, b));
        assertFalse(LegacyJarTransformer.sameEntries(a, dir.resolve("none.jar")));
    }

    private Path jar(String name, String body) throws IOException {
        Path file = dir.resolve(name);
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(file))) {
            ZipEntry e = new ZipEntry("a/A.class");
            e.setTime(name.length() * 100_000_000_000L);
            jar.putNextEntry(e);
            jar.write(body.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            jar.closeEntry();
        }
        return file;
    }
}

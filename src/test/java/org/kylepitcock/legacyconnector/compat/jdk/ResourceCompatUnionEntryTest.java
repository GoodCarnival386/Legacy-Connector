package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A union resource becomes a {@code jar:file:} URL only when the jar it is named after holds it: a union file system may serve an
 * entry from another layer (Beta mods' images), and a {@code jar:file:} URL to an entry the jar lacks cannot be opened.
 */
class ResourceCompatUnionEntryTest {
    @TempDir
    Path dir;

    private static URL union(String spec) throws Exception {
        return new URL(null, spec, new java.net.URLStreamHandler() {
            @Override
            protected java.net.URLConnection openConnection(URL u) {
                throw new UnsupportedOperationException();
            }
        });
    }

    private Path jar(String name, String entry, byte[] data) throws Exception {
        Path folder = Files.createDirectories(dir.resolve("with space"));
        Path jar = folder.resolve(name);
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry(entry));
            out.write(data);
            out.closeEntry();
        }
        return jar;
    }

    @Test
    void anEntryTheJarHoldsBecomesAReadableJarUrl() throws Exception {
        byte[] data = {1, 2, 3};
        Path jar = jar("held.jar", "pics/strip.png", data);
        String path = jar.toUri().getRawPath();
        URL converted = ResourceCompat.legacy(union("union:" + path + "%23154!/pics/strip.png"));
        assertEquals("jar:file:" + path + "!/pics/strip.png", converted.toString());
        var connection = converted.openConnection();
        connection.setUseCaches(false); // a cached jar stays open, and Windows cannot delete the temporary folder
        try (var in = connection.getInputStream()) {
            assertArrayEquals(data, in.readAllBytes());
        }
    }

    @Test
    void anEntryFromAnotherLayerKeepsItsUnionUrl() throws Exception {
        Path jar = jar("classes.jar", "Mod.class", new byte[] {0});
        URL union = union("union:" + jar.toUri().getRawPath() + "%23154!/pics/strip.png");
        assertSame(union, ResourceCompat.legacy(union));
    }

    @Test
    void theJarRootStillBecomesAJarUrl() throws Exception {
        Path jar = jar("root.jar", "Mod.class", new byte[] {0});
        String path = jar.toUri().getRawPath();
        assertEquals("jar:file:" + path + "!/", ResourceCompat.legacy(union("union:" + path + "%23154!/")).toString());
    }
}

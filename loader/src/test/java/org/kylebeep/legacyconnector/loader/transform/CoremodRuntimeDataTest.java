package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyVersion;

/** The shim's classes a coremod plugin runs against find the runtime's data files (the switch table each config answer is looked up in). */
class CoremodRuntimeDataTest {
    private static final String TABLE = "legacyconnector/compat/some/table.tsv";

    private static void check(Path runtime) throws Exception {
        try (var parent = new URLClassLoader(new java.net.URL[0], CoremodRuntimeDataTest.class.getClassLoader())) {
            var shim = new LegacyCoreModTransformers.ShimLoader(runtime, parent, LegacyVersion.V1_7_10);
            try (var in = shim.getResourceAsStream(TABLE)) {
                assertNotNull(in);
                assertEquals("row", new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
            assertNull(shim.getResource("legacyconnector/compat/some/other.tsv"));
            assertNull(shim.getResource("legacyconnector/compat/some/"));
            var jar = LegacyCoreModTransformers.ShimLoader.class.getDeclaredField("jar");
            jar.setAccessible(true);
            if (jar.get(shim) instanceof java.util.zip.ZipFile open) open.close(); // Windows does not delete an open file
        }
    }

    @Test
    void ofTheRuntimeJar(@TempDir Path dir) throws Exception {
        Path jar = dir.resolve("runtime.jar");
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry("legacyconnector/compat/some/"));
            out.putNextEntry(new ZipEntry(TABLE));
            out.write("row".getBytes(StandardCharsets.UTF_8));
        }
        check(jar);
    }

    @Test
    void ofADevelopmentBuild(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("build/resources/main").resolve(TABLE);
        Files.createDirectories(file.getParent());
        Files.writeString(file, "row");
        check(Files.createDirectories(dir.resolve("build/classes/java/widened")));
    }
}

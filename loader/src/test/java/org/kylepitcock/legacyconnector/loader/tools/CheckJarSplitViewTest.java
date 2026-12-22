package org.kylepitcock.legacyconnector.loader.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The link check merges the copies of a shared API only between jars of one Minecraft version: an untranslated copy of another version has other game names. */
class CheckJarSplitViewTest {
    private static LegacyJar jar(Path dir, String file, LegacyVersion version, LegacyVersion source, String mod, String... api) throws IOException {
        Path p = dir.resolve(file);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            for (String c : java.util.stream.Stream.concat(java.util.stream.Stream.of(mod), java.util.Arrays.stream(api)).toList()) {
                ClassWriter w = new ClassWriter(0);
                w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, c, null, "java/lang/Object", null);
                w.visitEnd();
                z.putNextEntry(new ZipEntry(c + ".class"));
                z.write(w.toByteArray());
                z.closeEntry();
            }
        }
        LegacyJar j = new LegacyJar(p);
        j.version = version;
        j.sourceVersion = source;
        return j;
    }

    @Test
    void anotherVersionsCopyIsNotMerged(@TempDir Path dir) throws IOException {
        LegacyJar a = jar(dir, "a.jar", LegacyVersion.V1_4_7, LegacyVersion.V1_0, "moda/A", "some/api/Shared");
        LegacyJar b = jar(dir, "b.jar", LegacyVersion.V1_4_7, LegacyVersion.V1_0, "modb/B", "some/api/Shared", "some/api/Extra");
        LegacyJar beta = jar(dir, "beta.jar", LegacyVersion.VB1_7_3, null, "modc/C", "some/api/Shared", "some/api/OnlyBeta");
        LegacyJar later = jar(dir, "later.jar", LegacyVersion.V1_4_7, LegacyVersion.V1_2_5, "modd/D", "some/api/Shared", "some/api/OnlyLater");
        Map<Path, Path> view = CheckJar.splitViews(List.of(a, b, beta, later), dir.resolve("view"));
        assertEquals(Set.of(a.path), view.keySet(), "only a jar with a sibling of its own version gets another copy");
        try (ZipFile z = new ZipFile(view.get(a.path).toFile())) {
            assertNotNull(z.getEntry("some/api/Extra.class"), "from the other 1.0 jar");
            assertNull(z.getEntry("some/api/OnlyBeta.class"));
            assertNull(z.getEntry("some/api/OnlyLater.class"));
        }
    }
}

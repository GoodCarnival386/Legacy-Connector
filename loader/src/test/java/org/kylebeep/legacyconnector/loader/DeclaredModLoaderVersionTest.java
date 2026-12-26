package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** A small ModLoader mod that declares its version is that version; without a declaration it stays 1.4.7. */
class DeclaredModLoaderVersionTest {
    @Test
    void theDeclarationCounts(@TempDir Path dir) throws IOException {
        assertEquals(LegacyVersion.V1_6_4, inspect(dir, "a.jar", "1.6.4").version);
        assertEquals(LegacyVersion.V1_4_7, inspect(dir, "b.jar", null).version);
    }

    private static LegacyJar inspect(Path dir, String name, String declared) throws IOException {
        Path file = dir.resolve(name);
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod_Small", null, "BaseMod", null);
        w.visitEnd();
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(file))) {
            out.putNextEntry(new ZipEntry("mod_Small.class"));
            out.write(w.toByteArray());
            out.closeEntry();
            if (declared != null) {
                out.putNextEntry(new ZipEntry("mcmod.info"));
                out.write(("[{\"modid\": \"small\", \"mcversion\": \"" + declared + "\"}]").getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return LegacyJarInspector.inspect(file);
    }
}

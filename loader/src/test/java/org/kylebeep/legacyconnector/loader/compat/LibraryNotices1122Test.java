package org.kylebeep.legacyconnector.loader.compat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class LibraryNotices1122Test {
    private static Path jar(Path dir, String name, String called) throws java.io.IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "test/Recipes", null, "java/lang/Object", null);
        var m = cw.visitMethod(Opcodes.ACC_STATIC, "init", "()V", null, null);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, called, "registerTableCasting", "()V", false);
        m.visitInsn(Opcodes.RETURN);
        m.visitEnd();
        Path file = dir.resolve(name);
        try (var zip = new ZipOutputStream(Files.newOutputStream(file))) {
            zip.putNextEntry(new ZipEntry("test/Recipes.class"));
            zip.write(cw.toByteArray());
        }
        return file;
    }

    @Test
    void aModThatRegistersWithTheOriginalIsFound(@TempDir Path dir) throws Exception {
        String registry = "slimeknights/tconstruct/library/TinkerRegistry";
        assertTrue(LibraryNotices1122.names(jar(dir, "a.jar", registry), registry));
        assertFalse(LibraryNotices1122.names(jar(dir, "b.jar", "test/Other"), registry));
        assertFalse(LibraryNotices1122.names(dir.resolve("none.jar"), registry));
    }

    @Test
    void theOriginalInTheLibraryFolderIsEnough(@TempDir Path mods) throws Exception {
        assertFalse(TinkersApiRelocation1122.lacksLibrary(mods, Set.of("jei")), "no native one");
        assertTrue(TinkersApiRelocation1122.lacksLibrary(mods, Set.of("modernfoundry")));
        Files.createDirectories(mods.resolve("1.12.2/api"));
        Files.createFile(mods.resolve("1.12.2/api/TConstruct-1.12.2-2.13.0.183.jar"));
        assertFalse(TinkersApiRelocation1122.lacksLibrary(mods, Set.of("modernfoundry")));
    }

    /** The loading screen formats the text with MessageFormat, where an apostrophe hides the list. */
    @Test
    void theNoticeNamesTheMods() {
        assertTrue(java.text.MessageFormat.format(LibraryNotices1122.TINKERS, "Some Mod").contains("Some Mod"));
    }
}

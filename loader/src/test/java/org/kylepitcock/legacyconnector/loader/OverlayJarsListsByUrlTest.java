package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** A jar whose code lists a jar through a resource's URL keeps a whole translation: the JDK opens only the one file the URL names. */
class OverlayJarsListsByUrlTest {
    private static boolean keptWhole(int opcode, String owner, String method, String descriptor) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "mod/Files", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "list", "()V", null, null);
        mv.visitCode();
        mv.visitMethodInsn(opcode, owner, method, descriptor, false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(4, 0);
        mv.visitEnd();
        cw.visitEnd();
        return OverlayJars.findsOwnJar(Map.of("mod/Files.class", cw.toByteArray()));
    }

    @Test
    void listingThroughAUrlKeepsTheJarWhole() {
        String redirected = "org/kylepitcock/legacyconnector/compat/jdk/ModJarFiles";
        assertEquals(true, keptWhole(Opcodes.INVOKEVIRTUAL, "java/net/JarURLConnection", "getJarFile", "()Ljava/util/jar/JarFile;"));
        assertEquals(true, keptWhole(Opcodes.INVOKESTATIC, "java/nio/file/FileSystems", "getFileSystem", "(Ljava/net/URI;)Ljava/nio/file/FileSystem;"));
        assertEquals(true, keptWhole(Opcodes.INVOKESTATIC, redirected, "newFileSystem", "(Ljava/net/URI;Ljava/util/Map;)Ljava/nio/file/FileSystem;"));
    }

    @Test
    void openingAnotherFileByPathDoesNot() {
        String redirected = "org/kylepitcock/legacyconnector/compat/jdk/ModJarFiles";
        assertEquals(false, keptWhole(Opcodes.INVOKESTATIC, redirected, "newFileSystem", "(Ljava/nio/file/Path;)Ljava/nio/file/FileSystem;"));
        assertEquals(false, keptWhole(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getResource", "(Ljava/lang/String;)Ljava/net/URL;"));
    }
}

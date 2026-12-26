package org.kylebeep.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class AccessCheckTest implements Opcodes {
    private static final String GAME = "net/minecraft/Thing";

    private static byte[] game() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(V21, ACC_PUBLIC | ACC_ABSTRACT, GAME, null, "java/lang/Object", null);
        w.visitMethod(ACC_PRIVATE | ACC_ABSTRACT, "hidden", "()V", null, null).visitEnd();
        w.visitMethod(ACC_PROTECTED | ACC_ABSTRACT, "family", "()V", null, null).visitEnd();
        w.visitMethod(ACC_ABSTRACT, "local", "()V", null, null).visitEnd();
        w.visitMethod(ACC_PUBLIC | ACC_ABSTRACT, "open", "()V", null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** A mod class that calls all four methods of the game class. */
    private static byte[] mod(String superName) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(V21, ACC_PUBLIC, "mod/User", null, superName, null);
        var m = w.visitMethod(ACC_PUBLIC | ACC_STATIC, "use", "(L" + GAME + ";)V", null, null);
        m.visitCode();
        for (String name : List.of("hidden", "family", "local", "open")) {
            m.visitVarInsn(ALOAD, 0);
            m.visitMethodInsn(INVOKEVIRTUAL, GAME, name, "()V", false);
        }
        m.visitTypeInsn(NEW, GAME);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Set<String> check(Path dir, String superName, String transformer) throws IOException {
        Path jar = dir.resolve("m.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new ZipEntry("mod/User.class"));
            out.write(mod(superName));
        }
        var access = new AccessCheck(name -> name.equals(GAME) ? game() : null, Map.of());
        access.transformer(transformer);
        return access.check(jar).keySet();
    }

    @Test
    void reportsWhatIsClosedToTheCaller(@TempDir Path dir) throws IOException {
        assertEquals(Set.of("class " + GAME + " (abstract, instantiated)", "method " + GAME + ".family()V (protected)", "method " + GAME + ".hidden()V (private)",
                "method " + GAME + ".local()V (package-private)"), check(dir, "java/lang/Object", ""));
    }

    @Test
    void subclassMayUseProtectedMembers(@TempDir Path dir) throws IOException {
        assertEquals(Set.of("class " + GAME + " (abstract, instantiated)", "method " + GAME + ".hidden()V (private)",
                "method " + GAME + ".local()V (package-private)"), check(dir, GAME, ""));
    }

    @Test
    void aDependencysTransformerOpensForTheWholeSet(@TempDir Path dir) throws IOException {
        Path user = dir.resolve("user.jar"), library = dir.resolve("library.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(user))) {
            out.putNextEntry(new ZipEntry("mod/User.class"));
            out.write(mod(GAME));
        }
        try (var out = new JarOutputStream(Files.newOutputStream(library))) {
            out.putNextEntry(new ZipEntry("META-INF/accesstransformer.cfg"));
            out.write("public net.minecraft.Thing hidden()V\npublic net.minecraft.Thing local()V\n".getBytes());
        }
        var access = new AccessCheck(name -> name.equals(GAME) ? game() : null, Map.of());
        access.transformersOf(List.of(user, library));
        assertEquals(Set.of("class " + GAME + " (abstract, instantiated)"), access.check(user).keySet());
    }

    @Test
    void accessTransformerOpens(@TempDir Path dir) throws IOException {
        assertEquals(Set.of("class " + GAME + " (abstract, instantiated)"), check(dir, GAME, "public net.minecraft.Thing hidden()V # reason\npublic net.minecraft.Thing local()V\n"));
    }
}

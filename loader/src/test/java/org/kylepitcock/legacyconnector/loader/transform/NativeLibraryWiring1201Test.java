package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A 1.20.1 add-on of a library whose 1.20.1 build is left out for the native 1.21.1 build is wired to that build: a class the native build moved to another
 * package of the same library is found by its name, a class it no longer has at all and a method its class no longer declares get soft-link stand-ins.
 */
class NativeLibraryWiring1201Test implements Opcodes {
    private static final String LIB = "com/example/libmod/";

    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
    }

    /** A native jar with the library's 1.21.1 classes: the perk holder moved to common/items/data, two Holder classes in different packages. */
    private static Path nativeJar(Path dir) throws IOException {
        Path jar = dir.resolve("native-libmod.jar");
        try (OutputStream o = Files.newOutputStream(jar); ZipOutputStream z = new ZipOutputStream(o)) {
            for (String name : List.of(LIB + "common/items/data/ArmorPerkHolder", LIB + "api/Present", LIB + "a/Holder", LIB + "b/Holder")) {
                ClassWriter cw = new ClassWriter(0);
                cw.visit(V17, ACC_PUBLIC, name, null, "java/lang/Object", null);
                MethodVisitor mv = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
                mv.visitEnd();
                mv = cw.visitMethod(ACC_PUBLIC, "kept", "()V", null, null);
                mv.visitEnd();
                cw.visitEnd();
                z.putNextEntry(new ZipEntry(name + ".class"));
                z.write(cw.toByteArray());
                z.closeEntry();
            }
        }
        return jar;
    }

    @Test
    void aMovedClassIsFoundByItsNameInTheSameLibrary(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        assertEquals(LIB + "common/items/data/ArmorPerkHolder", NativeClasses1201.moved(LIB + "api/perk/ArmorPerkHolder"));
        assertNull(NativeClasses1201.moved(LIB + "api/Present"), "a class the native build has is not moved");
        assertNull(NativeClasses1201.moved(LIB + "old/Holder"), "two native classes of that name: no guess");
        assertNull(NativeClasses1201.moved(LIB + "api/Gone"), "a class the native build has under no name");
        assertNull(NativeClasses1201.moved("com/example/othermod/ArmorPerkHolder"), "another library's package is not searched");
    }

    private static ClassNode addon() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "addon/Thing";
        n.superName = "java/lang/Object";
        n.interfaces.add(LIB + "api/Gone");
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "run", "()V", null, null);
        m.instructions.add(new TypeInsnNode(NEW, LIB + "api/Present"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, LIB + "api/Present", "<init>", "()V"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, LIB + "api/Present", "kept", "()V"));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, LIB + "api/Present", "removed", "()V"));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 3;
        n.methods.add(m);
        return n;
    }

    @Test
    void whatTheNativeBuildLacksIsStoodInFor(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode c = addon();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        SoftLink1201 s = new SoftLink1201(List.of(c), h);
        assertTrue(s.apply(c) > 0);
        assertTrue(c.interfaces.isEmpty(), "an interface the native build lacks is removed");
        assertTrue(s.stats.missingClasses.contains(LIB + "api/Gone"));
        assertEquals(java.util.Set.of(LIB + "api/Present.removed()V"), s.stats.missingMethods, "only the method the native class does not declare");
        boolean keptCall = false, removedCall = false;
        for (AbstractInsnNode in : c.methods.get(0).instructions) {
            if (in instanceof MethodInsnNode mi && mi.owner.equals(LIB + "api/Present")) {
                keptCall |= mi.name.equals("kept");
                removedCall |= mi.name.equals("removed");
            }
        }
        assertTrue(keptCall);
        assertFalse(removedCall);
    }

    @Test
    void withoutANativeBuildNothingIsJudged() {
        ClassNode c = addon();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        SoftLink1201 s = new SoftLink1201(List.of(c), h);
        assertEquals(0, s.apply(c));
        assertEquals(List.of(LIB + "api/Gone"), c.interfaces);
    }
}

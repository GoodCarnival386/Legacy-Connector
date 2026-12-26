package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class ClassFileMagicTest {
    @Test
    void appleDoubleFilesAreNoClasses() {
        // the head of a Mac's "._Name.class": magic 0x00051607, version 2, "Mac OS X"
        byte[] appleDouble = {0, 5, 22, 7, 0, 2, 0, 0, 'M', 'a', 'c', ' ', 'O', 'S', ' ', 'X'};
        assertFalse(ClassRefs.isClassFile(appleDouble));
        assertFalse(ClassRefs.isClassFile(new byte[0]));
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/B", null, "java/lang/Object", null);
        w.visitEnd();
        assertTrue(ClassRefs.isClassFile(w.toByteArray()));
    }

    @Test
    void whatAMacAddsIsKnownByItsName() {
        assertTrue(ClassRefs.isMacFile("__MACOSX/a/._Name.class"));
        assertTrue(ClassRefs.isMacFile("a/b/._Name.class"));
        assertFalse(ClassRefs.isMacFile("a/b/Name.class"));
        assertFalse(ClassRefs.isMacFile("assets/x/_.json"));
    }
}

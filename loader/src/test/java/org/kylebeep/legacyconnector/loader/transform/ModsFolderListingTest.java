package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

class ModsFolderListingTest implements Opcodes {
    @Test
    void aListingNamesTheVersion() {
        ClassNode c = new ClassNode();
        c.visit(V1_6, ACC_PUBLIC, "a/PluginManager", null, "java/lang/Object", null);
        var m = c.visitMethod(ACC_STATIC, "scan", "(Ljava/io/File;)V", null, null);
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKEVIRTUAL, "java/io/File", "listFiles", "()[Ljava/io/File;", false);
        m.visitInsn(POP);
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKEVIRTUAL, "java/io/File", "isFile", "()Z", false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(1, 1);
        assertEquals(1, ModsFolderListing.apply(c, "1.4.7"));
        var insns = c.methods.get(0).instructions;
        assertEquals("1.4.7", ((LdcInsnNode) insns.get(1)).cst);
        MethodInsnNode call = (MethodInsnNode) insns.get(2);
        assertEquals("(Ljava/io/File;Ljava/lang/String;)[Ljava/io/File;", call.desc);
        assertEquals(INVOKESTATIC, call.getOpcode());
        assertEquals(2, c.methods.get(0).maxStack);
    }

    @Test
    void onlyVersionsWithoutVersionFolders() {
        assertTrue(ModsFolderListing.handles(LegacyVersion.V1_4_7));
        assertFalse(ModsFolderListing.handles(LegacyVersion.V1_7_10));
    }
}

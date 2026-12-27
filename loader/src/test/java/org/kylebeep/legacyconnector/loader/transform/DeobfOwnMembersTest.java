package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** Obfuscated names a transformer writes into a mod's own class: the members it takes over from the game's class above it have them too. */
class DeobfOwnMembersTest {
    private static final String NAME = "api/player/model/ModelPlayer";

    private static byte[] model(boolean notch) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, NAME, null, "net/minecraft/client/model/ModelBiped", null);
        w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "a", notch ? "(Ljava/util/Random;)Lbix;" : "(Ljava/util/Random;)V", null, null).visitEnd();
        var m = w.visitMethod(Opcodes.ACC_PUBLIC, "getBipedHeadField", "()Ljava/lang/Object;", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, NAME, "c", notch ? "Lbix;" : "Ljava/lang/Object;");
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @Test
    void theyAreTheGamesMembers() {
        ClassNode node = new ClassNode();
        new ClassReader(LegacyCoreModTransformers.deobfNotch(NAME, model(true), "1.7.10")).accept(node, 0);
        assertEquals("func_85181_a(Ljava/util/Random;)Lnet/minecraft/client/model/ModelRenderer;", node.methods.get(0).name + node.methods.get(0).desc);
        assertEquals(1, CoremodHookDiscovery.text(node.methods.get(1)).stream().filter(l -> l.contains("field_78116_c")).count());
    }

    @Test
    void aClassWithoutObfuscatedNamesStaysAsItIs() {
        byte[] own = model(false);
        assertSame(own, LegacyCoreModTransformers.deobfNotch(NAME, own, "1.7.10"));
    }
}

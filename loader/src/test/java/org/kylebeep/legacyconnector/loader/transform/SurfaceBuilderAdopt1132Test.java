package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * 1.13.2's {@code ISurfaceBuilder} and {@code ISaveHandler} were interfaces. A mod class that implements the first extends the layer's class (it failed to
 * load: "can not implement ..., because it is not an interface"), a call on the second is a call on a class. Later versions had classes already.
 */
class SurfaceBuilderAdopt1132Test implements Opcodes {
    private static final String BUILDER = "org/kylebeep/legacyconnector/v1_16_5/migrate/SurfaceBuilder1165";
    private static final String ADAPTER = "org/kylebeep/legacyconnector/v1_13_2/migrate/SurfaceBuilder1132";
    private static final String STORAGE = "org/kylebeep/legacyconnector/v1_15_2/migrate/LegacyLevelStorage1152";

    @Test
    void anOwnSurfaceBuilderExtendsTheAdapter() {
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = "mod/Surface";
        node.superName = "java/lang/Object";
        node.interfaces = new ArrayList<>(List.of(BUILDER));
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(RETURN));
        node.methods.add(init);
        MethodNode folder = new MethodNode(ACC_PUBLIC | ACC_STATIC, "folder", "(L" + STORAGE + ";)Ljava/lang/Object;", null, null);
        folder.instructions.add(new VarInsnNode(ALOAD, 0));
        folder.instructions.add(new MethodInsnNode(INVOKEINTERFACE, STORAGE, "getFolder", "()Ljava/io/File;", true));
        folder.instructions.add(new InsnNode(ARETURN));
        node.methods.add(folder);

        StageInterfaces.apply(node, "1.13.2");

        assertEquals(ADAPTER, node.superName);
        assertFalse(node.interfaces.contains(BUILDER));
        assertEquals(ADAPTER, ((MethodInsnNode) init.instructions.get(1)).owner, "super() goes to the adapter");
        MethodInsnNode call = (MethodInsnNode) folder.instructions.get(1);
        assertEquals(INVOKEVIRTUAL, call.getOpcode());
        assertFalse(call.itf);
    }

    @Test
    void laterVersionsKeepTheClass() {
        assertNull(StageInterfaces.adaptersOf("1.14.4").get(BUILDER));
    }
}

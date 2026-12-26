package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;

class CapturedArgumentsTest {
    private static String captured(String owner) {
        Handle bootstrap = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory", "()V", false);
        InvokeDynamicInsnNode indy = new InvokeDynamicInsnNode("get", "(Lmod/Inventory;)Ljava/util/function/Supplier;", bootstrap, Type.getType("()Ljava/lang/Object;"),
                new Handle(Opcodes.H_INVOKESTATIC, owner, "serialize", "(Lhost/ItemStackHandler;)Lhost/Tag;", false), Type.getType("()Lhost/Tag;"));
        ClassNode node = new ClassNode();
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "make", "()V", null, null);
        method.instructions.add(indy);
        node.methods.add(method);
        CapturedArguments.apply(node);
        return indy.desc;
    }

    @Test
    void aReferenceToALayerHelperCapturesTheHelpersType() {
        assertEquals("(Lhost/ItemStackHandler;)Ljava/util/function/Supplier;", captured("legacyconnector/v1_20_1/ForgeApi1201"));
    }

    @Test
    void aModsOwnStaticMethodIsLeftAlone() {
        assertEquals("(Lmod/Inventory;)Ljava/util/function/Supplier;", captured("mod/Helpers"));
    }
}

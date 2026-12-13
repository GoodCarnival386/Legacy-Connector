package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

class VertexConsumerBridge1201Test {
    private static final String VC = "com/mojang/blaze3d/vertex/VertexConsumer";

    private static MethodNode stub(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        if (desc.endsWith(")V")) m.instructions.add(new InsnNode(Opcodes.RETURN));
        else {
            m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
        }
        m.maxStack = 1;
        m.maxLocals = 20;
        return m;
    }

    @Test
    void oneCallFormIsBridgedToTheLegacyWholeVertexOverride() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V21;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "x/Capture";
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(java.util.List.of(VC));
        n.methods.add(stub("vertex", "(DDD)L" + VC + ";"));
        n.methods.add(stub("vertex", "(FFFFFFFFFIIFFF)V"));
        VertexConsumerBridge1201.apply(n);
        MethodNode bridge = n.methods.stream().filter(m -> m.name.equals("addVertex") && m.desc.equals("(FFFIFFIIFFF)V")).findFirst().orElse(null);
        assertTrue(bridge != null, "addVertex one-call form bridged");
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(cw);
        assertEquals(cw.toByteArray().length > 0, true);
    }

    @Test
    void noBridgeWithoutTheLegacyOverride() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V21;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "x/Plain";
        n.superName = "java/lang/Object";
        n.interfaces = new ArrayList<>(java.util.List.of(VC));
        n.methods.add(stub("vertex", "(DDD)L" + VC + ";"));
        VertexConsumerBridge1201.apply(n);
        assertTrue(n.methods.stream().noneMatch(m -> m.name.equals("addVertex") && m.desc.equals("(FFFIFFIIFFF)V")));
    }
}

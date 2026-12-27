package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

class Spawners1152PassTest {
    private static MethodNode method(boolean writes) {
        MethodNode method = new MethodNode(Opcodes.ACC_STATIC, "f", "(Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/world/level/levelgen/PhantomSpawner;)V", null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new TypeInsnNode(Opcodes.INSTANCEOF, Spawners1152Pass.GENERATOR));
        method.instructions.add(new InsnNode(Opcodes.POP));
        if (writes) {
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, Spawners1152Pass.GENERATOR));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, Spawners1152Pass.GENERATOR, "phantomSpawner", "Lnet/minecraft/world/level/levelgen/PhantomSpawner;"));
        }
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        return method;
    }

    @Test
    void onlyTheMethodThatPutsASpawnerInIsChanged() {
        ClassNode node = new ClassNode();
        node.methods.add(method(true));
        node.methods.add(method(false));
        assertEquals(1, Spawners1152Pass.apply(node));
        var insns = node.methods.get(0).instructions;
        assertEquals("isOverworlds", ((MethodInsnNode) insns.get(1)).name);
        assertEquals("net/minecraft/world/level/chunk/ChunkGenerator", ((TypeInsnNode) insns.get(4)).desc);
        assertEquals("replace", ((MethodInsnNode) insns.get(7)).name);
        assertEquals(Opcodes.INSTANCEOF, node.methods.get(1).instructions.get(1).getOpcode());
    }
}

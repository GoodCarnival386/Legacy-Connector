package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Forward stage Y0: 1.14 dropped the marker interface {@code IAnimal}, which the game's animals implemented. Mod classes implement the layer's
 * {@code Animal1132} instead (mc-classes); here {@code instanceof} asks {@code Animal1132.isAnimal}, and a cast to it is dropped (it has no members).
 * Runs after the class renames.
 */
final class Animal1132Pass {
    static final String MARKER = "org/kylebeep/legacyconnector/v1_13_2/migrate/Animal1132";

    private Animal1132Pass() {}

    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof TypeInsnNode type) || !type.desc.equals(MARKER)) continue;
                if (type.getOpcode() == Opcodes.INSTANCEOF) {
                    method.instructions.set(type, new MethodInsnNode(Opcodes.INVOKESTATIC, MARKER, "isAnimal", "(Ljava/lang/Object;)Z", true));
                } else if (type.getOpcode() == Opcodes.CHECKCAST) {
                    method.instructions.remove(type);
                } else continue;
                changed++;
            }
        }
        return changed;
    }
}

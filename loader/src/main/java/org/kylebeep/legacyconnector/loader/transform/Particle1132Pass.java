package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forward stage Y0 (1.13.2 to 1.14.4): a mod's own particles. {@code Particle} drew itself and named its list with a number; since 1.14 a class below it
 * draws and the render type is abstract (AbstractMethodError in the particle engine's tick). A class extending {@code Particle} extends the layer's class
 * with 1.13's members instead, and its super calls follow; every other use of {@code Particle} stays the game's. Names are the host's.
 */
final class Particle1132Pass {
    static final String PARTICLE = "net/minecraft/client/particle/Particle";
    static final String STAND_IN = "org/kylebeep/legacyconnector/v1_13_2/client/Particle1132";

    private Particle1132Pass() {}

    static int apply(ClassNode node) {
        if (!PARTICLE.equals(node.superName)) return 0;
        node.superName = STAND_IN;
        if (node.signature != null) node.signature = node.signature.replace("L" + PARTICLE + ";", "L" + STAND_IN + ";");
        int n = 1;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(PARTICLE)) {
                    call.owner = STAND_IN;
                    n++;
                }
            }
        }
        return n;
    }
}

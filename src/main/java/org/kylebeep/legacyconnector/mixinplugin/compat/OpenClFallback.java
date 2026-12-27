package org.kylebeep.legacyconnector.mixinplugin.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * PACK COMPAT (C2ME OpenCL Acceleration Module): it translates a world's density functions for the graphics card and by default stops the game over one it does
 * not know. The ground of old biomes ({@code OldGround}) is such a function. The module leaves a world to the processor if its option
 * {@code allowIncompatibilityFallback} says so: for a world with that ground the answer is yes, for every other world it is the user's.
 * The module reads the option in the methods its mixin adds to {@code ChunkMap}. A mixin cannot hook those: their names differ from start to start, and Mixin
 * leaves another mixin's methods out of a selector that may match more than one. So each read is followed here, once every mixin of the class is applied.
 * Without the module there is no such read.
 */
public final class OpenClFallback {
    private static final String CONFIG = "com/ishland/c2me/opts/accel/opencl/common/Config", OPTION = "allowIncompatibilityFallback";

    /** @return how many reads now ask {@code OldBiomeMap.mayLeaveToProcessor} */
    public static int ask(ClassNode chunkMap) {
        int reads = 0;
        for (MethodNode m : chunkMap.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0) continue;
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (i.getOpcode() != Opcodes.GETSTATIC || !(i instanceof FieldInsnNode f) || !f.owner.equals(CONFIG) || !f.name.equals(OPTION)) continue;
                InsnList ask = new InsnList();
                ask.add(new VarInsnNode(Opcodes.ALOAD, 0));
                ask.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/kylebeep/legacyconnector/core/worldgen/OldBiomeMap", "mayLeaveToProcessor",
                        "(ZLnet/minecraft/server/level/ChunkMap;)Z", false));
                m.instructions.insert(i, ask);
                m.maxStack++;
                reads++;
            }
        }
        return reads;
    }

    private OpenClFallback() {}
}

package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code EntityLivingBase.rayTrace(distance, partialTicks)} of 1.7.10 never answered null for a ray that hit nothing: it asked for the last block the
 * ray passed, as a {@code MovingObjectPosition} of type {@code MISS}. Up to 1.6.4 it answered null. The one shim method keeps the old answer, and a
 * 1.7.10 jar's calls ({@code invokevirtual}) go to {@code mcc$rayTraceOrMiss}, which calls it (and so a mod's override of it) and answers the miss.
 */
public final class RayMiss1710 {
    private RayMiss1710() {}

    /** Number of calls redirected. */
    public static int apply(ClassNode node, Hierarchy hierarchy, LegacyVersion version) {
        if (version != LegacyVersion.V1_7_10) return 0; // 1.4.7 to 1.6.4 run on the same shim and expect null
        String living = version.linkPrefix() + "net/minecraft/entity/EntityLivingBase";
        String result = "(DF)L" + version.linkPrefix() + "net/minecraft/util/MovingObjectPosition;";
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL && call.name.equals("rayTrace")
                        && call.desc.equals(result) && hierarchy.isSubclassOf(call.owner, living)) {
                    call.name = "mcc$rayTraceOrMiss";
                    n++;
                }
            }
        }
        return n;
    }
}

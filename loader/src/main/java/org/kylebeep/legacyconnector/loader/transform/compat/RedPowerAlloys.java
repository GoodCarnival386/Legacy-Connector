package org.kylebeep.legacyconnector.loader.transform.compat;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * MOD-SPECIFIC FIX (RedPower 2 for 1.2.5), kept isolated so it is easy to remove. The Alloy Furnace compares its inputs with the very items of the recipe;
 * the mod's 1.4.7 build asks the ore dictionary for its metals. The comparison goes to the runtime's {@code RedPowerCopper.sameMetal}, which also takes
 * another mod's (or vanilla's) ingot of the same metal.
 */
public final class RedPowerAlloys {
    private static final String CLASS = "eloraam/core/CraftLib", METHOD = "getAlloyResult";
    private static final Set<String> COMPARES = Set.of("isItemEqual", "mcc$mergesWith", "func_77969_a");
    private static final String TARGET = "org/kylebeep/legacyconnector/compat/mods/redpower/RedPowerCopper";

    private RedPowerAlloys() {}

    /** The comparisons changed. */
    public static int apply(ClassNode node) {
        if (!node.name.equals(CLASS)) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals(METHOD)) continue;
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (!(i instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKEVIRTUAL || !COMPARES.contains(call.name)
                        || !call.desc.equals("(L" + call.owner + ";)Z")) continue;
                m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, TARGET, "sameMetal", "(L" + call.owner + ";L" + call.owner + ";)Z", false));
                changed++;
            }
        }
        return changed;
    }
}

package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * MOD-SPECIFIC FIX (IndustrialCraft 2 for 1.12.2: {@code ic2.core.uu.RecipeUtil.convertOutputs}), kept isolated so it is easy to remove: the graph of
 * UU values turns every output of a machine recipe into its own stack type, and a null among them ended the game. 1.12.2's lists held no null, so IC2 does
 * not test for one; which recipe brings one here is not known. The null is skipped.
 */
public final class Ic2UuNullRecipes {
    static final String OWNER = "ic2/core/uu/RecipeUtil";

    private Ic2UuNullRecipes() {}

    public static int apply(ClassNode node, LegacyVersion version) {
        if (version != LegacyVersion.V1_12_2 || !node.name.equals(OWNER)) return 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("convertOutputs") || !m.desc.startsWith("(Ljava/util/Collection;)")) continue;
            // only the shape described above: a loop that casts each element to the stack class, stores it, and jumps back to its head
            VarInsnNode store = null;
            JumpInsnNode back = null;
            for (AbstractInsnNode in : m.instructions) {
                if (store == null && in instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST && cast.desc.endsWith("/ItemStack")
                        && in.getNext() instanceof VarInsnNode next && next.getOpcode() == Opcodes.ASTORE) store = next;
                else if (store != null && in instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.GOTO) back = jump;
            }
            if (back == null) return 0;
            InsnList skip = new InsnList();
            skip.add(new VarInsnNode(Opcodes.ALOAD, store.var));
            skip.add(new JumpInsnNode(Opcodes.IFNULL, back.label));
            m.instructions.insert(store, skip);
            return 1;
        }
        return 0;
    }
}

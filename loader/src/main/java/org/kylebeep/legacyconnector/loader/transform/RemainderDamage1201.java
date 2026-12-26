package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod's crafting remainder wears the item by hand and drops it past its durability: {@code stack.setDamageValue(stack.getDamageValue() + 1);
 * if (stack.getDamageValue() > stack.getMaxDamage()) return ItemStack.EMPTY;}. Minecraft up to 1.20.1 kept the value as set; 1.21 clamps it to
 * the maximum on both calls, so the test never holds and the item crafts for ever. Inside {@code getCraftingRemainingItem} only, the two calls
 * become the runtime helper's, which keeps the value as set.
 */
final class RemainderDamage1201 {
    static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/RemainderDamage1201";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String METHOD = "(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;";

    private RemainderDamage1201() {}

    /** Rewrites one class; returns the number of calls rewritten. */
    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("getCraftingRemainingItem") || !m.desc.equals(METHOD) || m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode c) || c.getOpcode() != Opcodes.INVOKEVIRTUAL || !c.owner.equals(STACK)) continue;
                if (c.desc.equals("()I") && (c.name.equals("getDamageValue") || c.name.equals("m_41773_"))) {
                    m.instructions.set(c, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "get", "(L" + STACK + ";)I", false));
                    n++;
                } else if (c.desc.equals("(I)V") && (c.name.equals("setDamageValue") || c.name.equals("m_41721_"))) {
                    m.instructions.set(c, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "set", "(L" + STACK + ";I)V", false));
                    n++;
                }
            }
        }
        return n;
    }
}

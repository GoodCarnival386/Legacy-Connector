package org.kylebeep.legacyconnector.loader.transform.compat;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * MOD-SPECIFIC FIX (Inventory Pets for 1.7.10: the custom pet and its window), kept isolated so it is easy to remove: both copy every name of the item registry into
 * an array of 500 stacks, which held 1.7.10's items and the mod's own. The registry of today's game has more names (as had any larger 1.7.10 pack), so the first
 * tooltip of the pet ended in an ArrayIndexOutOfBoundsException and the items past the 500th could not be chosen as its food. The array gets room for all.
 */
public final class InventoryPetsFoodList1710 {
    static final int ROOM = Short.MAX_VALUE;

    private InventoryPetsFoodList1710() {}

    public static int apply(ClassNode node, LegacyVersion version) {
        if (version != LegacyVersion.V1_7_10 || !node.name.equals("com/inventorypets/petCustom") && !node.name.equals("com/inventorypets/GuiCustomPet")) return 0;
        int changed = 0;
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof TypeInsnNode array && array.getOpcode() == Opcodes.ANEWARRAY && array.desc.endsWith("net/minecraft/item/ItemStack")
                        && insn.getPrevious() instanceof IntInsnNode size && size.getOpcode() == Opcodes.SIPUSH && size.operand == 500) {
                    size.operand = ROOM;
                    changed++;
                }
            }
        }
        return changed;
    }
}

package org.kylebeep.legacyconnector.loader.transform;

import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A tile entity that is an inventory in name only: every slot always reads empty, what is put into one is ignored and a slot takes 0 items. With a
 * {@code getSizeInventory} of more than 0 it ends a server: the usual insertion loop of old machines ("while something is left: find an empty slot,
 * put in {@code min(stack limit, max stack size)} items, subtract them") finds an empty slot, subtracts 0 and starts over, for ever (#766: a generator
 * beside a machine that hands its products to the inventories around it). The two did this to each other in the old game too. Most mods answer 0 slots for
 * such a tile entity, and so does this one after the pass: nothing it could hold is lost, as it cannot hold anything.
 *
 * <p>Only where the class itself says all of it with constants, and no class below it says otherwise.
 */
public final class SlotlessInventories {
    private SlotlessInventories() {}

    /** @return 1 when the class now has no slots */
    public static int apply(ClassNode node, Hierarchy h, LegacyVersion version) {
        LegacyVersion family = version.family();
        if (family != LegacyVersion.V1_7_10 && family != LegacyVersion.V1_12_2 || (node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        String mc = version.linkPrefix() + "net/minecraft/", stack = "L" + mc + "item/ItemStack;";
        MethodNode size = own(node, "getSizeInventory", "()I");
        if (size == null || slots(size) <= 0) return 0;
        MethodNode limit = own(node, "getInventoryStackLimit", "()I"), get = own(node, "getStackInSlot", "(I)" + stack),
                set = own(node, "setInventorySlotContents", "(I" + stack + ")V");
        if (limit == null || constant(limit) != 0 || get == null || !empty(get, mc + "item/ItemStack") || set == null || !nothing(set)) return 0;
        if (!h.isSubclassOf(node.name, mc + "tileentity/TileEntity") || !h.isSubclassOf(node.name, mc + "inventory/IInventory")) return 0;
        for (MethodNode m : new MethodNode[] {limit, get, set}) if (h.overriddenBelow(node.name, m.name + m.desc)) return 0;
        none(size);
        // the slots of a side, as Forge asked for them before 1.6
        for (MethodNode m : node.methods) {
            if (m.name.equals("getSizeInventorySide") && m.desc.endsWith(")I") && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0) none(m);
        }
        return 1;
    }

    private static final String CONTAINER = "net/minecraft/world/Container", STACK = "net/minecraft/world/item/ItemStack";

    /**
     * The same for a mod of 1.13.2 to 1.20.1, whose classes have the game's own names by now. {@code extended}: whether another class of the jar extends the class
     * (such a class is left alone).
     */
    public static int applyInPlace(ClassNode node, java.util.function.BiPredicate<String, String> subclass, java.util.function.Predicate<String> extended) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return 0;
        MethodNode size = own(node, "getContainerSize", "()I");
        if (size == null || slots(size) <= 0) return 0;
        MethodNode limit = own(node, "getMaxStackSize", "()I"), get = own(node, "getItem", "(I)L" + STACK + ";"), set = own(node, "setItem", "(IL" + STACK + ";)V");
        if (limit == null || constant(limit) != 0 || get == null || !empty(get, STACK) || set == null || !nothing(set)) return 0;
        if (!subclass.test(node.name, "net/minecraft/world/level/block/entity/BlockEntity") || !subclass.test(node.name, CONTAINER) || extended.test(node.name)) return 0;
        none(size);
        return 1;
    }

    private static MethodNode own(ClassNode node, String name, String desc) {
        for (MethodNode m : node.methods) {
            if (m.name.equals(name) && m.desc.equals(desc)) return (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0 ? m : null;
        }
        return null;
    }

    private static void none(MethodNode m) {
        m.instructions = new InsnList();
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.tryCatchBlocks = new java.util.ArrayList<>();
        m.localVariables = null;
        m.visibleLocalVariableAnnotations = null;
        m.invisibleLocalVariableAnnotations = null;
        m.maxStack = 1;
    }

    /** The constant number of slots, or 1 for one that is worked out. */
    private static int slots(MethodNode m) {
        int n = constant(m);
        return n == Integer.MIN_VALUE ? 1 : n;
    }

    /** The number the method always returns; {@code Integer.MIN_VALUE} when it is not a plain small constant. */
    private static int constant(MethodNode m) {
        AbstractInsnNode value = code(m.instructions.getFirst()), end = value == null ? null : code(value.getNext());
        if (end == null || end.getOpcode() != Opcodes.IRETURN) return Integer.MIN_VALUE;
        int op = value.getOpcode();
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
        return op == Opcodes.BIPUSH || op == Opcodes.SIPUSH ? ((IntInsnNode) value).operand : Integer.MIN_VALUE;
    }

    /** Always null, or 1.12.2's empty stack. */
    private static boolean empty(MethodNode m, String stack) {
        AbstractInsnNode value = code(m.instructions.getFirst()), end = value == null ? null : code(value.getNext());
        if (end == null || end.getOpcode() != Opcodes.ARETURN) return false;
        return value.getOpcode() == Opcodes.ACONST_NULL
                || value instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && f.owner.equals(stack) && f.name.equals("EMPTY");
    }

    private static boolean nothing(MethodNode m) {
        AbstractInsnNode first = code(m.instructions.getFirst());
        return first != null && first.getOpcode() == Opcodes.RETURN;
    }

    /** The instruction, or the next one behind labels, line numbers and frames. */
    private static AbstractInsnNode code(AbstractInsnNode insn) {
        while (insn != null && insn.getOpcode() < 0) insn = insn.getNext();
        return insn;
    }
}

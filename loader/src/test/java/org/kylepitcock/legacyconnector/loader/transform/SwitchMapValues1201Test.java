package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** A {@code values()} row (EquipmentSlot: the six 1.20.1 slots) must not shrink a compiler-made switch map, whose size is {@code E.values().length}. */
class SwitchMapValues1201Test {
    private static final String SLOT = "net/minecraft/world/entity/EquipmentSlot";

    private static MethodInsnNode values(InsnList list) {
        MethodInsnNode call = new MethodInsnNode(Opcodes.INVOKESTATIC, SLOT, "values", "()[L" + SLOT + ";", false);
        list.add(call);
        return call;
    }

    @Test
    void switchMapSizeIsRecognised() {
        InsnList list = new InsnList();
        MethodInsnNode call = values(list);
        list.add(new LabelNode());
        list.add(new InsnNode(Opcodes.ARRAYLENGTH));
        list.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
        assertTrue(Mc1201Migration.switchMapSize(call));
    }

    @Test
    void otherUsesAreNot() {
        InsnList loop = new InsnList();
        MethodInsnNode iterated = values(loop);
        loop.add(new InsnNode(Opcodes.DUP));
        assertFalse(Mc1201Migration.switchMapSize(iterated));

        InsnList perSlot = new InsnList();
        MethodInsnNode sized = values(perSlot);
        perSlot.add(new InsnNode(Opcodes.ARRAYLENGTH));
        perSlot.add(new TypeInsnNode(Opcodes.ANEWARRAY, "net/minecraft/world/item/ItemStack"));
        assertFalse(Mc1201Migration.switchMapSize(sized));
    }
}

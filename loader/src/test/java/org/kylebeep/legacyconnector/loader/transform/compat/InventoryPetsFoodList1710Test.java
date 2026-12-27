package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class InventoryPetsFoodList1710Test {
    private static ClassNode pet(String name) {
        ClassNode node = new ClassNode();
        node.name = name;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        for (int size : new int[] {500, 300}) {
            m.instructions.add(new IntInsnNode(Opcodes.SIPUSH, size));
            m.instructions.add(new TypeInsnNode(Opcodes.ANEWARRAY, "legacyconnector/v1_7_10/net/minecraft/item/ItemStack"));
        }
        node.methods.add(m);
        return node;
    }

    @Test
    void theFoodListHoldsEveryItem() {
        ClassNode node = pet("com/inventorypets/petCustom");
        assertEquals(1, InventoryPetsFoodList1710.apply(node, LegacyVersion.V1_7_10));
        assertEquals(InventoryPetsFoodList1710.ROOM, ((IntInsnNode) node.methods.get(0).instructions.get(0)).operand);
        assertEquals(300, ((IntInsnNode) node.methods.get(0).instructions.get(2)).operand);
        assertEquals(0, InventoryPetsFoodList1710.apply(pet("com/inventorypets/petCustom"), LegacyVersion.V1_12_2));
        assertEquals(0, InventoryPetsFoodList1710.apply(pet("other/Pet"), LegacyVersion.V1_7_10));
    }
}

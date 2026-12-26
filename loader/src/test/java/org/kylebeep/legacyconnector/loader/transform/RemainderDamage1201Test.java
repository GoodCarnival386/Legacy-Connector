package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class RemainderDamage1201Test {
    private static MethodNode method(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/item/ItemStack", "getDamageValue", "()I", false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/item/ItemStack", "setDamageValue", "(I)V", false));
        return m;
    }

    @Test
    void onlyTheCraftingRemainderIsRewritten() {
        String desc = "(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;";
        ClassNode node = new ClassNode();
        node.name = "mod/Tool";
        node.methods.add(method("getCraftingRemainingItem", desc));
        node.methods.add(method("use", desc));
        assertEquals(2, RemainderDamage1201.apply(node));
        assertEquals(RemainderDamage1201.HELPER, ((MethodInsnNode) node.methods.get(0).instructions.get(0)).owner);
        assertEquals("net/minecraft/world/item/ItemStack", ((MethodInsnNode) node.methods.get(1).instructions.get(0)).owner);
    }
}

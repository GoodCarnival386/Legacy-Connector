package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class LootEntry1132PassTest {
    private static final String CONTAINER = "net/minecraft/world/level/storage/loot/entries/LootPoolEntryContainer", OURS = "org/kylebeep/legacyconnector/v1_13_2/migrate/LootEntry1132";
    private static final String MADE = "(II[Lnet/minecraft/world/level/storage/loot/predicates/LootItemCondition;Ljava/lang/String;)V";

    private static ClassNode of(String name, String superName) {
        ClassNode node = new ClassNode();
        node.name = name;
        node.superName = superName;
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", MADE, null, null);
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", MADE, false));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CONTAINER, "getWeight", "()I", false));
        node.methods.add(method);
        return node;
    }

    private static String owner(ClassNode node, int at) {
        return ((MethodInsnNode) node.methods.getFirst().instructions.get(at)).owner;
    }

    @Test
    void aModsOwnEntryGetsTheOldSuperClass() {
        ClassNode node = of("amod/Entry", CONTAINER);
        LootEntry1132Pass.apply(node);
        assertEquals(OURS, node.superName);
        assertEquals(OURS, owner(node, 0));
        assertEquals(CONTAINER, owner(node, 1));
    }

    @Test
    void othersStay() {
        ClassNode node = of("amod/Sub", "amod/Entry");
        assertEquals(0, LootEntry1132Pass.apply(node));
        assertEquals("amod/Entry", node.superName);
    }
}

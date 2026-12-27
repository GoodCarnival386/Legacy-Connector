package org.kylebeep.legacyconnector.loader.shim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** The original's private methods and constructors a mod's access transformer may name are open in the shim; the shim's own helpers are not. */
class OpenedPrivatesTest {
    private static ClassNode node(String name, int access) {
        ClassNode node = new ClassNode();
        node.name = name;
        node.access = access;
        return node;
    }

    private static boolean opened(ClassNode node, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE, name, desc, null, null);
        node.methods.add(m);
        ShimAccessWidener.openVanillaPrivates(node);
        return (m.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PRIVATE)) == Opcodes.ACC_PUBLIC;
    }

    @Test
    void aMethodWithoutAnMcpNameOpens() {
        for (String version : new String[] {"v1_7_10", "v1_12_2"}) {
            ClassNode node = node("legacyconnector/" + version + "/net/minecraft/block/BlockDynamicLiquid", Opcodes.ACC_PUBLIC);
            assertEquals(true, opened(node, "func_149807_p", "()Z"));
            assertEquals(true, opened(node, "func_190527_a_", "()Z"));
            assertEquals(false, opened(node, "func_helper", "()Z"));
            assertEquals(false, opened(node, "theShimsOwnHelper", "()Z"));
            assertEquals(false, opened(node, "mcc$func_1_a", "()Z"));
        }
    }

    @Test
    void aConstructorOfOldTypesOpensAndOneOfAModernObjectDoesNot() {
        ClassNode node = node("legacyconnector/v1_7_10/net/minecraft/block/material/MapColor", Opcodes.ACC_PUBLIC);
        assertEquals(true, opened(node, "<init>", "(II)V"));
        assertEquals(true, opened(node, "<init>", "(Llegacyconnector/v1_7_10/net/minecraft/world/World;)V"));
        assertEquals(false, opened(node, "<init>", "(Lnet/minecraft/world/level/Level;)V"));
        assertEquals(false, opened(node("legacyconnector/v1_7_10/net/minecraft/item/EnumRarity", Opcodes.ACC_PUBLIC | Opcodes.ACC_ENUM),
                "<init>", "(Ljava/lang/String;I)V"));
    }

    @Test
    void classesOutsideTheOldGameStayAsTheyAre() {
        assertEquals(false, opened(node("org/example/Mod", Opcodes.ACC_PUBLIC), "func_149807_p", "()Z"));
    }
}

package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The two classes in the shapes they have in BuildCraft 3.1.5's client build. */
class BuildCraftWorlds125Test implements Opcodes {
    private static ClassNode node(String name, int access, String method, String desc, int... code) {
        ClassNode node = new ClassNode();
        node.visit(V1_6, ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodNode m = new MethodNode(access, method, desc, null, null);
        for (int op : code) m.instructions.add(new InsnNode(op));
        node.methods.add(m);
        return node;
    }

    @Test
    void theOneWorldsKeyBecomesTheSide() {
        ClassNode proxy = node("buildcraft/core/CoreProxy", ACC_PUBLIC | ACC_STATIC, "getHash", "(Lw/IBlockAccess;)J", LCONST_0, LRETURN);
        assertEquals(1, BuildCraftWorlds125.apply(proxy, LegacyVersion.V1_4_7));
        MethodInsnNode call = (MethodInsnNode) proxy.methods.get(0).instructions.get(1);
        assertEquals("of(Ljava/lang/Object;)J", call.name + call.desc);
    }

    @Test
    void aBuildThatTellsWorldsApartStays() {
        ClassNode proxy = node("buildcraft/core/CoreProxy", ACC_PUBLIC | ACC_STATIC, "getHash", "(Lw/IBlockAccess;)J", LCONST_1, LRETURN);
        assertEquals(0, BuildCraftWorlds125.apply(proxy, LegacyVersion.V1_4_7));
    }

    @Test
    void theTableIsUsedByOneThreadAtATime() {
        ClassNode table = node("buildcraft/core/PersistentWorld", ACC_PUBLIC, "getTile", "(Lb/BlockIndex;)Lb/PersistentTile;", ACONST_NULL, ARETURN);
        assertEquals(1, BuildCraftWorlds125.apply(table, LegacyVersion.V1_4_7));
        assertNotEquals(0, table.methods.get(0).access & ACC_SYNCHRONIZED);
    }
}

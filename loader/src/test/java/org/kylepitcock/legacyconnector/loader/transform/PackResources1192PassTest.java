package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A 1.18.2 pack class with the old resource methods gets 1.21.1's getResource / listResources / getRootResource through LegacyPack1192. */
class PackResources1192PassTest implements Opcodes {
    private static MethodNode stub(String name, String desc) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new InsnNode(desc.endsWith("Z") ? ICONST_0 : ACONST_NULL));
        m.instructions.add(new InsnNode(desc.endsWith("Z") ? IRETURN : ARETURN));
        m.maxStack = 1;
        m.maxLocals = 10;
        return m;
    }

    private static boolean has(ClassNode n, String name, String descStart) {
        return n.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.startsWith(descStart));
    }

    @Test
    void anOldPackGetsTheNewMethods() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "test/DynamicPack";
        n.superName = "java/lang/Object";
        n.interfaces.add("net/minecraft/server/packs/PackResources");
        n.methods.add(stub("getResource", PackResources1192Pass.OLD_GET));
        n.methods.add(stub("hasResource", PackResources1192Pass.OLD_HAS));
        n.methods.add(stub("getResources", PackResources1192Pass.OLD_LIST_1182));
        n.methods.add(stub("getRootResource", PackResources1192Pass.OLD_ROOT));
        assertEquals(7, PackResources1192Pass.apply(n));
        assertTrue(n.interfaces.contains(PackResources1192Pass.IFACE));
        assertTrue(has(n, "getResource", "(Lnet/minecraft/server/packs/PackType;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/server/packs/resources/IoSupplier;"));
        assertTrue(has(n, "listResources", "(Lnet/minecraft/server/packs/PackType;Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/server/packs/PackResources$ResourceOutput;)V"));
        assertTrue(has(n, "getRootResource", "([Ljava/lang/String;)"));
        assertTrue(has(n, "legacyconnector$list", "("));
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
        assertEquals(0, PackResources1192Pass.apply(n), "a second pass adds nothing new");
    }

    @Test
    void otherClassesStay() {
        ClassNode n = new ClassNode();
        n.name = "test/Other";
        n.superName = "java/lang/Object";
        assertEquals(0, PackResources1192Pass.apply(n));
    }
}

package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The 1.16.5 client resource API the forward tables translate (texture animation metadata, languages, skins, sounds, splashes, model bakery statics):
 * a 1.16 jar's access, run through the whole 1.16.5 chain, must reach the layer's helper with the helper's descriptor.
 */
class ClientResourceRows1165Test {
    static final String CLIENT = "org/kylepitcock/legacyconnector/v1_16_5/client/";

    private static ClassNode modClass(MethodNode m) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/ClientThing";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        return node;
    }

    /** The method's instructions after the 1.16.5 chain, as "owner.name desc" of each call and field access. */
    static List<String> migrated(AbstractInsnNode... body) {
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "run", "()V", null, null);
        for (AbstractInsnNode in : body) m.instructions.add(in);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 10;
        m.maxLocals = 10;
        ClassNode node = modClass(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.16.5"));
        return Arrays.stream(m.instructions.toArray()).map(in -> {
            if (in instanceof MethodInsnNode c) return c.owner + "." + c.name + c.desc;
            if (in instanceof FieldInsnNode f) return f.owner + "." + f.name + ":" + f.desc;
            return null;
        }).filter(s -> s != null).toList();
    }

    static MethodInsnNode call(int op, String owner, String name, String desc) {
        return new MethodInsnNode(op, owner, name, desc, op == Opcodes.INVOKEINTERFACE);
    }

    @Test
    void staticDefinitionsAreReadAndReplacedThroughTheLayersMap() {
        String bakery = "net/minecraft/client/resources/model/ModelBakery";
        List<String> calls = migrated(new FieldInsnNode(Opcodes.GETSTATIC, bakery, "STATIC_DEFINITIONS", "Ljava/util/Map;"),
                new FieldInsnNode(Opcodes.PUTSTATIC, bakery, "STATIC_DEFINITIONS", "Ljava/util/Map;"));
        assertEquals(List.of(CLIENT + "RemovedFields1165.staticDefinitions()Ljava/util/Map;",
                CLIENT + "RemovedFields1165.setStaticDefinitions(Ljava/util/Map;)V"), calls);
    }
}

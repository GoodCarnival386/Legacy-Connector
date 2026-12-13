package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** 1.20.1 triage of the runtime failure classes: call rows that keep a load-path call of a translated mod from throwing. */
class Triage1201Test implements Opcodes {
    private static final String MIGRATE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";

    private static MethodNode run(MethodInsnNode call) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/Mod";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "go", "()V", null, null);
        c.methods.add(m);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(RETURN));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);
        return m;
    }

    private static MethodInsnNode last(MethodNode m) {
        MethodInsnNode out = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out = c;
        return out;
    }

    @Test
    void entityDataSerializerRegistrationGoesToTheVanillaIdMap() {
        MethodInsnNode call = last(run(new MethodInsnNode(INVOKESTATIC, "net/minecraft/network/syncher/EntityDataSerializers", "registerSerializer",
                "(Lnet/minecraft/network/syncher/EntityDataSerializer;)V", false)));
        assertNotNull(call);
        assertEquals(MIGRATE + "MiscCompat", call.owner);
        assertEquals("registerEntityDataSerializer", call.name);
        assertEquals("(Lnet/minecraft/network/syncher/EntityDataSerializer;)V", call.desc);
    }
}

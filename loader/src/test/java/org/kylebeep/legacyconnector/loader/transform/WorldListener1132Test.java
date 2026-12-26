package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** 1.13.2's {@code World.addEventListener} and {@code removeEventListener} go to the layer, and the listener's methods have the names the ids join to. */
class WorldListener1132Test {
    private static final String LISTENER = "org/kylebeep/legacyconnector/v1_13_2/migrate/WorldListener1132";

    @Test
    void theCallsGoToTheLayer() {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        for (String id : List.of("func_72954_a", "func_72848_b")) {
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/level/Level", id, "(L" + LISTENER + ";)V", false));
        }
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 4;
        m.maxLocals = 1;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Own";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.13.2"));
        assertEquals(List.of("add", "remove"), Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode c
                && c.owner.endsWith("WorldListeners1132")).map(i -> ((MethodInsnNode) i).name).toList());
    }

    @Test
    void theListenersNames() {
        Mcp1165Names n = Mcp1165Names.get("1.13.2");
        assertTrue(n.available(), "no 1.13.2 name tables in this build");
        assertEquals(List.of("setBlocksDirty", "globalLevelEvent", "levelEvent", "blockChanged", "addParticle", "addParticle", "playStreamingMusic", "destroyBlockProgress"),
                java.util.stream.Stream.of("func_147585_a", "func_180440_a", "func_180439_a", "func_184376_a", "func_195461_a", "func_195462_a", "func_184377_a", "func_180441_b")
                        .map(n::memberName).toList());
        for (String id : List.of("func_72703_a", "func_72709_b", "func_184375_a", "func_174959_b")) assertEquals(null, n.memberName(id), id);
    }
}

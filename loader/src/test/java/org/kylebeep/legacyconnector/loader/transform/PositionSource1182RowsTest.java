package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Up to 1.18.2 a position source answered a block, since 1.19 a point, both in an Optional: the signature is the same, so only the rows tell. */
class PositionSource1182RowsTest {
    private static final String SOURCE = "net/minecraft/world/level/gameevent/PositionSource", LEVEL = "Lnet/minecraft/world/level/Level;";
    private static final String DESC = "(" + LEVEL + ")Ljava/util/Optional;";

    /** A mod's own source, and a method of the same class that asks another one. */
    private static List<String> calls(String version, String method) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "test/Spot";
        n.superName = "java/lang/Object";
        n.interfaces.add(SOURCE);
        MethodNode own = new MethodNode(Opcodes.ACC_PUBLIC, "getPosition", DESC, null, null);
        own.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Optional", "empty", "()Ljava/util/Optional;", false));
        own.instructions.add(new InsnNode(Opcodes.ARETURN));
        own.maxStack = 1;
        own.maxLocals = 2;
        MethodNode asks = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "asks", "(L" + SOURCE + ";" + LEVEL + ")Ljava/util/Optional;", null, null);
        asks.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        asks.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        asks.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, SOURCE, "getPosition", DESC, true));
        asks.instructions.add(new InsnNode(Opcodes.ARETURN));
        asks.maxStack = asks.maxLocals = 2;
        n.methods.add(own);
        n.methods.add(asks);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            if (!m.name.equals(method) || (m.access & Opcodes.ACC_SYNTHETIC) != 0) continue;
            for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
        }
        return out;
    }

    @Test
    void upTo1182() {
        for (String v : new String[] {"1.17.1", "1.18.2"}) {
            assertEquals(List.of("Optional.empty", "GameEvents1182.points"), calls(v, "getPosition"), v);
            assertEquals(List.of("GameEvents1182.getPosition"), calls(v, "asks"), v);
        }
    }

    @Test
    void since119() {
        for (String v : new String[] {"1.19.2", "1.20.1"}) {
            assertEquals(List.of("Optional.empty"), calls(v, "getPosition"), v);
            assertEquals(List.of("PositionSource.getPosition"), calls(v, "asks"), v);
        }
    }
}

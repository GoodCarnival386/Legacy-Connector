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
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.13.2 to 1.15.2 mod's screen that answers clicks on a text itself is asked by the game, and its super call does not come back to it. */
class ClickedText1152Test {
    private static final String SCREEN = "net/minecraft/client/gui/screens/Screen";
    private static final String OLD = "(Lnet/minecraft/network/chat/Component;)Z";
    private static final String NOW = "(Lnet/minecraft/network/chat/Style;)Z";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_15_2/migrate/RemovedClient1152";

    private static List<String> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(MethodInsnNode.class::isInstance).map(MethodInsnNode.class::cast)
                .map(c -> c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name + c.desc).toList();
    }

    @Test
    void theScreenIsAskedAndPassesTheClickOn() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/OwnChat";
        node.superName = SCREEN;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "handleComponentClicked", OLD, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, SCREEN, "handleComponentClicked", OLD, false));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.15.2"));
        var own = calls(m);
        assertTrue(own.contains("RemovedClient1152.styleOf(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/Style;"), own::toString);
        assertTrue(own.contains("Screen.handleComponentClicked" + NOW), own::toString);
        var bridge = node.methods.stream().filter(b -> b.name.equals("handleComponentClicked") && b.desc.equals(NOW)).findFirst().orElseThrow();
        assertEquals(List.of("RemovedClient1152.textOf(Lnet/minecraft/network/chat/Style;)Lnet/minecraft/network/chat/Component;", "OwnChat.handleComponentClicked" + OLD),
                calls(bridge));
    }

    @Test
    void theTextUnderTheMouse() {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "f", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/client/gui/components/ChatComponent", "getClickedComponentAt",
                "(DD)Lnet/minecraft/network/chat/Component;", false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 5;
        m.maxLocals = 1;
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Reader";
        node.superName = "java/lang/Object";
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource("1.15.2"));
        assertEquals(1, Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode c && c.owner.equals(HELPER) && c.name.equals("clickedComponent")).count());
    }
}

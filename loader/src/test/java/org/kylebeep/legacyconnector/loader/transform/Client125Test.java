package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class Client125Test {
    private static final String BLOCK = "Llegacyconnector/v1_7_10/net/minecraft/block/Block;";

    private static ClassNode mod() {
        ClassNode node = new ClassNode();
        node.name = "mod_Example";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "draw", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, Client125.RENDERER, "renderBottomFace", "(" + BLOCK + "DDDI)V", false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, Client125.RENDERER, "renderStandardBlock", "(" + BLOCK + "III)Z", false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, Client125.RENDERER, "renderBlockByRenderType", "(" + BLOCK + "III)Z", false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, Client125.REDIRECTS, "registerTickHandler", "(LFml;LHandler;)V", false));
        node.methods.add(m);
        return node;
    }

    private static List<String> calls(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode insn : node.methods.get(0).instructions) {
            MethodInsnNode m = (MethodInsnNode) insn;
            out.add(m.getOpcode() + " " + m.owner.substring(m.owner.lastIndexOf('/') + 1) + "." + m.name + " " + m.desc);
        }
        return out;
    }

    @Test
    void facesAndStandardBlocksTakeTheBlocksSizeAndTicksTheClientsForm() {
        ClassNode node = mod();
        assertEquals(3, Client125.apply(node, true));
        String r = "L" + Client125.RENDERER + ";";
        assertEquals(List.of("184 Client125Calls.renderBottomFace (" + r + BLOCK + "DDDI)V", "184 Client125Calls.renderStandardBlock (" + r + BLOCK + "III)Z",
                "182 RenderBlocks.renderBlockByRenderType (" + BLOCK + "III)Z", "184 Client125Calls.registerTickHandler (LFml;LHandler;)V"), calls(node));
        assertEquals(0, Client125.apply(node, true), "a second pass finds nothing");
    }

    @Test
    void aServerBuildKeepsTheServersTicks() {
        ClassNode node = mod();
        assertEquals(2, Client125.apply(node, false));
        assertEquals("184 Redirects125.registerTickHandler (LFml;LHandler;)V", calls(node).get(3));
    }
}

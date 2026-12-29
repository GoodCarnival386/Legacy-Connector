package legacyconnector.v1_12_2.net.minecraft.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** 1.12.2 made its font renderers after the mods' preInit, so mods' code in the renderer's constructor finds the game. */
class FontsAfterMods1122Test {
    private static final String FONT = "legacyconnector/v1_12_2/net/minecraft/client/gui/FontRenderer";

    private static ClassNode read(String name) throws IOException {
        try (var in = FontsAfterMods1122Test.class.getClassLoader().getResourceAsStream(name + ".class")) {
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, 0);
            return node;
        }
    }

    /** The methods that name the font renderer in a field access or a call. */
    private static List<String> users(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : node.methods) for (var insn : m.instructions) {
            boolean uses = insn instanceof MethodInsnNode c && c.owner.equals(FONT)
                    || insn instanceof org.objectweb.asm.tree.FieldInsnNode f && f.owner.equals(FONT);
            if (uses && !out.contains(m.name)) out.add(m.name);
        }
        return out;
    }

    @Test
    void theGameIsMadeWithoutItsFonts() throws IOException {
        List<String> users = users(read("legacyconnector/v1_12_2/net/minecraft/client/Minecraft"));
        assertTrue(users.contains("mcc$makeFonts"), users.toString());
        assertTrue(!users.contains("<init>") && !users.contains("<clinit>"), users.toString());
    }

    @Test
    void theGamesFontIsMadeByTheConstructorModsHook() throws IOException {
        List<String> made = new ArrayList<>();
        for (MethodNode m : read(FONT).methods) for (var insn : m.instructions)
            if (insn instanceof MethodInsnNode c && c.owner.equals(FONT) && c.name.equals("<init>")) made.add(m.name + (c.desc.equals("()V") ? " plain" : " full"));
        assertEquals(List.of("mcc$gameFont full"), made);
    }
}

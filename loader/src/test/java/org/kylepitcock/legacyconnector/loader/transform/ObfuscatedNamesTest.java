package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A jar of 1.7.10 to 1.12.2 that was never reobfuscated to SRG gets the names Forge gave it at run time, by the table of its own version. */
class ObfuscatedNamesTest {
    private static LegacyJar jar(LegacyVersion host, LegacyVersion source) {
        LegacyJar jar = new LegacyJar(Path.of("test.jar"));
        jar.version = host;
        jar.sourceVersion = source;
        return jar;
    }

    /** {@code class Renderer extends biv} (1.8.9's Render) with an override of doRender and uses of members of the game and of the mod. */
    private static Map<String, byte[]> renderer() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Renderer", null, "biv", null);
        w.visitField(0, "own", "Lzx;", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "a", "(Lpk;DDDFF)V", null, null);
        m.visitCode();
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "ave", "A", "()Lave;", false);
        m.visitInsn(Opcodes.POP);
        // the renderer's own field and the superclass's, both through the mod's class
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "a/Renderer", "own", "Lzx;");
        m.visitInsn(Opcodes.POP);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitFieldInsn(Opcodes.GETFIELD, "a/Renderer", "b", "Lbiu;");
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(1, 10);
        m.visitEnd();
        w.visitEnd();
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("a/Renderer", w.toByteArray());
        return classes;
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        return n;
    }

    @Test
    void theNamesOfTheVersionTheJarWasBuiltFor() {
        Map<String, byte[]> classes = renderer();
        List<String> notes = ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes);
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).contains("1.8.9"), notes.get(0));

        ClassNode n = node(classes.get("a/Renderer"));
        assertEquals("net/minecraft/client/renderer/entity/Render", n.superName);
        assertEquals("Lnet/minecraft/item/ItemStack;", n.fields.get(0).desc);
        assertEquals("func_76986_a", n.methods.get(0).name);
        assertEquals("(Lnet/minecraft/entity/Entity;DDDFF)V", n.methods.get(0).desc);
        List<String> used = new ArrayList<>();
        n.methods.get(0).instructions.forEach(i -> {
            if (i instanceof MethodInsnNode m) used.add(m.owner + "." + m.name + m.desc);
            if (i instanceof FieldInsnNode f) used.add(f.owner + "." + f.name + ":" + f.desc);
        });
        assertEquals(List.of("net/minecraft/client/Minecraft.func_71410_x()Lnet/minecraft/client/Minecraft;",
                "a/Renderer.own:Lnet/minecraft/item/ItemStack;",
                "a/Renderer.field_76990_c:Lnet/minecraft/client/renderer/entity/RenderManager;"), used);
    }

    @Test
    void aJarInSrgNamesIsLeftAlone() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Mod", null, "net/minecraft/item/Item", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "a", "()V", null, null);
        m.visitCode();
        m.visitLdcInsn(5L);
        m.visitInsn(Opcodes.POP2);
        m.visitLdcInsn(Type.getObjectType("helper"));   // a class without a package of another mod
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(2, 0);
        m.visitEnd();
        w.visitEnd();
        byte[] before = w.toByteArray();
        for (LegacyVersion host : List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_12_2)) {
            Map<String, byte[]> classes = new HashMap<>(Map.of("a/Mod", before));
            assertEquals(List.of(), ObfuscatedNames.apply(jar(host, null), classes));
            assertArrayEquals(before, classes.get("a/Mod"));
        }
    }

    @Test
    void aClassTheJarHasItselfKeepsItsName() {
        Map<String, byte[]> classes = renderer();
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "zx", null, "java/lang/Object", null);
        w.visitEnd();
        classes.put("zx", w.toByteArray());
        ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_8_9), classes);
        assertEquals("Lzx;", node(classes.get("a/Renderer")).fields.get(0).desc);
        assertEquals("zx", node(classes.get("zx")).name);
    }

    @Test
    void aVersionWithoutATableSaysSo() {
        Map<String, byte[]> classes = renderer();
        byte[] before = classes.get("a/Renderer");
        List<String> notes = ObfuscatedNames.apply(jar(LegacyVersion.V1_12_2, LegacyVersion.V1_10_2), classes);
        assertTrue(notes.size() == 1 && notes.get(0).contains("no table"), notes.toString());
        assertArrayEquals(before, classes.get("a/Renderer"));
    }
}

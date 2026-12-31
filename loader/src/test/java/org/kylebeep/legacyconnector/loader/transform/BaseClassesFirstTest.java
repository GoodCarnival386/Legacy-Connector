package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * A 1.14.4 block entity renderer below the mod's own base class gets the method 1.21.1 calls, whichever of the two classes comes first in the jar, and
 * when the base class is another mod's.
 */
class BaseClassesFirstTest implements Opcodes {
    private static final String OLD_BASE = "net/minecraft/client/renderer/tileentity/TileEntityRenderer";
    private static final String OLD_RENDER = "(Lnet/minecraft/tileentity/TileEntity;DDDFI)V";
    private static final String NEW_RENDER = "(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;II)V";

    private static byte[] cls(String name, String superName, boolean renders) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(V1_8, ACC_PUBLIC | ACC_SUPER, name, null, superName, null);
        var init = w.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, superName, "<init>", "()V", false);
        init.visitInsn(RETURN);
        init.visitMaxs(1, 1);
        if (renders) {
            var render = w.visitMethod(ACC_PUBLIC, "func_199341_a", OLD_RENDER, null, null);
            render.visitInsn(RETURN);
            render.visitMaxs(0, 10);
        }
        return w.toByteArray();
    }

    private static LegacyJar jar(Path file, Map<String, byte[]> classes) throws Exception {
        try (var out = new JarOutputStream(Files.newOutputStream(file))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
            }
        }
        LegacyJar legacy = new LegacyJar(file);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = LegacyVersion.V1_14_4;
        return legacy;
    }

    private static boolean draws(Path file, String name) throws Exception {
        try (var jar = new JarFile(file.toFile()); var in = jar.getInputStream(jar.getJarEntry(name + ".class"))) {
            ClassNode n = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(n, 0);
            return n.methods.stream().anyMatch(m -> m.name.equals("render") && m.desc.equals(NEW_RENDER));
        }
    }

    @Test
    void aRendererDrawsWhereverItsBaseClassIsInTheJar(@TempDir Path dir) throws Exception {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("x/ARenderer", cls("x/ARenderer", "x/Base", true));
        classes.put("x/Base", cls("x/Base", OLD_BASE, false));
        classes.put("x/ZRenderer", cls("x/ZRenderer", "x/Base", true));
        LegacyJar legacy = jar(dir.resolve("in.jar"), classes);
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        Path output = dir.resolve("out.jar");
        var result = t.transform(legacy, output, Map.of());
        assertTrue(draws(output, "x/ZRenderer"), result.notes.toString());
        assertTrue(draws(output, "x/ARenderer"), "a class before its base class; " + result.notes);
    }

    @Test
    void aRendererDrawsOnAnotherModsBaseClass(@TempDir Path dir) throws Exception {
        LegacyJar library = jar(dir.resolve("library.jar"), Map.of("y/Base", cls("y/Base", OLD_BASE, false)));
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        Map<String, ClassInfo> peers = new HashMap<>();
        for (ClassInfo c : t.scan(library)) peers.put(c.name, c);
        LegacyJar legacy = jar(dir.resolve("in.jar"), Map.of("x/Renderer", cls("x/Renderer", "y/Base", true)));
        t.useSourceOf(legacy);
        Path output = dir.resolve("out.jar");
        var result = t.transform(legacy, output, peers);
        assertTrue(draws(output, "x/Renderer"), result.notes.toString());
    }

    private static ClassNode node(String name, String superName, String... interfaces) {
        ClassNode n = new ClassNode();
        n.name = name;
        n.superName = superName;
        n.interfaces.addAll(List.of(interfaces));
        return n;
    }

    @Test
    void theOrderIsTheJarsButForSuperTypes() {
        List<ClassNode> jar = List.of(node("d", "c", "i"), node("a", "java/lang/Object"), node("c", "b"), node("i", "java/lang/Object"), node("b", "java/lang/Object"),
                node("loop1", "loop2"), node("loop2", "loop1"), node("a", "java/lang/Object"));
        List<ClassNode> out = Forge1201Transformer.superTypesFirst(jar);
        assertEquals(List.of("b", "c", "i", "d", "a", "loop2", "loop1", "a"), out.stream().map(n -> n.name).toList());
    }
}

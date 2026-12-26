package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge moved a call of a game method into a static hook of its own: an instance handler may not follow it there, it stays at the hook's call. */
class StaticHookInjectionTest implements Opcodes {
    private static final String TARGET = "net/minecraft/test/Block", HOOKS = "net/neoforged/test/Hooks";
    private static final String POINT = "Lnet/minecraft/test/Player;hasTool()Z";

    @Test
    void theInjectionGoesToTheHooksCall(@TempDir Path dir) throws IOException {
        Path clean = jar(dir.resolve("clean.jar"), Map.of(TARGET, type(TARGET, ACC_PUBLIC, "progress", "net/minecraft/test/Player", "hasTool", "()Z")));
        Path patched = jar(dir.resolve("patched.jar"), Map.of(TARGET, type(TARGET, ACC_PUBLIC, "progress", HOOKS, "check", "()Z"),
                HOOKS, type(HOOKS, ACC_PUBLIC | ACC_STATIC, "check", "net/minecraft/test/Player", "hasTool", "()Z")));
        for (String injector : List.of("Inject", "ModifyArg")) {
            AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
            at.values = new ArrayList<>(List.of("value", "INVOKE", "target", POINT));
            AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/" + injector + ";");
            inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("progress")), "at", new ArrayList<>(List.of(at))));
            ClassNode mixin = new ClassNode();
            mixin.version = V17;
            mixin.name = "test/mixin/BlockMixin";
            mixin.superName = "java/lang/Object";
            AnnotationNode target = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
            target.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType(TARGET)))));
            mixin.invisibleAnnotations = new ArrayList<>(List.of(target));
            MethodNode handler = new MethodNode(ACC_PRIVATE, "onTool", "()V", null, null);
            handler.instructions.add(new InsnNode(RETURN));
            handler.maxLocals = 1;
            handler.visibleAnnotations = new ArrayList<>(List.of(inject));
            mixin.methods.add(handler);
            ClassWriter w = new ClassWriter(0);
            mixin.accept(w);

            List<String> notes = new ArrayList<>();
            ClassNode out = new ClassNode();
            try (GameCode game = new GameCode(clean, patched)) {
                new ClassReader(ConnectorMixins.fit(w.toByteArray(), Set.of(), game, notes)).accept(out, 0);
            }
            MethodNode after = out.methods.get(0);
            if (injector.equals("Inject")) {
                var values = after.visibleAnnotations.get(0).values;
                AnnotationNode moved = (AnnotationNode) ((List<?>) values.get(values.indexOf("at") + 1)).get(0);
                assertEquals("L" + HOOKS + ";check()Z", moved.values.get(moved.values.indexOf("target") + 1));
            } else {
                assertEquals(null, after.visibleAnnotations);
            }
            assertEquals(1, notes.size());
        }
    }

    private static byte[] type(String name, int access, String method, String callee, String call, String desc) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = name;
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(access, method, "()Z", null, null);
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, callee, call, desc, false));
        m.instructions.add(new InsnNode(IRETURN));
        m.maxStack = 1;
        m.maxLocals = 1;
        c.methods.add(m);
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    private static Path jar(Path at, Map<String, byte[]> classes) throws IOException {
        try (OutputStream out = Files.newOutputStream(at); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (var c : classes.entrySet()) {
                zip.putNextEntry(new ZipEntry(c.getKey() + ".class"));
                zip.write(c.getValue());
                zip.closeEntry();
            }
        }
        return at;
    }
}

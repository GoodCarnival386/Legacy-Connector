package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class ShadedMixinExtras1201Test {
    private static byte[] type(String name, String parameter) {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        if (parameter != null) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "hook", "(L" + parameter + ";)V", null, null);
            node.methods.add(m);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static final String COPY = "shadow/x/com/llamalad7/mixinextras/";

    private static Map<String, byte[]> classes() {
        return classes(COPY);
    }

    private static Map<String, byte[]> classes(String copy) {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put(copy + "MixinExtrasBootstrap", type(copy + "MixinExtrasBootstrap", null));
        classes.put("mod/Hooks", type("mod/Hooks", copy + "injector/wrapoperation/Operation"));
        classes.put(copy + "injector/wrapoperation/Operation", type(copy + "injector/wrapoperation/Operation", null));
        return classes;
    }

    private static Map<String, byte[]> other() {
        Map<String, byte[]> other = new LinkedHashMap<>();
        other.put("shadow/x/mixinextras.init.mixins.json", "{\"package\":\"shadow.x.com.llamalad7.mixinextras.platform.forge.mixins\"}".getBytes(StandardCharsets.UTF_8));
        other.put("mod.mixins.json", "{\"package\":\"mod.mixin\"}".getBytes(StandardCharsets.UTF_8));
        return other;
    }

    @Test
    void shadedCopyIsReplacedByThePlatforms() {
        Map<String, byte[]> classes = classes(), other = other();
        List<String> notes = ShadedMixinExtras1201.apply(classes, other, path -> true);
        assertEquals(1, notes.size());
        assertEquals(Set.of("mod/Hooks"), classes.keySet());
        assertEquals(Set.of("mod.mixins.json"), other.keySet());
        ClassNode node = new ClassNode();
        new ClassReader(classes.get("mod/Hooks")).accept(node, 0);
        assertEquals("(Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)V", node.methods.get(0).desc);
    }

    @Test
    void copyTheplatformCannotAnswerStays() {
        Map<String, byte[]> classes = classes(), other = other();
        assertTrue(ShadedMixinExtras1201.apply(classes, other, path -> false).isEmpty());
        assertEquals(3, classes.size());
        assertEquals(2, other.size());
    }

    @Test
    void copyUnderAnyPackageIsFound() {
        for (String copy : List.of("mod/lib/mixinextras/", "shadowed/llamalad7/mixinextras/", "mod/extras/")) {
            Map<String, byte[]> classes = classes(copy);
            assertEquals(1, ShadedMixinExtras1201.apply(classes, new LinkedHashMap<>(), path -> path.startsWith("com/llamalad7/mixinextras/")).size(), copy);
            assertEquals(Set.of("mod/Hooks"), classes.keySet());
            ClassNode node = new ClassNode();
            new ClassReader(classes.get("mod/Hooks")).accept(node, 0);
            assertEquals("(Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;)V", node.methods.get(0).desc);
        }
    }

    @Test
    void copyUnderItsFirstNameIsLeftToThePackageResolver() {
        Map<String, byte[]> classes = classes("com/llamalad7/mixinextras/");
        assertTrue(ShadedMixinExtras1201.apply(classes, new LinkedHashMap<>(), path -> true).isEmpty());
        assertEquals(3, classes.size());
    }
}

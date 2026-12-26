package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** 1.7.10: a mod that registers handlers itself needs an instance of each event class and handlers it may call. */
class EventClasses1710Test implements Opcodes {
    private static final String PKG = "legacyconnector/v1_7_10/cpw/mods/fml/common/eventhandler/";

    private static ClassNode node(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = V1_8;
        node.access = ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    private static MethodNode handler(ClassNode node, int access, String name, String annotation) {
        MethodNode m = new MethodNode(access, name, "(LModEvent;)V", null, null);
        if (annotation != null) m.visitAnnotation(annotation, true);
        node.methods.add(m);
        return m;
    }

    @Test
    void modEventsAndStaticHandlers() {
        ClassInfo root = new ClassInfo(PKG + "Event", "java/lang/Object", List.of(), ACC_PUBLIC);
        root.methods.put("<init>()V", ACC_PUBLIC);
        Hierarchy h = new Hierarchy(new ShimIndex(new HashMap<>(Map.of(root.name, root))), getClass().getClassLoader(), Map.of(), LegacyVersion.V1_7_10);
        ClassNode event = node("mod/ModEvent", root.name), handlers = node("mod/Handlers", "java/lang/Object");
        event.methods.add(new MethodNode(ACC_PUBLIC, "<init>", "(I)V", null, null));
        String subscribe = "L" + PKG + "SubscribeEvent;";
        MethodNode packaged = handler(handlers, ACC_STATIC, "packaged", subscribe), hidden = handler(handlers, ACC_PRIVATE | ACC_STATIC | ACC_FINAL, "hidden", subscribe);
        MethodNode instance = handler(handlers, ACC_PRIVATE, "instance", subscribe), helper = handler(handlers, ACC_PRIVATE | ACC_STATIC, "helper", null);
        for (ClassNode n : List.of(event, handlers)) h.addLocal(ClassInfo.of(n));

        LegacyJarTransformer.eventClasses1710(List.of(event, handlers), h);

        assertTrue(event.methods.stream().anyMatch(m -> m.name.equals("<init>") && m.desc.equals("()V") && (m.access & ACC_PUBLIC) != 0));
        assertEquals(ACC_PUBLIC | ACC_STATIC, packaged.access);
        assertEquals(ACC_PUBLIC | ACC_STATIC | ACC_FINAL, hidden.access);
        assertEquals(ACC_PRIVATE, instance.access, "FML never took it, and an instance method's access decides what it overrides");
        assertEquals(ACC_PRIVATE | ACC_STATIC, helper.access);
        assertTrue(handlers.methods.stream().noneMatch(m -> m.name.equals("<init>")));
    }
}

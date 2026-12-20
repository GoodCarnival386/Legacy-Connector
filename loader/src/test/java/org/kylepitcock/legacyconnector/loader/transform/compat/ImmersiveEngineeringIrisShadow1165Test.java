package org.kylepitcock.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class ImmersiveEngineeringIrisShadow1165Test implements Opcodes {
    /** IE 1.16.5's holder shape: a static no-argument flush (here: counts its calls). */
    private static ClassNode holder() {
        ClassNode node = new ClassNode();
        node.visit(V17, ACC_PUBLIC, ImmersiveEngineeringIrisShadow1165.HOLDER, null, "java/lang/Object", null);
        node.fields.add(new FieldNode(ACC_PUBLIC | ACC_STATIC, "flushes", "I", null, null));
        MethodNode flush = new MethodNode(ACC_PUBLIC | ACC_STATIC, "afterTERRendering", "()V", null, null);
        flush.instructions.add(new FieldInsnNode(GETSTATIC, node.name, "flushes", "I"));
        flush.instructions.add(new InsnNode(ICONST_1));
        flush.instructions.add(new InsnNode(IADD));
        flush.instructions.add(new FieldInsnNode(PUTSTATIC, node.name, "flushes", "I"));
        flush.instructions.add(new InsnNode(RETURN));
        flush.maxStack = 2;
        node.methods.add(flush);
        return node;
    }

    @Test
    void theHolderGetsTheFlushIrisCallsAndItRunsIesOwn() throws Exception {
        ClassNode node = holder();
        assertEquals(1, ImmersiveEngineeringIrisShadow1165.apply(node));
        assertEquals(0, ImmersiveEngineeringIrisShadow1165.apply(node), "added once");

        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
        node.accept(w);
        byte[] bytes = w.toByteArray();
        // NeoForge is not on the loader's test classpath: a stand-in of the event class, defined next to the holder
        ClassWriter ew = new ClassWriter(0);
        ew.visit(V17, ACC_PUBLIC, "net/neoforged/neoforge/client/event/RenderLevelStageEvent", null, "java/lang/Object", null);
        ew.visitEnd();
        byte[] eventBytes = ew.toByteArray();
        class Loader extends ClassLoader {
            Loader() {
                super(ImmersiveEngineeringIrisShadow1165Test.class.getClassLoader());
            }

            Class<?> define(String name, byte[] b) {
                return defineClass(name, b, 0, b.length);
            }
        }
        Loader loader = new Loader();
        Class<?> event = loader.define("net.neoforged.neoforge.client.event.RenderLevelStageEvent", eventBytes);
        Class<?> cls = loader.define(node.name.replace('/', '.'), bytes);
        Method bridge = cls.getMethod("afterTERRendering", event);
        assertTrue(Modifier.isStatic(bridge.getModifiers()) && Modifier.isPublic(bridge.getModifiers()), "public static, as Iris's findStatic needs");
        bridge.invoke(null, (Object) null);
        assertEquals(1, cls.getField("flushes").getInt(null), "the overload runs IE's own flush");
    }

    @Test
    void otherClassesAndOtherShapesAreLeftAlone() {
        ClassNode other = holder();
        other.name = "blusunrize/immersiveengineering/client/utils/Other";
        assertEquals(0, ImmersiveEngineeringIrisShadow1165.apply(other));

        ClassNode modern = holder();
        modern.methods.add(new MethodNode(ACC_PUBLIC | ACC_STATIC, "afterTERRendering", ImmersiveEngineeringIrisShadow1165.EVENT_DESC, null, null));
        assertEquals(0, ImmersiveEngineeringIrisShadow1165.apply(modern), "a holder that already has it");

        ClassNode noFlush = holder();
        noFlush.methods.removeIf(m -> m.name.equals("afterTERRendering"));
        assertEquals(0, ImmersiveEngineeringIrisShadow1165.apply(noFlush));
        assertTrue(noFlush.methods.stream().noneMatch(m -> m.name.equals("afterTERRendering")));
    }
}

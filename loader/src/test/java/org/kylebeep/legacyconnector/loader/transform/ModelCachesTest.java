package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** The maps a baked model makes for its own fields get their locked subclass; everything else stays. */
class ModelCachesTest implements Opcodes {
    private static ClassNode model() {
        ClassNode n = new ClassNode();
        n.visit(V17, ACC_PUBLIC, "some/mod/QuadModel", null, "java/lang/Object", new String[] {ModelCaches.BAKED_MODEL});
        MethodNode s = new MethodNode(ACC_STATIC, "<clinit>", "()V", null, null);
        // Thermal: Map FLUID = new Object2ObjectOpenHashMap(), IdentityHashMap UNDERLAY = new IdentityHashMap()
        make(s, "it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap");
        s.visitFieldInsn(PUTSTATIC, n.name, "FLUID", "Ljava/util/Map;");
        make(s, "java/util/IdentityHashMap");
        s.visitFieldInsn(PUTSTATIC, n.name, "UNDERLAY", "Ljava/util/IdentityHashMap;");
        // new HashMap(new HashMap()): only the outer one is the field's
        s.visitTypeInsn(NEW, "java/util/HashMap");
        s.visitInsn(DUP);
        make(s, "java/util/HashMap");
        s.visitMethodInsn(INVOKESPECIAL, "java/util/HashMap", "<init>", "(Ljava/util/Map;)V", false);
        s.visitFieldInsn(PUTSTATIC, n.name, "COPY", "Ljava/util/Map;");
        make(s, "java/util/concurrent/ConcurrentHashMap");
        s.visitFieldInsn(PUTSTATIC, n.name, "SAFE", "Ljava/util/Map;");
        make(s, "java/util/HashMap");
        s.visitFieldInsn(PUTSTATIC, "some/mod/Other", "THEIRS", "Ljava/util/Map;");
        s.visitInsn(RETURN);
        n.methods.add(s);
        MethodNode i = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        i.visitVarInsn(ALOAD, 0);
        i.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        i.visitVarInsn(ALOAD, 0);
        i.visitMethodInsn(INVOKESTATIC, "com/google/common/collect/Maps", "newHashMap", "()Ljava/util/HashMap;", false);
        i.visitFieldInsn(PUTFIELD, n.name, "cache", "Ljava/util/Map;");
        i.visitInsn(RETURN);
        n.methods.add(i);
        MethodNode g = new MethodNode(ACC_PUBLIC, "getQuads", "()V", null, null);
        make(g, "java/util/HashMap");
        g.visitInsn(POP);
        g.visitInsn(RETURN);
        n.methods.add(g);
        return n;
    }

    private static void make(MethodNode m, String type) {
        m.visitTypeInsn(NEW, type);
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, type, "<init>", "()V", false);
    }

    private static List<String> made(ClassNode n, String method) {
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            if (!m.name.equals(method)) continue;
            for (AbstractInsnNode in : m.instructions) if (in instanceof TypeInsnNode t && t.getOpcode() == NEW) out.add(t.desc);
        }
        return out;
    }

    @Test
    void aModelsOwnMapsAreLocked() {
        ClassNode n = model();
        assertEquals(4, ModelCaches.apply(n, name -> name.equals("some/mod/QuadModel")));
        assertEquals(List.of(ModelCaches.MAPS + "Open", ModelCaches.MAPS + "Identity", ModelCaches.MAPS + "Hash", "java/util/HashMap",
                "java/util/concurrent/ConcurrentHashMap", "java/util/HashMap"), made(n, "<clinit>"));
        assertEquals(List.of(ModelCaches.MAPS + "Hash"), made(n, "<init>"));
        assertEquals(List.of("java/util/HashMap"), made(n, "getQuads"));
        assertEquals(0, ModelCaches.apply(n, name -> true), "once");
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
    }

    @Test
    void aClassThatIsNoModelKeepsItsMaps() {
        ClassNode n = model();
        assertEquals(0, ModelCaches.apply(n, name -> false));
        assertEquals("java/util/IdentityHashMap", made(n, "<clinit>").get(1));
    }
}

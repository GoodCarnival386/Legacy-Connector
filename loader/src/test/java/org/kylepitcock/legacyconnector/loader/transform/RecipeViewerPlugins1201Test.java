package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.util.CheckClassAdapter;

/** {@link RecipeViewerPlugins1201}: a recipe viewer plugin's constructors first wait for the plugin's mod; other classes stay as they are. */
class RecipeViewerPlugins1201Test implements Opcodes {

    private static ClassNode plugin(boolean annotated) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/integrations/ViewerPlugin";
        n.superName = "java/lang/Object";
        if (annotated) {
            n.visibleAnnotations = new ArrayList<>();
            n.visibleAnnotations.add(new AnnotationNode(RecipeViewerPlugins1201.ANNOTATION));
        }
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxStack = 1;
        init.maxLocals = 1;
        n.methods.add(init);
        MethodNode other = new MethodNode(ACC_PUBLIC, "getPluginUid", "()Ljava/lang/Object;", null, null);
        other.instructions.add(new InsnNode(ACONST_NULL));
        other.instructions.add(new InsnNode(ARETURN));
        other.maxStack = 1;
        other.maxLocals = 1;
        n.methods.add(other);
        return n;
    }

    @Test
    void aPluginConstructorWaitsForItsModFirst() {
        ClassNode n = plugin(true);
        assertEquals(1, RecipeViewerPlugins1201.apply(n));
        MethodNode init = n.methods.get(0);
        LdcInsnNode ldc = assertInstanceOf(LdcInsnNode.class, init.instructions.getFirst());
        assertEquals(Type.getObjectType(n.name), ldc.cst);
        MethodInsnNode call = assertInstanceOf(MethodInsnNode.class, ldc.getNext());
        assertEquals(RecipeViewerPlugins1201.OWNER, call.owner);
        assertEquals(RecipeViewerPlugins1201.NAME, call.name);
        assertEquals(RecipeViewerPlugins1201.DESC, call.desc);
        assertEquals(2, n.methods.get(1).instructions.size(), "other methods stay");

        assertEquals(0, RecipeViewerPlugins1201.apply(n), "a second pass adds nothing");

        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        n.accept(w);
        java.io.StringWriter problems = new java.io.StringWriter();
        CheckClassAdapter.verify(new ClassReader(w.toByteArray()), false, new java.io.PrintWriter(problems));
        assertTrue(problems.toString().isEmpty(), problems.toString());
    }

    @Test
    void otherClassesStay() {
        ClassNode n = plugin(false);
        assertEquals(0, RecipeViewerPlugins1201.apply(n));
        assertInstanceOf(VarInsnNode.class, n.methods.get(0).instructions.getFirst());
    }
}

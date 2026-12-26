package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A handler with a branch, so with a stack map frame, made static must still be a class that reads and verifies. */
class MakeStaticFramesTest {
    private static byte[] mixinLike() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "org/kylebeep/legacyconnector/loader/transform/mixin1201/Handler$made", null, "java/lang/Object", null);
        // static int h(Object) after the change: if (o == null) return 0; else { int n = 1; if (n > 0) return n; return 2; }
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "h", "(Ljava/lang/Object;)I", null, null);
        m.visitCode();
        Label filled = new Label(), two = new Label();
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitJumpInsn(Opcodes.IFNONNULL, filled);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitInsn(Opcodes.IRETURN);
        m.visitLabel(filled);
        m.visitFrame(Opcodes.F_FULL, 2, new Object[] {"org/kylebeep/legacyconnector/loader/transform/mixin1201/Handler$made", "java/lang/Object"}, 0, new Object[0]);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitVarInsn(Opcodes.ISTORE, 2);
        m.visitVarInsn(Opcodes.ILOAD, 2);
        m.visitJumpInsn(Opcodes.IFLE, two);
        m.visitVarInsn(Opcodes.ILOAD, 2);
        m.visitInsn(Opcodes.IRETURN);
        m.visitLabel(two);
        m.visitFrame(Opcodes.F_APPEND, 1, new Object[] {Opcodes.INTEGER}, 0, null);
        m.visitInsn(Opcodes.ICONST_2);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, ClassReader.EXPAND_FRAMES})
    void theMadeStaticHandlerReadsAndRuns(int flags) throws Throwable {
        ClassNode node = new ClassNode();
        new ClassReader(mixinLike()).accept(node, flags);
        MethodNode handler = node.methods.get(0);
        InjectionRepair.makeStatic(handler);
        // the translator writes such a class with its own frames (ClassWriter(0))
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        byte[] written = w.toByteArray();
        new ClassReader(written).accept(new ClassNode(), ClassReader.EXPAND_FRAMES);
        Class<?> made = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(null, written, 0, written.length);
            }
        }.define();
        var h = made.getDeclaredMethod("h", Object.class);
        h.setAccessible(true);
        assertEquals(0, h.invoke(null, (Object) null));
        assertEquals(1, h.invoke(null, "x"), "the verifier ran and accepted the frames");
    }

    /** A parameter turned into a helper call, in a handler with a frame: the later parameter moves down and the class still verifies. */
    @Test
    void aReplacedParameterKeepsTheFramesRight() throws Throwable {
        String name = "org/kylebeep/legacyconnector/loader/transform/mixin1201/Handler$replaced";
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "h", "(JLjava/lang/Object;)I", null, null);
        m.visitCode();
        Label filled = new Label();
        m.visitVarInsn(Opcodes.ALOAD, 2);
        m.visitJumpInsn(Opcodes.IFNONNULL, filled);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitInsn(Opcodes.IRETURN);
        m.visitLabel(filled);
        m.visitFrame(Opcodes.F_FULL, 2, new Object[] {Opcodes.LONG, "java/lang/Object"}, 0, new Object[0]);
        m.visitVarInsn(Opcodes.LLOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/Long", "signum", "(J)I", false);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(w.toByteArray()).accept(node, 0);
        MethodNode handler = node.methods.get(0);
        org.junit.jupiter.api.Assertions.assertTrue(TargetRemap.replaceParameter(handler, 0, "java/lang/System.nanoTime"));
        assertEquals("(Ljava/lang/Object;)I", handler.desc);
        ClassWriter out = new ClassWriter(0);
        node.accept(out);
        byte[] written = out.toByteArray();
        new ClassReader(written).accept(new ClassNode(), ClassReader.EXPAND_FRAMES);
        Class<?> made = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass(null, written, 0, written.length);
            }
        }.define();
        var h = made.getDeclaredMethod("h", Object.class);
        h.setAccessible(true);
        assertEquals(0, h.invoke(null, (Object) null));
        org.junit.jupiter.api.Assertions.assertNotNull(h.invoke(null, "x"));
    }
}

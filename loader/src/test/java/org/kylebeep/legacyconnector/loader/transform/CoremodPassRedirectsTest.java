package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Coremod-pass code gets the reflective module-reader fix and agent transformer scoping; a ByteBuddy agent installer is left alone. */
class CoremodPassRedirectsTest {
    private static byte[] caller(String name) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run",
                "(Ljava/lang/reflect/Method;Ljava/lang/Object;Ljava/lang/instrument/Instrumentation;Ljava/lang/instrument/ClassFileTransformer;)V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitInsn(Opcodes.ICONST_0);
        mv.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object");
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/reflect/Method", "invoke", "(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;", false);
        mv.visitInsn(Opcodes.POP);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        mv.visitVarInsn(Opcodes.ALOAD, 3);
        mv.visitInsn(Opcodes.ICONST_1);
        mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/lang/instrument/Instrumentation", "addTransformer", "(Ljava/lang/instrument/ClassFileTransformer;Z)V", true);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static List<String> calls(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        List<String> out = new ArrayList<>();
        for (var insn : node.methods.get(0).instructions) {
            if (insn instanceof MethodInsnNode call) out.add(call.getOpcode() + " " + call.owner + "." + call.name + call.desc);
        }
        return out;
    }

    @Test
    void reflectionAndAgentCallsAreRedirected() {
        assertEquals(List.of(
                Opcodes.INVOKESTATIC + " org/kylebeep/legacyconnector/compat/jdk/ModuleReaders.invoke(Ljava/lang/reflect/Method;Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;",
                Opcodes.INVOKESTATIC + " org/kylebeep/legacyconnector/compat/jdk/InstrumentationCompat.addTransformer(Ljava/lang/instrument/Instrumentation;Ljava/lang/instrument/ClassFileTransformer;Z)V"),
                calls(LegacyCoreModTransformers.coremodPassRedirects(caller("io/github/classgraph/Scanner"))));
    }

    private static byte[] scanner(String name) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Lio/github/classgraph/ClassGraph;)V", null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "io/github/classgraph/ClassGraph", "scan", "()Lio/github/classgraph/ScanResult;", false);
        mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "io/github/classgraph/ScanResult", "close", "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    @Test
    void classPathScansAreSharedInBothPasses() {
        List<String> shared = List.of(
                Opcodes.INVOKESTATIC + " org/kylebeep/legacyconnector/compat/jdk/ClassScans.scan(Ljava/lang/Object;)Ljava/lang/Object;",
                Opcodes.INVOKESTATIC + " org/kylebeep/legacyconnector/compat/jdk/ClassScans.close(Ljava/lang/Object;)V");
        assertEquals(shared, calls(LegacyCoreModTransformers.coremodPassRedirects(scanner("example/Plugins"))));
        ClassNode node = new ClassNode();
        new ClassReader(scanner("example/Plugins")).accept(node, 0);
        assertEquals(2, JavaCompatRedirects.apply(node));
        ClassWriter cw = new ClassWriter(0);
        node.accept(cw);
        assertEquals(shared, calls(cw.toByteArray()));
        byte[] library = scanner("io/github/classgraph/ScanResult");
        assertEquals(calls(library), calls(LegacyCoreModTransformers.coremodPassRedirects(library)), "the library itself");
    }

    @Test
    void theMethodsOfAClassAreListedInOneOrder() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "example/ProxyWriter", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(Ljava/lang/Class;)V", null, null);
        mv.visitCode();
        for (String name : List.of("getDeclaredMethods", "getMethods")) {
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Class", name, "()[Ljava/lang/reflect/Method;", false);
            mv.visitInsn(Opcodes.POP);
        }
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        assertEquals(List.of(
                Opcodes.INVOKESTATIC + " org/kylebeep/legacyconnector/compat/jdk/MethodOrder.getDeclaredMethods(Ljava/lang/Class;)[Ljava/lang/reflect/Method;",
                Opcodes.INVOKESTATIC + " org/kylebeep/legacyconnector/compat/jdk/MethodOrder.getMethods(Ljava/lang/Class;)[Ljava/lang/reflect/Method;"),
                calls(LegacyCoreModTransformers.coremodPassRedirects(cw.toByteArray())));
    }

    @Test
    void theAgentInstallerIsLeftAlone() {
        byte[] installer = caller("shaded/net/bytebuddy/agent/Installer");
        assertEquals(calls(installer), calls(LegacyCoreModTransformers.coremodPassRedirects(installer)));
    }
}

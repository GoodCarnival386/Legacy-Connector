package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Forge's value comparison of fluid stacks: which calls of a mod's class go to the layer's. */
class FluidEquality1201Test implements Opcodes {
    private static final String S = "L" + FluidEquality1201.STACK + ";";
    private static final String RECORDS = "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/TypeDescriptor;Ljava/lang/Class;"
            + "Ljava/lang/String;[Ljava/lang/invoke/MethodHandle;)Ljava/lang/Object;";

    private static ClassNode mod(String fieldDesc) {
        ClassNode n = new ClassNode();
        n.visit(V17, ACC_PUBLIC, "some/mod/Tank", null, "java/lang/Object", null);
        n.visitField(0, "stack", fieldDesc, null, null);
        return n;
    }

    private static MethodNode method(ClassNode n, String desc) {
        MethodNode m = new MethodNode(ACC_STATIC, "test", desc, null, null);
        n.methods.add(m);
        return m;
    }

    private static List<String> calls(ClassNode n) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode in : n.methods.get(0).instructions) {
            if (in instanceof MethodInsnNode c) out.add(c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name);
            if (in instanceof InvokeDynamicInsnNode d) out.add(d.bsm.getOwner().substring(d.bsm.getOwner().lastIndexOf('/') + 1) + "." + d.name);
        }
        return out;
    }

    private static void compare(MethodNode m) {
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKESTATIC, "java/util/Objects", "equals", "(Ljava/lang/Object;Ljava/lang/Object;)Z", false);
        m.visitInsn(POP);
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Object", "hashCode", "()I", false);
        m.visitInsn(IRETURN);
        m.maxLocals = 2;
        m.maxStack = 2;
    }

    @Test
    void comparisonsGoToTheLayer() {
        ClassNode n = mod(S);
        compare(method(n, "(" + S + S + ")I"));
        assertEquals(2, FluidEquality1201.apply(n));
        assertEquals(List.of("FluidEquality.objectsEqual", "FluidEquality.hash"), calls(n));
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
    }

    @Test
    void aClassWithoutFluidStacksStays() {
        ClassNode n = mod("Ljava/lang/String;");
        compare(method(n, "(Ljava/lang/Object;Ljava/lang/Object;)I"));
        assertEquals(0, FluidEquality1201.apply(n));
        assertEquals(List.of("Objects.equals", "Object.hashCode"), calls(n));
    }

    /** Mekanism's tank models: {@code Map<FluidStack, ...>.computeIfAbsent(stack, make)}; the same call with another key stays. */
    @Test
    void aMapIsAskedForTheKeyItHolds() {
        ClassNode n = mod(S);
        MethodNode m = method(n, "(Ljava/util/Map;" + S + "Ljava/util/function/Function;Ljava/lang/String;)V");
        for (int key : new int[] {1, 3}) {
            m.visitVarInsn(ALOAD, 0);
            m.visitVarInsn(ALOAD, key);
            m.visitVarInsn(ALOAD, 2);
            m.visitMethodInsn(INVOKEINTERFACE, "java/util/Map", "computeIfAbsent", "(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;", true);
            m.visitInsn(POP);
        }
        m.visitInsn(RETURN);
        m.maxLocals = 4;
        m.maxStack = 3;
        assertEquals(1, FluidEquality1201.apply(n));
        assertEquals(List.of("FluidEquality.keyIn", "Map.computeIfAbsent", "Map.computeIfAbsent"), calls(n));
        assertEquals(5, m.maxLocals);
        n.accept(new ClassWriter(ClassWriter.COMPUTE_MAXS));
    }

    @Test
    void aRecordsGeneratedEqualsAndHashCode() {
        for (String name : new String[] {"equals", "hashCode", "toString"}) {
            ClassNode n = mod(S);
            MethodNode m = method(n, "()V");
            m.visitInvokeDynamicInsn(name, "()V", new Handle(H_INVOKESTATIC, "java/lang/runtime/ObjectMethods", "bootstrap", RECORDS, false),
                    org.objectweb.asm.Type.getObjectType("some/mod/Tank"), "stack", new Handle(H_GETFIELD, "some/mod/Tank", "stack", S, false));
            m.visitInsn(RETURN);
            boolean text = name.equals("toString");
            assertEquals(text ? 0 : 1, FluidEquality1201.apply(n));
            assertEquals(List.of((text ? "ObjectMethods." : "FluidEquality.") + name), calls(n));
        }
    }
}

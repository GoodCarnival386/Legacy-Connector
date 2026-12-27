package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

class RemovedAccessorCallsTest {
    private static final String ACCESSOR = "test/GoneAccessor";

    /** A static method of the caller that only calls the accessor method with its own parameters and returns what it returns. */
    private static MethodNode caller(String name, String desc, boolean staticCall) {
        String mine = staticCall ? desc : "(Ljava/lang/Object;" + desc.substring(1);
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name, mine, null, null);
        int local = 0;
        for (Type t : Type.getArgumentTypes(mine)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), local));
            local += t.getSize();
        }
        m.instructions.add(new MethodInsnNode(staticCall ? Opcodes.INVOKESTATIC : Opcodes.INVOKEINTERFACE, ACCESSOR, name, desc, true));
        m.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        m.maxStack = 4;
        m.maxLocals = 4;
        return m;
    }

    @Test
    void callsOfRemovedAccessorsAnswerNothing() throws Exception {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/RemovedCaller", null, "java/lang/Object", null);
        node.methods.add(caller("isCancelShift", "()Z", false));
        node.methods.add(caller("setRegisteredStates", "(Ljava/util/Set;)V", true));
        node.methods.add(caller("getStates", "()Ljava/util/Map;", true));
        node.methods.add(caller("getCount", "()J", false));
        node.methods.add(caller("getSizes", "()[I", false));
        node.methods.add(caller("getNames", "()[Ljava/lang/String;", false));
        node.methods.add(caller("create", "()Ljava/lang/Object;", true));
        Set<String> removed = Set.of(ACCESSOR + ".isCancelShift()Z", ACCESSOR + ".setRegisteredStates(Ljava/util/Set;)V", ACCESSOR + ".getStates()Ljava/util/Map;",
                ACCESSOR + ".getCount()J", ACCESSOR + ".getSizes()[I", ACCESSOR + ".getNames()[Ljava/lang/String;", ACCESSOR + ".create()Ljava/lang/Object;");
        List<String> notes = new ArrayList<>();
        assertEquals(7, DroppedAccessors1201.redirectRemoved(List.of(node), removed, notes));
        assertEquals(1, notes.size());

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        Class<?> made = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass("test.RemovedCaller", bytes, 0, bytes.length);
            }
        }.define();
        assertFalse((boolean) call(made, "isCancelShift", new Object[] {new Object()}));
        call(made, "setRegisteredStates", new Object[] {Set.of()});
        assertEquals(Map.of(), call(made, "getStates", new Object[0]));
        assertEquals(0L, call(made, "getCount", new Object[] {new Object()}));
        assertEquals(0, ((int[]) call(made, "getSizes", new Object[] {new Object()})).length);
        assertEquals(0, ((String[]) call(made, "getNames", new Object[] {new Object()})).length);
        assertNull(call(made, "create", new Object[0]));
    }

    private static Object call(Class<?> c, String name, Object[] args) throws Exception {
        for (Method m : c.getMethods()) if (m.getName().equals(name)) return m.invoke(null, args);
        throw new NoSuchMethodException(name);
    }
}

package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** {@link BuildingMarks}: a structure class says where its building begins and ends, whichever way the call ends. */
public class BuildingMarksTest implements Opcodes {
    private static final List<LegacyVersion> BOTH = List.of(LegacyVersion.V1_7_10, LegacyVersion.V1_12_2);
    /** What the marked class said. */
    public static final List<String> SAID = new ArrayList<>();

    /** Stands for the runtime's class. */
    public static final class Runtime {
        public static void enter(Object o) {
            SAID.add("enter");
        }

        public static void exit(Object o) {
            SAID.add("exit");
        }
    }

    /** Stands for the shim's world. */
    public static final class World {}

    /** Stands for the shim's world generator. */
    public static class Generator {}

    @BeforeEach
    void quiet() {
        SAID.clear();
    }

    private static String world(LegacyVersion v) {
        return "L" + v.linkPrefix() + "net/minecraft/world/World;";
    }

    private static String api(LegacyVersion v, String name) {
        return v.linkPrefix() + "net/minecraft/world/gen/" + name;
    }

    private static Hierarchy hierarchy(LegacyVersion v) {
        Map<String, ClassInfo> shim = new HashMap<>();
        String object = "java/lang/Object", generator = api(v, "feature/WorldGenerator"), component = api(v, "structure/StructureComponent");
        shim.put(object, new ClassInfo(object, null, List.of(), ACC_PUBLIC));
        shim.put(generator, new ClassInfo(generator, object, List.of(), ACC_PUBLIC));
        shim.put(api(v, "feature/WorldGenAbstractTree"), new ClassInfo(api(v, "feature/WorldGenAbstractTree"), generator, List.of(), ACC_PUBLIC));
        shim.put(component, new ClassInfo(component, object, List.of(), ACC_PUBLIC));
        shim.put(api(v, "structure/Well"), new ClassInfo(api(v, "structure/Well"), component, List.of(), ACC_PUBLIC));
        shim.put("mod/Base", new ClassInfo("mod/Base", generator, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), v);
    }

    /** {@code boolean build(World, Random, int n) { while (n > 10) n--; if (n == 0) throw new IllegalStateException(); if (n == 1) return false; return true; }} */
    private static ClassNode tower(LegacyVersion v, String parent) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Tower";
        n.superName = parent;
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, parent, "<init>", "()V", false);
        init.visitInsn(RETURN);
        init.visitMaxs(1, 1);
        n.methods.add(init);
        n.methods.add(build(ACC_PUBLIC, "build", "(" + world(v) + "Ljava/util/Random;I)Z"));
        return n;
    }

    private static MethodNode build(int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        Label start = new Label(), low = new Label(), one = new Label(), yes = new Label();
        m.visitLabel(start);
        m.visitFrame(F_SAME, 0, null, 0, null);
        m.visitVarInsn(ILOAD, 3);
        m.visitIntInsn(BIPUSH, 10);
        m.visitJumpInsn(IF_ICMPLE, low);
        m.visitIincInsn(3, -1);
        m.visitJumpInsn(GOTO, start);
        m.visitLabel(low);
        m.visitFrame(F_SAME, 0, null, 0, null);
        m.visitVarInsn(ILOAD, 3);
        m.visitJumpInsn(IFNE, one);
        m.visitTypeInsn(NEW, "java/lang/IllegalStateException");
        m.visitInsn(DUP);
        m.visitMethodInsn(INVOKESPECIAL, "java/lang/IllegalStateException", "<init>", "()V", false);
        m.visitInsn(ATHROW);
        m.visitLabel(one);
        m.visitFrame(F_SAME, 0, null, 0, null);
        m.visitVarInsn(ILOAD, 3);
        m.visitInsn(ICONST_1);
        m.visitJumpInsn(IF_ICMPNE, yes);
        m.visitInsn(ICONST_0);
        m.visitInsn(IRETURN);
        m.visitLabel(yes);
        m.visitFrame(F_SAME, 0, null, 0, null);
        m.visitInsn(ICONST_1);
        m.visitInsn(IRETURN);
        m.visitMaxs(2, 4);
        return m;
    }

    private static int marked(ClassNode n, LegacyVersion v) {
        return BuildingMarks.apply(n, hierarchy(v), v);
    }

    private static int calls(MethodNode m) {
        int c = 0;
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) if (in instanceof MethodInsnNode i && i.owner.equals(BuildingMarks.RUNTIME)) c++;
        return c;
    }

    /** The class as the game loads it (its frames are checked by the machine), with this test's classes in the place of the runtime's. */
    private static Object loaded(ClassNode n, LegacyVersion v) throws Exception {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        Map<String, String> names = Map.of(BuildingMarks.RUNTIME, Type.getInternalName(Runtime.class), v.linkPrefix() + "net/minecraft/world/World", Type.getInternalName(World.class),
                api(v, "feature/WorldGenerator"), Type.getInternalName(Generator.class));
        n.accept(new ClassRemapper(w, new Remapper(ASM9) {
            @Override
            public String map(String name) {
                return names.getOrDefault(name, name);
            }
        }));
        byte[] bytes = w.toByteArray();
        return new ClassLoader(BuildingMarksTest.class.getClassLoader()) {
            Class<?> define() {
                return defineClass("mod.Tower", bytes, 0, bytes.length);
            }
        }.define().getConstructor().newInstance();
    }

    private static Object build(Object tower, int n) throws Exception {
        return tower.getClass().getMethod("build", World.class, Random.class, int.class).invoke(tower, new World(), new Random(), n);
    }

    @Test
    void theBuildingBeginsOnceAndEndsWhicheverWay() throws Exception {
        for (LegacyVersion v : BOTH) {
            ClassNode n = tower(v, api(v, "feature/WorldGenerator"));
            assertEquals(1, marked(n, v), v.id());
            Object tower = loaded(n, v);
            SAID.clear();
            assertEquals(true, build(tower, 14)); // goes round the loop at the start of the method
            assertEquals(List.of("enter", "exit"), SAID);
            SAID.clear();
            assertEquals(false, build(tower, 1));
            assertEquals(List.of("enter", "exit"), SAID);
            SAID.clear();
            var thrown = assertThrows(InvocationTargetException.class, () -> build(tower, 0));
            assertEquals(IllegalStateException.class, thrown.getCause().getClass(), "the mod's exception goes on");
            assertEquals(List.of("enter", "exit"), SAID);
        }
    }

    @Test
    void componentsAndClassesOfAModsOwnBaseAreMarked() {
        for (LegacyVersion v : BOTH) {
            assertEquals(1, marked(tower(v, api(v, "structure/StructureComponent")), v));
            assertEquals(1, marked(tower(v, api(v, "structure/Well")), v));
            assertEquals(1, marked(tower(v, "mod/Base"), v));
        }
    }

    @Test
    void treesAndOtherClassesAreNot() {
        for (LegacyVersion v : BOTH) {
            assertEquals(0, marked(tower(v, api(v, "feature/WorldGenAbstractTree")), v));
            assertEquals(0, marked(tower(v, "java/lang/Object"), v));
        }
        ClassNode modern = tower(LegacyVersion.V1_7_10, api(LegacyVersion.V1_7_10, "feature/WorldGenerator"));
        assertEquals(0, marked(modern, LegacyVersion.V1_20_1));
    }

    /** Helpers that set one block get no random; private and static ones are called by a building that has begun. */
    @Test
    void onlyMethodsThatMayBuildAreMarked() {
        LegacyVersion v = LegacyVersion.V1_7_10;
        ClassNode n = tower(v, "mod/Base");
        n.methods.add(build(ACC_PRIVATE, "room", "(" + world(v) + "Ljava/util/Random;I)Z"));
        n.methods.add(build(ACC_STATIC, "chest", "(" + world(v) + "Ljava/util/Random;I)Z"));
        n.methods.add(build(ACC_PUBLIC, "set", "(" + world(v) + "III)Z"));
        n.methods.add(new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "shape", "(" + world(v) + "Ljava/util/Random;I)Z", null, null));
        assertEquals(1, marked(n, v));
        for (MethodNode m : n.methods) assertEquals(m.name.equals("build") ? 4 : 0, calls(m), m.name);
    }
}

package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** What the linker makes of {@code Block.lightOpacity[id] = 0} and its sisters in a 1.4.7 to 1.6.4 mod: the read names the version, the store tells the block. */
class NumberTablesTest implements Opcodes {
    private static final String BLOCK = "legacyconnector/v1_7_10/net/minecraft/block/Block";
    private static final String FACADE = "legacyconnector/v1_6_4/facade/net/minecraft/block/Block";
    private static final String STORE = "mcc$store(Ljava/lang/Object;II)V", OWN_STORE = "mcc$store(Ljava/lang/Object;IIL" + BLOCK + ";)V";

    private static ClassInfo cls(String name, String sup, String... methods) {
        ClassInfo c = new ClassInfo(name, sup, List.of(), ACC_PUBLIC);
        for (String m : methods) c.methods.put(m, m.startsWith("<init>") ? ACC_PUBLIC : ACC_PUBLIC | ACC_STATIC);
        return c;
    }

    private static MethodNode link(LegacyVersion version, String superName, String name, String desc, Consumer<MethodNode> body) {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (ClassInfo c : List.of(cls("java/lang/Object", null, "<init>()V"), cls(BLOCK, "java/lang/Object", "<init>()V"),
                cls(FACADE, "java/lang/Object", "mcc$get$lightOpacity()[I", "mcc$table$lightOpacity(Ljava/lang/String;)[I", "mcc$get$canBlockGrass()[Z",
                        "mcc$table$canBlockGrass(Ljava/lang/String;)[Z", "mcc$get$blockFlammability()[I", "mcc$get$blocksList()[L" + BLOCK + ";", "mcc$table$blocksList(Ljava/lang/String;)[L" + BLOCK + ";", STORE, OWN_STORE))) shim.put(c.name, c);
        Hierarchy h = new Hierarchy(new ShimIndex(shim), null, Map.of(), version);
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Sample";
        n.superName = superName;
        MethodNode m = new MethodNode(name.equals("<init>") ? ACC_PUBLIC : ACC_PUBLIC | ACC_STATIC, name, desc, null, null);
        n.methods.add(m);
        body.accept(m);
        m.visitInsn(RETURN);
        h.addLocal(ClassInfo.of(n));
        ShimLinker.apply(n, h, new LinkReport(), new SynthDemand());
        return m;
    }

    /** Calls, constants and array stores in order. */
    private static List<String> steps(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode c) out.add(c.name + c.desc);
            else if (i instanceof LdcInsnNode l) out.add(String.valueOf(l.cst));
            else if (i.getOpcode() == IASTORE || i.getOpcode() == BASTORE) out.add("store");
        }
        return out;
    }

    private static void write(MethodNode m, String field, String desc) {
        m.visitFieldInsn(GETSTATIC, BLOCK, field, desc);
        m.visitVarInsn(ILOAD, 1);
        m.visitInsn(ICONST_0);
        m.visitInsn(desc.equals("[I") ? IASTORE : BASTORE);
    }

    @Test
    void theReadNamesTheVersionAndTheStoreIsACall() {
        for (LegacyVersion v : List.of(LegacyVersion.V1_4_7, LegacyVersion.V1_5_2, LegacyVersion.V1_6_4)) {
            MethodNode m = link(v, "java/lang/Object", "f", "(II)V", c -> {
                write(c, "lightOpacity", "[I");
                write(c, "canBlockGrass", "[Z");
            });
            assertEquals(List.of(v.id(), "mcc$table$lightOpacity(Ljava/lang/String;)[I", STORE, v.id(), "mcc$table$canBlockGrass(Ljava/lang/String;)[Z", STORE), steps(m));
        }
    }

    /** The list of the blocks is asked with the version as well; an int array beside it is the mod's own and keeps its store. */
    @Test
    void theBlockListNamesTheVersionAndLeavesStoresAlone() {
        MethodNode m = link(LegacyVersion.V1_4_7, "java/lang/Object", "f", "([II)V", c -> {
            c.visitFieldInsn(GETSTATIC, BLOCK, "blocksList", "[L" + BLOCK + ";");
            c.visitInsn(POP);
            c.visitVarInsn(ALOAD, 0);
            c.visitVarInsn(ILOAD, 1);
            c.visitInsn(ICONST_0);
            c.visitInsn(IASTORE);
        });
        assertEquals(List.of("1.4.7", "mcc$table$blocksList(Ljava/lang/String;)[L" + BLOCK + ";", "store"), steps(m));
    }

    @Test
    void aBlocksConstructorHandsOverTheBlockOnceItIsMade() {
        MethodNode m = link(LegacyVersion.V1_6_4, BLOCK, "<init>", "(I)V", c -> {
            // an array filled for super(...) and another object of the super class made there: the block is not to be touched yet
            c.visitFieldInsn(GETSTATIC, BLOCK, "lightOpacity", "[I");
            c.visitInsn(POP);
            c.visitInsn(ICONST_1);
            c.visitIntInsn(NEWARRAY, T_INT);
            c.visitInsn(ICONST_0);
            c.visitInsn(ICONST_5);
            c.visitInsn(IASTORE);
            c.visitTypeInsn(NEW, BLOCK);
            c.visitMethodInsn(INVOKESPECIAL, BLOCK, "<init>", "()V", false);
            write(c, "lightOpacity", "[I");
            c.visitVarInsn(ALOAD, 0);
            c.visitMethodInsn(INVOKESPECIAL, BLOCK, "<init>", "()V", false);
            write(c, "lightOpacity", "[I");
        });
        String table = "mcc$table$lightOpacity(Ljava/lang/String;)[I";
        assertEquals(List.of("1.6.4", table, STORE, "<init>()V", "1.6.4", table, STORE, "<init>()V", "1.6.4", table, OWN_STORE), steps(m));
    }

    @Test
    void otherMethodsAndOtherTablesKeepTheirInstructions() {
        MethodNode plain = link(LegacyVersion.V1_6_4, "java/lang/Object", "f", "([II)V", c -> {
            c.visitVarInsn(ALOAD, 0);
            c.visitVarInsn(ILOAD, 1);
            c.visitInsn(ICONST_0);
            c.visitInsn(IASTORE);
        });
        assertEquals(List.of("store"), steps(plain));
        MethodNode fire = link(LegacyVersion.V1_6_4, "java/lang/Object", "f", "(II)V", c -> write(c, "blockFlammability", "[I"));
        assertEquals(List.of("mcc$get$blockFlammability()[I", "store"), steps(fire));
    }
}

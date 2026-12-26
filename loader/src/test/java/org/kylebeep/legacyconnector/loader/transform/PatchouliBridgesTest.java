package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** What mods of 1.14.4 to 1.19.2 implement and call of Patchouli's API has the shape of the 1.21.1 build after the chain of their version. */
class PatchouliBridgesTest implements Opcodes {
    private static final String API = "vazkii/patchouli/api/";
    private static final String V = "L" + API + "IVariable;", S = "Ljava/lang/String;", LEVEL = "Lnet/minecraft/world/level/Level;";
    private static final String CONTEXT = "L" + API + "IComponentRenderContext;", POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";
    private static final String GRAPHICS = "Lnet/minecraft/client/gui/GuiGraphics;", STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";

    private static ClassNode type(String iface, String... methods) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "test/Mine";
        n.superName = "java/lang/Object";
        if (iface != null) n.interfaces.add(API + iface);
        for (int i = 0; i < methods.length; i += 2) {
            MethodNode m = new MethodNode(ACC_PUBLIC, methods[i], methods[i + 1], null, null);
            Type ret = Type.getReturnType(m.desc);
            if (ret.getSort() != Type.VOID) m.instructions.add(new InsnNode(ACONST_NULL));
            m.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
            n.methods.add(m);
        }
        return n;
    }

    private static Set<String> migrated(String version, ClassNode n) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(version));
        Set<String> all = new HashSet<>();
        for (MethodNode m : n.methods) all.add(m.name + m.desc);
        return all;
    }

    private static void has(Set<String> methods, String wanted, String version) {
        assertTrue(methods.contains(wanted), version + " lacks " + wanted + ": " + methods);
    }

    @Test
    void aProcessorGetsTheLevel() {
        for (String version : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2"}) {
            Set<String> m = migrated(version, type("IComponentProcessor", "setup", "(L" + API + "IVariableProvider;)V", "process", "(" + S + ")" + V));
            has(m, "setup(" + LEVEL + "L" + API + "IVariableProvider;)V", version);
            has(m, "process(" + LEVEL + S + ")" + V, version);
        }
    }

    @Test
    void aProcessorOfStringsAnswersVariables() {
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            Set<String> m = migrated(version, type("IComponentProcessor", "setup", "(L" + API + "IVariableProvider;)V", "process", "(" + S + ")" + S));
            has(m, "setup(" + LEVEL + "L" + API + "IVariableProvider;)V", version);
            has(m, "process(" + LEVEL + S + ")" + V, version);
        }
    }

    @Test
    void aComponentDrawsWithTheGraphicsObject() {
        String now = "render(" + GRAPHICS + CONTEXT + "FII)V";
        for (String version : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2"})
            has(migrated(version, type("ICustomComponent", "render", "(" + POSE + CONTEXT + "FII)V")), now, version);
        for (String version : new String[] {"1.14.4", "1.15.2"}) {
            Set<String> m = migrated(version, type("ICustomComponent", "render", "(" + CONTEXT + "FII)V"));
            has(m, now, version);
            // the super interface of ICustomComponent, which the hierarchy reads from the installed Patchouli
            m = migrated(version, type("IVariablesAvailableCallback", "onVariablesAvailable", "(Ljava/util/function/Function;)V"));
            has(m, "onVariablesAvailable(Ljava/util/function/UnaryOperator;Lnet/minecraft/core/HolderLookup$Provider;)V", version);
        }
    }

    @Test
    void aMatcherOfItsOwn() {
        Set<String> m = migrated("1.16.5", type("IStateMatcher", "getDisplayedState", "(I)" + STATE, "getStatePredicate",
                "()Lnet/neoforged/neoforge/common/util/TriPredicate;"));
        has(m, "getDisplayedState(J)" + STATE, "1.16.5");
        has(m, "getStatePredicate()L" + API + "TriPredicate;", "1.16.5");
        has(migrated("1.17.1", type("IStateMatcher", "getDisplayedState", "(I)" + STATE)), "getDisplayedState(J)" + STATE, "1.17.1");
    }

    private static String call(String version, AbstractInsnNode insn) {
        ClassNode n = type(null);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "call", "()V", null, null);
        boolean field = insn instanceof FieldInsnNode;
        if (!field) {
            if (insn.getOpcode() != INVOKESTATIC) m.instructions.add(new InsnNode(ACONST_NULL));
            for (Type t : Type.getArgumentTypes(((MethodInsnNode) insn).desc)) m.instructions.add(new InsnNode(t.getSort() == Type.INT ? ICONST_0 : ACONST_NULL));
        }
        m.instructions.add(insn);
        if (field || !((MethodInsnNode) insn).desc.endsWith("V")) m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        migrated(version, n);
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) return c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name;
        return null;
    }

    private static MethodInsnNode api(String owner, String name, String desc) {
        return new MethodInsnNode(INVOKEINTERFACE, API + owner, name, desc, true);
    }

    @Test
    void whatModsCallGoesThroughTheLayer() {
        assertEquals("Patchouli1192.renderItemStack", call("1.19.2", api("IComponentRenderContext", "renderItemStack", "(" + POSE + "IIII" + STACK + ")V")));
        assertEquals("Patchouli1192.api", call("1.16.5", new FieldInsnNode(GETSTATIC, API + "PatchouliAPI", "instance", "L" + API + "PatchouliAPI$IPatchouliAPI;")));
        assertEquals("Patchouli1192.api", call("1.15.2", new FieldInsnNode(GETSTATIC, API + "PatchouliAPI", "instance", "L" + API + "PatchouliAPI$IPatchouliAPI;")));
        assertEquals("Patchouli1152.get", call("1.15.2", api("IVariableProvider", "get", "(" + S + ")Ljava/lang/Object;")));
        assertEquals("Patchouli1152.serializeItemStack", call("1.14.4", api("PatchouliAPI$IPatchouliAPI", "serializeItemStack", "(" + STACK + ")" + S)));
        String book = "Lvazkii/patchouli/common/book/Book;";
        MethodInsnNode draw = new MethodInsnNode(INVOKESTATIC, "vazkii/patchouli/client/book/gui/GuiBook", "drawFromTexture", "(" + POSE + book + "IIIIII)V", false);
        assertEquals("Gui1192.graphics", call("1.19.2", draw));
        assertEquals("(" + GRAPHICS + book + "IIIIII)V", draw.desc);
        String multiblock = "L" + API + "IMultiblock;";
        assertEquals("IMultiblock.setId", call("1.14.4", api("IMultiblock", "setResourceLocation", "(Lnet/minecraft/resources/ResourceLocation;)" + multiblock)));
        assertEquals("PatchouliCompat.get", call("1.19.2", api("IVariableProvider", "get", "(" + S + ")" + V)));
    }
}

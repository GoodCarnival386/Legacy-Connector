package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The rows that give a JEI 5 to 9 recipe category and plugin what JEI 19 asks for ({@code forward/1.18.2/lib-*.tsv}). */
class Jei7RowsTest {
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_18_2/jei7/";
    private static final String CATEGORY = "mezz/jei/api/recipe/category/IRecipeCategory";
    private static final String RL = "Lnet/minecraft/resources/ResourceLocation;";
    private static final String POSE = "Lcom/mojang/blaze3d/vertex/PoseStack;";

    private static MethodNode method(ClassNode node, int access, String name, String desc) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        m.maxStack = 8;
        m.maxLocals = 8;
        node.methods.add(m);
        return m;
    }

    private static void migrate(ClassNode node) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.loadChain(ForwardStage.chainFrom("1.18.2")));
    }

    @Test
    void anOldRecipeCategoryAnswersTheNewMethods() {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Category";
        node.superName = "java/lang/Object";
        node.interfaces.add(CATEGORY);
        for (String[] m : new String[][] {{"getUid", "()" + RL}, {"getTitle", "()Ljava/lang/String;"}}) {
            MethodNode old = method(node, Opcodes.ACC_PUBLIC, m[0], m[1]);
            old.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
            old.instructions.add(new InsnNode(Opcodes.ARETURN));
        }
        method(node, Opcodes.ACC_PUBLIC, "draw", "(Ljava/lang/Object;" + POSE + "DD)V").instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(node);
        assertTrue(node.interfaces.contains(HELPER + "Jei7Category"), node.interfaces.toString());
        List<String> methods = node.methods.stream().map(m -> m.name + m.desc).toList();
        assertTrue(methods.contains("getTitle()Lnet/minecraft/network/chat/Component;"), methods.toString());
        assertTrue(methods.contains("draw(Ljava/lang/Object;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;Lnet/minecraft/client/gui/GuiGraphics;DD)V"),
                methods.toString());
    }

    @Test
    void registrationByCategoryIdReachesTheHelper() {
        String registration = "mezz/jei/api/registration/IRecipeRegistration";
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Plugin";
        node.superName = "java/lang/Object";
        MethodNode m = method(node, Opcodes.ACC_STATIC, "register", "(L" + registration + ";Ljava/util/Collection;" + RL + ")V");
        for (int i = 0; i < 3; i++) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, registration, "addRecipes", "(Ljava/util/Collection;" + RL + ")V", true));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(node);
        MethodInsnNode call = Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .findFirst().orElseThrow();
        assertEquals(HELPER + "Jei7.addRecipes", call.owner + "." + call.name);
        assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
    }

    @Test
    void aSubtypeInterpreterIsRegisteredThroughTheHelper() {
        String registration = "mezz/jei/api/registration/ISubtypeRegistration";
        String desc = "(Lnet/minecraft/world/item/Item;L" + HELPER + "SubtypeInterpreter7;)V";
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Plugin";
        node.superName = "java/lang/Object";
        MethodNode m = method(node, Opcodes.ACC_STATIC, "register", "(L" + registration + ";Lnet/minecraft/world/item/Item;L" + HELPER + "SubtypeInterpreter7;)V");
        for (int i = 0; i < 3; i++) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, registration, "registerSubtypeInterpreter", desc, true));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        migrate(node);
        MethodInsnNode call = Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i)
                .findFirst().orElseThrow();
        assertEquals(HELPER + "Jei7.registerSubtypeInterpreter", call.owner + "." + call.name);
    }
}

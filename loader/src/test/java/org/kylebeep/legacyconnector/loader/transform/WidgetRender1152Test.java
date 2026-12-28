package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A widget of a 1.13 to 1.15 mod that draws in {@code render(int, int, float)} itself (a book's page arrows) keeps its own drawing. */
class WidgetRender1152Test implements Opcodes {
    private static final String BUTTON = "net/minecraft/client/gui/components/Button";
    private static final String LIST = "net/minecraft/client/gui/components/ObjectSelectionList";
    private static final String OLD = "(IIF)V";
    private static final String NEW = "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V";

    private static ClassNode cls(String name, String sup) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = sup;
        return n;
    }

    private static MethodNode drawing(ClassNode n, String name, String superOwner) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, OLD, null, null);
        if (superOwner != null) {
            m.instructions.add(new VarInsnNode(ALOAD, 0));
            m.instructions.add(new VarInsnNode(ILOAD, 1));
            m.instructions.add(new VarInsnNode(ILOAD, 2));
            m.instructions.add(new VarInsnNode(FLOAD, 3));
            m.instructions.add(new MethodInsnNode(INVOKESPECIAL, superOwner, name, OLD, false));
        }
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 4;
        m.maxLocals = 4;
        n.methods.add(m);
        return m;
    }

    private static void apply(String version, ClassNode... classes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode c : classes) h.add(c);
        Mc1201Tables t = Mc1201Tables.loadChain(ForwardStage.chainFrom(version));
        for (ClassNode c : classes) Mc1201Migration.apply(c, h, t);
    }

    private static MethodNode declared(ClassNode n, String name, String desc) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(desc)).findFirst().orElse(null);
    }

    private static MethodInsnNode call(MethodNode m, String owner, String name) {
        for (AbstractInsnNode in : m.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(owner) && c.name.equals(name)) return c;
        }
        return null;
    }

    /** Follows the calls the class makes on itself from {@code from}: does the game's drawing hook reach the mod's own body? */
    private static boolean reaches(ClassNode n, MethodNode from, MethodNode body, int depth) {
        if (from == body) return true;
        if (from == null || depth == 0) return false;
        for (AbstractInsnNode in : from.instructions) {
            if (in instanceof MethodInsnNode c && c.getOpcode() == INVOKEVIRTUAL && c.owner.equals(n.name)
                    && reaches(n, declared(n, c.name, c.desc), body, depth - 1)) return true;
        }
        return false;
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.13.2", "1.14.4", "1.15.2"})
    void aButtonsOwnRenderIsWhatTheGameDraws(String version) {
        ClassNode arrow = cls("test/Arrow", BUTTON);
        MethodNode body = drawing(arrow, "render", null);
        apply(version, arrow);
        assertNull(declared(arrow, "render", NEW), "the game's render is final");
        assertTrue(reaches(arrow, declared(arrow, "renderWidget", NEW), body, 5), "renderWidget runs the mod's render");
        assertTrue(reaches(arrow, declared(arrow, "render", OLD), body, 5), "other classes can still call render(int, int, float)");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.13.2", "1.14.4", "1.15.2"})
    void itsSuperRenderIsTheGamesDrawing(String version) {
        ClassNode button = cls("test/Framed", BUTTON);
        MethodNode body = drawing(button, "render", BUTTON);
        apply(version, button);
        assertTrue(reaches(button, declared(button, "renderWidget", NEW), body, 5));
        MethodInsnNode sup = call(body, BUTTON, "renderWidget");
        assertNotNull(sup, "the final render would call this very method again");
        assertEquals(INVOKESPECIAL, sup.getOpcode());
        assertEquals(NEW, sup.desc);
        assertNull(call(body, BUTTON, "render"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.14.4", "1.15.2"})
    void aWidgetWithBothMethodsKeepsBothBodies(String version) {
        ClassNode button = cls("test/Pair", BUTTON);
        MethodNode render = drawing(button, "render", BUTTON);
        MethodNode inner = drawing(button, "renderButton", null);
        apply(version, button);
        assertTrue(reaches(button, declared(button, "renderWidget", NEW), render, 5), "render comes first, as in the old game");
        assertTrue(reaches(button, render, inner, 2), "its super.render called renderButton");
        assertFalse(reaches(button, inner, render, 5), "and not the other way round");
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.14.4", "1.15.2"})
    void aSubclassOfAModsButtonCallsItsParentsDrawing(String version) {
        ClassNode parent = cls("test/Parent", BUTTON);
        MethodNode parentBody = drawing(parent, "render", null);
        ClassNode child = cls("test/Child", "test/Parent");
        MethodNode childBody = drawing(child, "render", "test/Parent");
        apply(version, parent, child);
        assertEquals(parentBody.name, childBody.name, "the child still overrides its parent");
        MethodInsnNode sup = null;
        for (AbstractInsnNode in : childBody.instructions) if (in instanceof MethodInsnNode c && c.getOpcode() == INVOKESPECIAL) sup = c;
        assertNotNull(sup);
        assertEquals("test/Parent." + parentBody.name + parentBody.desc, sup.owner + "." + sup.name + sup.desc, "the parent's body, not its bridge");
    }

    /** Lists became widgets later (1.20.3); a mod list that draws in render has the same final method above it. */
    @ParameterizedTest
    @ValueSource(strings = {"1.14.4", "1.15.2"})
    void aListsOwnRenderIsDrawnToo(String version) {
        ClassNode list = cls("test/List", LIST);
        MethodNode body = drawing(list, "render", LIST);
        apply(version, list);
        assertTrue(reaches(list, declared(list, "renderWidget", NEW), body, 5));
        assertNull(call(body, LIST, "render"));
    }
}

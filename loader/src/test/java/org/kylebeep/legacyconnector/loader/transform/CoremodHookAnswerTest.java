package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** What a method that returns a boolean returns because of the hook a transformer put first in it (ninth column of the hook list). */
class CoremodHookAnswerTest {
    private static final String OWNER = "net/minecraft/tileentity/TileEntityFurnace";
    private static final String ARG = "(Lnet/minecraft/item/ItemStack;)";

    /** isItemFuel as the game compiled it: {@code return getItemBurnTime(stack) > 0}, after what {@code patch} puts in front. */
    private static ClassNode isItemFuel(Consumer<MethodNode> patch) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, OWNER, null, "java/lang/Object", null);
        MethodNode m = (MethodNode) n.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "func_145954_b", ARG + "Z", null, null);
        patch.accept(m);
        Label no = new Label(), end = new Label();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, "func_145952_a", ARG + "I", false);
        m.visitJumpInsn(Opcodes.IFLE, no);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitJumpInsn(Opcodes.GOTO, end);
        m.visitLabel(no);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitLabel(end);
        m.visitInsn(Opcodes.IRETURN);
        return n;
    }

    /** {@code if (hook(stack) is <asked>) return <returned>}. */
    private static Consumer<MethodNode> when(boolean asked, boolean returned) {
        return m -> {
            Label on = new Label();
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", "fuel", ARG + "Z", false);
            m.visitJumpInsn(asked ? Opcodes.IFEQ : Opcodes.IFNE, on);
            m.visitInsn(returned ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
            m.visitInsn(Opcodes.IRETURN);
            m.visitLabel(on);
        };
    }

    private static CoremodHookDiscovery.Hook hook(Consumer<MethodNode> patch) {
        var hooks = CoremodHookDiscovery.hooks(isItemFuel(m -> {}), isItemFuel(patch));
        assertEquals(1, hooks.size(), hooks.toString());
        return hooks.getFirst();
    }

    @Test
    void everyPairIsTold() {
        for (boolean asked : new boolean[] {true, false}) for (boolean returned : new boolean[] {true, false}) {
            assertEquals(asked + "=" + returned, hook(when(asked, returned)).answer());
        }
    }

    @Test
    void theHooksOwnAnswer() {
        assertEquals("value", hook(m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", "fuel", ARG + "Z", false);
            m.visitInsn(Opcodes.IRETURN);
        }).answer());
    }

    @Test
    void aHookThatDoesNotEndTheMethod() {
        assertEquals("", hook(m -> {
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "mod/Hooks", "fuel", ARG + "Z", false);
            m.visitInsn(Opcodes.POP);
        }).answer());
    }

    /** The place the run time offers (CoremodSitesWorld.FURNACE_FUEL) has this key; the empty columns between are kept. */
    @Test
    void theLineOfTheList() {
        String site = OWNER + ".func_145954_b" + ARG + "Z#after:aload 0";
        assertEquals(site + "\tmod/Hooks\tfuel\t" + ARG + "Z\t\t\t\t\ttrue=true", CoremodHookScan.line(hook(when(true, true)), "", "1.7.10"));
        var plain = new CoremodHookDiscovery.Hook("a/B.c()V#head", "mod/Hooks", "x", "()V", java.util.List.of(), java.util.List.of());
        assertEquals("a/B.c()V#head\tmod/Hooks\tx\t()V\t", CoremodHookScan.line(plain, "", "1.7.10"));
        assertEquals("a/B.c()V#head\tmod/Hooks\tx\t()V\t\tB.f", CoremodHookScan.line(plain, "B.f", "1.7.10"));
        var moved = new CoremodHookDiscovery.Hook("a/B.c()V#head", "mod/Hooks", "x", "()V", java.util.List.of(), java.util.List.of(), "a/B.c()V#tail");
        assertEquals("a/B.c()V#head\tmod/Hooks\tx\t()V\t\t\ta/B.c()V#tail", CoremodHookScan.line(moved, "", "1.7.10"));
    }
}

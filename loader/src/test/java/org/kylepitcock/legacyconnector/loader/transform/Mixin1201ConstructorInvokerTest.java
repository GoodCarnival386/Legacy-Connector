package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** An enum mixin's constructor {@code @Invoker}: dropped with the mixin when 1.21.1 reshaped the constructor, kept when it exists. */
class Mixin1201ConstructorInvokerTest implements Opcodes {
    private static final String ICON = "net/minecraft/client/GuiMessageTag$Icon";

    private static ClassNode mixinWithCtorInvoker(String desc) {
        ClassNode n = new ClassNode();
        n.name = "mod/mixin/IconMixin";
        n.superName = "java/lang/Object";
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.methods = new ArrayList<>();
        MethodNode m = new MethodNode(ACC_STATIC, "create", desc, null, null);
        AnnotationNode inv = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Invoker;");
        inv.values = new ArrayList<>(List.of("value", "<init>"));
        m.visibleAnnotations = new ArrayList<>(List.of(inv));
        n.methods.add(m);
        return n;
    }

    @Test
    void reshapedEnumConstructorIsReported() {
        assertNotNull(McMembers1201.get(ICON), "the 1.21.1 member index must know the chat icon enum");
        // 1.20.1: name, ordinal, texture u/v/width/height; 1.21.1 takes a sprite instead
        ClassNode n = mixinWithCtorInvoker("(Ljava/lang/String;IIIII)L" + ICON + ";");
        assertEquals("<init>(Ljava/lang/String;IIIII)V", Mixin1201.missingConstructorInvoker(n, List.of(ICON)));
    }

    @Test
    void existingConstructorIsKept() {
        String present = McMembers1201.get(ICON).methods().stream().filter(k -> k.startsWith("<init>(")).findFirst().orElseThrow();
        String args = present.substring("<init>".length(), present.indexOf(')') + 1);
        assertNull(Mixin1201.missingConstructorInvoker(mixinWithCtorInvoker(args + "L" + ICON + ";"), List.of(ICON)));
    }
}

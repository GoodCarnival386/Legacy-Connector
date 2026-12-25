package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A shadow of an inner class's outer instance under a name of the mod's, with the compiler's name as alias: the alias is what 1.21.1 has. */
class ShadowAliases1201Test implements Opcodes {
    private static final String ENTRY = "net/minecraft/client/gui/screens/options/controls/KeyBindsList$KeyEntry";
    private static final String LIST = "Lnet/minecraft/client/gui/screens/options/controls/KeyBindsList;";

    @Test
    void aShadowTakesTheAliasTheTargetHas() {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        ClassNode entry = new ClassNode();
        entry.name = ENTRY;
        entry.superName = "java/lang/Object";
        entry.fields.add(new FieldNode(ACC_FINAL, "this$0", LIST, null, null));
        h.add(entry);
        ClassNode mixin = new ClassNode();
        mixin.name = "m/KeyEntryMixin";
        mixin.superName = "java/lang/Object";
        FieldNode outer = new FieldNode(ACC_PRIVATE, "outerThis", LIST, null, null);
        AnnotationNode shadow = new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;");
        shadow.values = new ArrayList<>(List.of("aliases", List.of("this$0", "field_2742")));
        outer.visibleAnnotations = new ArrayList<>(List.of(shadow));
        mixin.fields.add(outer);
        MethodNode m = new MethodNode(ACC_PRIVATE, "onRender", "()V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        FieldInsnNode read = new FieldInsnNode(GETFIELD, mixin.name, "outerThis", LIST);
        m.instructions.add(read);
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        mixin.methods.add(m);

        assertEquals(1, Mixin1201.resolveShadowAliases(mixin, List.of(ENTRY), h, new ArrayList<>()));
        assertEquals("this$0", outer.name);
        assertEquals("this$0", read.name);
        assertEquals(List.of(), shadow.values);
        assertEquals(0, Mixin1201.resolveShadowAliases(mixin, List.of(ENTRY), h, new ArrayList<>()));
    }
}

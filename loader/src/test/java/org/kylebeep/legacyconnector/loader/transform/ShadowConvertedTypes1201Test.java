package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A {@code @Shadow} method whose 1.21.1 counterpart takes the registry value's {@code Holder} (Alex's Caves' FrogMixin: {@code Frog.setVariant(FrogVariant)} is
 * {@code setVariant(Holder<FrogVariant>)}): the shadow takes the new descriptor and the mixin's calls wrap the value in its registered holder, the same
 * conversion the call adapter makes for calls in mod classes.
 */
class ShadowConvertedTypes1201Test {
    private static final String FROG = "net/minecraft/world/entity/animal/frog/Frog";
    private static final String OLD = "(Lnet/minecraft/world/entity/animal/FrogVariant;)V";
    private static final String NEW = "(Lnet/minecraft/core/Holder;)V";

    private static ClassNode mixin(MethodNode shadow, MethodNode handler) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixins/FrogMixin";
        node.superName = "java/lang/Object";
        node.methods.add(shadow);
        node.methods.add(handler);
        return node;
    }

    private static MethodNode shadow(String name, String desc) {
        MethodNode shadow = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, name, desc, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        return shadow;
    }

    private static MethodNode caller(String owner, String name, String desc) {
        MethodNode handler = new MethodNode(Opcodes.ACC_PRIVATE, "ac_finalizeSpawn", "(Ljava/lang/Object;)V", null, null);
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("finalizeSpawn"))));
        handler.visibleAnnotations = new ArrayList<>(List.of(inject));
        handler.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        handler.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        handler.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/world/entity/animal/FrogVariant"));
        handler.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, name, desc, false));
        handler.instructions.add(new InsnNode(Opcodes.RETURN));
        handler.maxStack = 2;
        handler.maxLocals = 2;
        return handler;
    }

    @Test
    void aShadowTakingAValueTakesItsHolderAndTheCallsWrapIt() {
        assertNotNull(McMembers1201.get(FROG));
        MethodNode shadow = shadow("setVariant", OLD);
        MethodNode handler = caller("mod/mixins/FrogMixin", "setVariant", OLD);
        ClassNode node = mixin(shadow, handler);
        List<String> notes = new ArrayList<>();
        int removed = Mixin1201.removeUnusedMissingShadows(node, List.of(FROG), new Mc1201Hierarchy(), notes, Mc1201Tables.forSource("1.19.2"));
        assertEquals(0, removed, "the shadow stays, retargeted");
        assertEquals(NEW, shadow.desc);
        assertTrue(node.methods.contains(handler), "the injector is kept: " + notes);
        boolean wrapped = false, called = false;
        for (AbstractInsnNode in : handler.instructions.toArray()) {
            if (!(in instanceof MethodInsnNode mi)) continue;
            if (mi.name.equals("holderOf")) wrapped = true;
            if (mi.name.equals("setVariant")) {
                called = true;
                assertEquals(NEW, mi.desc);
            }
        }
        assertTrue(wrapped && called, "the argument is wrapped in its holder before the call");
        assertTrue(notes.stream().anyMatch(n -> n.contains("setVariant") && n.contains(NEW)), notes.toString());
    }

    @Test
    void aShadowWithNoConvertibleCounterpartIsStillDropped() {
        MethodNode shadow = shadow("setVariant", "(Ljava/lang/String;)V");
        MethodNode handler = caller("mod/mixins/FrogMixin", "setVariant", "(Ljava/lang/String;)V");
        ClassNode node = mixin(shadow, handler);
        List<String> notes = new ArrayList<>();
        Mixin1201.removeUnusedMissingShadows(node, List.of(FROG), new Mc1201Hierarchy(), notes, Mc1201Tables.forSource("1.19.2"));
        assertTrue(!node.methods.contains(handler), "no plan: the injector goes with its shadow: " + notes);
    }

    /** 1.15's {@code Tag.Builder.values}: the stand-in keeps a list, a mixin's shadow of the old set goes to the stage's helper row. */
    @Test
    void aShadowOfAStandInsOldFieldGoesToItsHelper() {
        String builder = "org/kylebeep/legacyconnector/v1_18_2/migrate/TagBuilder1182", set = "Ljava/util/Set;";
        ClassNode node = new ClassNode();
        node.name = "mod/mixins/TagBuilderMixin";
        node.superName = "java/lang/Object";
        var values = new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE, "values", set, null, null);
        values.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        var own = new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE, "customEntries", "Ljava/util/List;", null, null);
        node.fields.add(values);
        node.fields.add(own);
        MethodNode tail = new MethodNode(Opcodes.ACC_PRIVATE, "tail", "()Ljava/util/Set;", null, null);
        tail.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        tail.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD, node.name, "values", set));
        tail.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(tail);
        List<String> notes = new ArrayList<>();
        assertEquals(1, Mixin1201.removeUnusedMissingShadows(node, List.of(builder), new Mc1201Hierarchy(), notes, Mc1201Tables.forSource("1.15.2")));
        assertEquals(List.of(own), node.fields);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : tail.instructions) if (in instanceof MethodInsnNode m) call = m;
        assertNotNull(call);
        assertEquals("org/kylebeep/legacyconnector/v1_15_2/migrate/Tags1152.values(L" + builder + ";)" + set, call.owner + "." + call.name + call.desc);
    }
}

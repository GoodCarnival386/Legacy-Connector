package org.kylepitcock.legacyconnector.loader.transform;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** C rows: a mixin of WorldStem.load (1.18.2; moved to WorldLoader.load in 1.19) targets WorldLoader (ATM7: KubeJS's server script manager). */
class Mixin1201MovedMethodTest {
    private static ClassNode mixin(boolean withShadow) {
        ClassNode node = new ClassNode();
        node.name = "test/WorldStemMixin";
        node.access = Opcodes.ACC_PUBLIC;
        AnnotationNode target = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        target.values = new ArrayList<>(List.of("value", new ArrayList<>(List.of(Type.getObjectType("net/minecraft/server/WorldStem")))));
        node.invisibleAnnotations = new ArrayList<>(List.of(target));
        MethodNode m = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "inject",
                "(Lnet/minecraft/server/packs/resources/CloseableResourceManager;)Lnet/minecraft/server/packs/resources/CloseableResourceManager;", null, null);
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "STORE"));
        AnnotationNode modify = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/ModifyVariable;");
        modify.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("load(Lnet/minecraft/server/packs/repository/PackRepository;)V")), "at", at));
        m.visibleAnnotations = new ArrayList<>(List.of(modify));
        node.methods.add(m);
        if (withShadow) {
            FieldNode f = new FieldNode(Opcodes.ACC_PRIVATE, "x", "I", null, null);
            f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
            node.fields.add(f);
        }
        return node;
    }

    @Test
    void aMixinOfTheMovedMethodTargetsTheNewClass() {
        ClassNode node = mixin(false);
        assertTrue(Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), "net/minecraft/server/WorldStem"));
        assertEquals(List.of("net/minecraft/server/WorldLoader"), Mixin1201.targetsOf(node));
        assertEquals(List.of("load"), node.methods.get(0).visibleAnnotations.get(0).values.get(1));
    }

    @Test
    void aMixinWithShadowsKeepsItsTarget() {
        ClassNode node = mixin(true);
        assertFalse(Mixin1201.retargetMovedMethod(node, node.invisibleAnnotations.get(0), "net/minecraft/server/WorldStem"));
        assertEquals(List.of("net/minecraft/server/WorldStem"), Mixin1201.targetsOf(node));
    }
}

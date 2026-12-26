package org.kylebeep.legacyconnector.loader.fabric;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AnonymousTargetTest {
    private static byte[] mixin(String target) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/AMixin", null, "java/lang/Object", null);
        AnnotationVisitor a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        AnnotationVisitor targets = a.visitArray("targets");
        targets.visit(null, target);
        targets.visitEnd();
        a.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Object targets(byte[] data) {
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        return node.invisibleAnnotations.get(0).values.get(1);
    }

    @Test
    void anAnonymousClassOfTheGameIsNamedWithDots() {
        byte[] out = ConnectorMixins.fit(mixin("net/minecraft/world/inventory/GrindstoneMenu$4"), Set.of(), GameCode.NONE, new ArrayList<>());
        assertEquals(List.of("net.minecraft.world.inventory.GrindstoneMenu$4"), targets(out));
    }

    @Test
    void otherTargetsStay() {
        for (String target : new String[] {"net/minecraft/world/inventory/GrindstoneMenu", "other/mod/Screen$1"}) {
            byte[] data = mixin(target);
            assertArrayEquals(data, ConnectorMixins.fit(data, Set.of(), GameCode.NONE, new ArrayList<>()));
        }
    }
}

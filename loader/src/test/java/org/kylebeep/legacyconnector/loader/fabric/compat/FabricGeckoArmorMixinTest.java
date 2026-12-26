package org.kylebeep.legacyconnector.loader.fabric.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class FabricGeckoArmorMixinTest {
    @Test
    void onlyTheInjectionsOfGeckoLibsArmourMixinAreTakenOff() {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "software/bernie/geckolib3/mixins/fabric/MixinArmorFeatureRenderer", null, "java/lang/Object", null);
        MethodNode plain = new MethodNode(Opcodes.ACC_PUBLIC, "kept", "()V", null, null);
        MethodNode injected = new MethodNode(Opcodes.ACC_PRIVATE, "selectArmorModel", "()V", null, null);
        injected.visitAnnotation("Lorg/spongepowered/asm/mixin/injection/Inject;", true).visitEnd();
        for (MethodNode m : List.of(plain, injected)) {
            m.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
            m.maxLocals = 1;
            node.methods.add(m);
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        byte[] data = writer.toByteArray();

        byte[] fitted = FabricGeckoArmorMixin.fit("software/bernie/geckolib3/mixins/fabric/MixinArmorFeatureRenderer.class", data);
        ClassNode read = new ClassNode();
        new ClassReader(fitted).accept(read, 0);
        assertEquals(List.of("kept"), read.methods.stream().map(m -> m.name).toList());
        assertSame(data, FabricGeckoArmorMixin.fit("other/Mixin.class", data));
    }
}

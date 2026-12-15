package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** 1.18.2 / 1.19.2's {@code MultiNoiseBiomeSource.Preset.biomeSource(Registry)} (the preset class renamed by mc-classes.tsv) reaches BiomePresets1192. */
class BiomePresetRow1192Test implements Opcodes {
    private static final String PRESET = "net/minecraft/world/level/biome/MultiNoiseBiomeSourceParameterList$Preset";
    private static final String DESC = "(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/biome/MultiNoiseBiomeSource;";

    @Test
    void biomeSourceOfAPresetGoesToTheHelper() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/BiomeDictionary";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "overworld", "()Lnet/minecraft/world/level/biome/MultiNoiseBiomeSource;", null, null);
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, PRESET, "biomeSource", DESC, false));
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        assertEquals("org/kylepitcock/legacyconnector/v1_19_2/migrate/BiomePresets1192.biomeSource(L" + PRESET + ";Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/biome/MultiNoiseBiomeSource;",
                call.owner + "." + call.name + call.desc);
    }
}

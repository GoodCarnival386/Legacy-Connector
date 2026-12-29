package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Two methods 1.13's {@code Biome} had and 1.14's has not. A mod's biome calls the first in its constructor, so without a target the mod did not load. */
class Biome1132Test {
    private static final String BIOME = "net/minecraft/world/level/biome/Biome", MOD = "test/ModBiome";

    @Test
    void theStructuresOfTheGame() {
        assertEquals("org/kylebeep/legacyconnector/v1_15_2/migrate/BiomeDefaults1152.addStructureFeaturePlacement(L" + BIOME + ";)V",
                translated(Opcodes.INVOKEVIRTUAL, MOD, "func_203605_a", "()V"));
        assertEquals("org/kylebeep/legacyconnector/v1_15_2/migrate/BiomeDefaults1152.addStructureFeaturePlacement(L" + BIOME + ";)V",
                translated(Opcodes.INVOKESPECIAL, BIOME, "func_203605_a", "()V"));
    }

    @Test
    void theBiomeOfANumber() {
        String desc = "(IL" + BIOME + ";)L" + BIOME + ";";
        assertEquals("org/kylebeep/legacyconnector/v1_13_2/migrate/Biomes1132.biome" + desc, translated(Opcodes.INVOKESTATIC, BIOME, "func_180276_a", desc));
    }

    private static String translated(int opcode, String owner, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = MOD;
        n.superName = BIOME;
        n.interfaces = new ArrayList<>();
        boolean number = opcode == Opcodes.INVOKESTATIC;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "test", number ? "(I)V" : "()V", null, null);
        m.instructions.add(new VarInsnNode(number ? Opcodes.ILOAD : Opcodes.ALOAD, number ? 1 : 0));
        if (number) m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        if (number) m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = m.maxLocals = 2;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.13.2"));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        return String.join(" ", calls);
    }
}

package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Methods of 1.13's {@code Biome} that 1.14 dropped or gave another type. A mod's biome calls them in its constructor, so without a target the mod did not load. */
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

    @Test
    void aCarverWithAnyConfiguration() {
        String carver = "net/minecraft/world/level/levelgen/carver/", result = ")L" + carver + "ConfiguredWorldCarver;";
        assertEquals("org/kylebeep/legacyconnector/v1_16_5/world/WorldCarver1165.configured(L" + carver + "WorldCarver;Ljava/lang/Object;" + result,
                translated(Opcodes.INVOKESTATIC, MOD, "makeCarver",
                        "(L" + carver + "WorldCarver;Lnet/minecraft/world/level/levelgen/feature/configurations/FeatureConfiguration;" + result));
    }

    /** The constants of the game's trees were typed as trees; 1.14 typed them as plain features, so the read of 1.13 needs a row of its own. */
    @Test
    void aTreeOfTheGame() {
        String tree = "org/kylebeep/legacyconnector/v1_14_4/migrate/TreeFeature1144";
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.name = MOD;
        n.superName = BIOME;
        n.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "test", "()V", null, null);
        for (String name : List.of("BIRCH_TREE", "MEGA_PINE_TREE", "DARK_OAK_TREE")) {
            m.instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, "net/minecraft/world/level/levelgen/feature/Feature", name, "L" + tree + ";"));
            m.instructions.add(new InsnNode(Opcodes.POP));
        }
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = m.maxLocals = 1;
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.13.2"));
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c.owner + "." + c.name + c.desc);
        String helper = "org/kylebeep/legacyconnector/v1_14_4/migrate/Plants1144.tree(Ljava/lang/String;)L" + tree + ";";
        assertEquals(List.of(helper, helper, helper), calls);
        assertEquals(tree, Mc1201Tables.forSource("1.13.2").classes.get("net/minecraft/world/level/levelgen/feature/MegaTreeFeature"));
    }

    private static String translated(int opcode, String owner, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_8;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = MOD;
        n.superName = BIOME;
        n.interfaces = new ArrayList<>();
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "test", "()V", null, null);
        if (opcode != Opcodes.INVOKESTATIC) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (Type argument : Type.getArgumentTypes(desc)) m.instructions.add(new InsnNode(argument.getSort() == Type.INT ? Opcodes.ICONST_0 : Opcodes.ACONST_NULL));
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, false));
        if (!desc.endsWith("V")) m.instructions.add(new InsnNode(Opcodes.POP));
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

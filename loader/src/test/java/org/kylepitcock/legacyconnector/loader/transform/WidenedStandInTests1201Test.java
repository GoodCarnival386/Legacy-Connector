package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@link WidenedStandInTests1201}: the game's own melee goals pass a mod's {@code instanceof MeleeAttackGoal}, although mods' own goals extend a stand-in. */
class WidenedStandInTests1201Test implements Opcodes {
    private static final String GOALS = "net/minecraft/world/entity/ai/goal/", MIG = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";

    /** The type a test of {@code type} asks for after the migration, in a class that also casts to it or not. */
    private static String tested(String version, String type, boolean cast) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.name = "test/Patch";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "test", "(Ljava/lang/Object;)Z", null, null);
        if (cast) for (var in : List.of(new VarInsnNode(ALOAD, 0), new TypeInsnNode(CHECKCAST, type), new InsnNode(POP))) m.instructions.add(in);
        TypeInsnNode test = new TypeInsnNode(INSTANCEOF, type);
        for (var in : List.of(new VarInsnNode(ALOAD, 0), test, new InsnNode(IRETURN))) m.instructions.add(in);
        m.maxStack = m.maxLocals = 1;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n), Mc1201Tables.forSource(version));
        return test.desc;
    }

    @Test
    void aTestOfAStandInAsksForTheGameClassItExtends() {
        for (String version : new String[] {"1.16.5", "1.17.1", "1.18.2", "1.19.2", "1.20.1"}) {
            assertEquals(GOALS + "MeleeAttackGoal", tested(version, MIG + "LegacyMeleeAttackGoal", false), version);
            assertEquals(GOALS + "ZombieAttackGoal", tested(version, MIG + "LegacyZombieAttackGoal", false), version);
            assertEquals("net/minecraft/client/gui/components/ImageButton", tested(version, MIG + "LegacyImageButton", false), version);
        }
    }

    @Test
    void aClassThatCastsToTheStandInKeepsItsTestAndOtherTypesAreLeftAlone() {
        assertEquals(MIG + "LegacyMeleeAttackGoal", tested("1.20.1", MIG + "LegacyMeleeAttackGoal", true));
        assertEquals(MIG + "LegacySpiderAttackGoal", tested("1.20.1", MIG + "LegacySpiderAttackGoal", false));
        assertEquals(GOALS + "RangedAttackGoal", tested("1.20.1", GOALS + "RangedAttackGoal", false));
    }

    /** A mod zombie's goal extends the stand-in with the 1.20.1 hooks. */
    @Test
    void theZombieGoalIsAStandInWithTheGameClassAboveIt() {
        assertEquals(MIG + "LegacyZombieAttackGoal", Mc1201Tables.forSource("1.18.2").classes.get(GOALS + "ZombieAttackGoal"));
        assertEquals(GOALS + "ZombieAttackGoal", Mc1201Hierarchy.standInSuper(MIG + "LegacyZombieAttackGoal"));
    }
}

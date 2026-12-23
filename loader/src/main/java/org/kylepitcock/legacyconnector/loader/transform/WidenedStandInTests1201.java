package org.kylepitcock.legacyconnector.loader.transform;

import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * {@code instanceof} of a game class the class map replaced by a stand-in that extends it. Mods extend and create the stand-in ({@code LegacyMeleeAttackGoal},
 * {@code LegacyImageButton}), but the game's own objects are plain {@code MeleeAttackGoal}s and {@code ImageButton}s, so after the rename
 * {@code goal instanceof MeleeAttackGoal} was false for all of them: a mod that takes the melee goal off vanilla mobs to put its own there left both. The test
 * asks for the game class, which the stand-ins are too. A class that also casts to the stand-in or names it as a literal keeps the narrow test (the cast
 * needs the stand-in's own members).
 */
final class WidenedStandInTests1201 {
    private WidenedStandInTests1201() {}

    /** Runs after the class map; answers how many tests it changed. */
    static int apply(ClassNode node, Mc1201Tables tables) {
        Set<String> used = null;
        int changed = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (!(in instanceof TypeInsnNode test) || test.getOpcode() != Opcodes.INSTANCEOF) continue;
                String host = tables.standInHosts().get(test.desc);
                if (host == null) continue;
                if (used == null) used = castOrNamed(node);
                if (used.contains(test.desc)) continue;
                test.desc = host;
                changed++;
            }
        }
        return changed;
    }

    private static Set<String> castOrNamed(ClassNode node) {
        Set<String> used = new HashSet<>();
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof TypeInsnNode cast && cast.getOpcode() == Opcodes.CHECKCAST) used.add(cast.desc);
                else if (in instanceof LdcInsnNode ldc && ldc.cst instanceof Type type && type.getSort() == Type.OBJECT) used.add(type.getInternalName());
            }
        }
        return used;
    }
}

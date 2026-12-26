package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Forward stages Y0 to A0: up to 1.15 the overworld's generator held the spawners of phantoms, patrols, cats and sieges in fields, and a mod put its own
 * there. 1.16 moved them to a list of the level. A method that writes such a field gets the game's own generator, which is not the layer's old overworld
 * generator: there {@code instanceof} asks whether it is the overworld's, the cast is to any generator, and the write goes to the level's list.
 * Runs after the class renames.
 */
final class Spawners1152Pass {
    static final String GENERATOR = "org/kylebeep/legacyconnector/v1_15_2/world/LegacyOverworldGenerator1152";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_15_2/migrate/Spawners1152";
    private static final String ANY = "net/minecraft/world/level/chunk/ChunkGenerator";

    private Spawners1152Pass() {}

    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode method : node.methods) {
            int written = 0;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof FieldInsnNode field) || field.getOpcode() != Opcodes.PUTFIELD || !field.owner.equals(GENERATOR) || !isSpawner(field.desc)) continue;
                method.instructions.insertBefore(field, new LdcInsnNode(Type.getType(field.desc)));
                method.instructions.set(field, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "replace", "(L" + ANY + ";Ljava/lang/Object;Ljava/lang/Class;)V", false));
                written++;
            }
            if (written == 0) continue;
            method.maxStack++;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof TypeInsnNode type) || !type.desc.equals(GENERATOR)) continue;
                if (type.getOpcode() == Opcodes.CHECKCAST) type.desc = ANY;
                else if (type.getOpcode() == Opcodes.INSTANCEOF) {
                    method.instructions.set(type, new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "isOverworlds", "(Ljava/lang/Object;)Z", false));
                }
            }
            changed += written;
        }
        return changed;
    }

    private static boolean isSpawner(String desc) {
        return desc.equals("Lnet/minecraft/world/level/levelgen/PhantomSpawner;") || desc.equals("Lnet/minecraft/world/level/levelgen/PatrolSpawner;")
                || desc.equals("Lnet/minecraft/world/entity/npc/CatSpawner;") || desc.equals("Lnet/minecraft/world/entity/ai/village/VillageSiege;");
    }
}

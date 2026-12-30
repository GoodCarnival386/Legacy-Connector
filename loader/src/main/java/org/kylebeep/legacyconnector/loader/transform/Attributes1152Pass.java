package org.kylebeep.legacyconnector.loader.transform;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Forward stage A0 (1.15.2): Minecraft 1.15's {@code LivingEntity} constructor called the overridable {@code registerAttributes()}, where a mod's entity
 * registered and set its attributes (max health, attack damage, ...) and often other state of its own. 1.16 builds the attribute map from the type's
 * supplier and never calls the method. Here:
 * <ul>
 *   <li>a living entity class of the jar that declares {@code registerAttributes()V} implements {@code Mobs1152.OwnAttributes} and asks for the call at the
 *       end of each constructor;</li>
 *   <li>a mob class of the jar asks for it at the head of the methods {@code Mob}'s constructor calls ({@code createBodyControl}, {@code createNavigation},
 *       {@code registerGoals}): 1.15 had registered before them, and a mod reads there what it set up (goal priority counters, a creature's data).</li>
 * </ul>
 * {@code Mobs1152.ownAttributes} runs the method once per object. The type's supplier holds every attribute ({@code Attributes1152}), so the mod's
 * {@code registerAttribute}/{@code setBaseValue} find an instance.
 */
final class Attributes1152Pass {
    private Attributes1152Pass() {}

    static final String LIVING = "net/minecraft/world/entity/LivingEntity";
    static final String MOB = "net/minecraft/world/entity/Mob";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_15_2/migrate/Mobs1152";
    static final String OWN = HELPER + "$OwnAttributes";
    static final String ENTRY = "legacyconnector$registerAttributes";

    /** The overridable methods {@code Mob}'s constructor calls. */
    private static final Set<String> MOB_SETUP = Set.of(
            "createBodyControl()Lnet/minecraft/world/entity/ai/control/BodyRotationControl;",
            "createNavigation(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/ai/navigation/PathNavigation;",
            "registerGoals()V");

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 || !h.isSubclassOf(node.name, LIVING)) return 0;
        boolean declares = false;
        for (MethodNode m : node.methods) {
            if (m.name.equals("registerAttributes") && m.desc.equals("()V") && (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) == 0) declares = true;
        }
        boolean mob = h.isSubclassOf(node.name, MOB);
        int n = 0;
        for (MethodNode m : node.methods) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) continue;
            if (declares && m.name.equals("<init>")) {
                for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                    if (in.getOpcode() != Opcodes.RETURN) continue;
                    m.instructions.insertBefore(in, call());
                    m.maxStack = Math.max(m.maxStack, 1);
                    n++;
                }
            } else if (mob && MOB_SETUP.contains(m.name + m.desc)) {
                m.instructions.insert(call());
                m.maxStack = Math.max(m.maxStack, 1);
                n++;
            }
        }
        if (declares && !node.interfaces.contains(OWN)) {
            node.interfaces.add(OWN);
            MethodNode entry = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, ENTRY, "()V", null, null);
            entry.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            entry.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "registerAttributes", "()V", false));
            entry.instructions.add(new InsnNode(Opcodes.RETURN));
            entry.maxStack = 1;
            entry.maxLocals = 1;
            node.methods.add(entry);
            n++;
        }
        return n;
    }

    private static InsnList call() {
        InsnList il = new InsnList();
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "ownAttributes", "(Ljava/lang/Object;)V", false));
        return il;
    }
}

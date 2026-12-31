package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.15 living entity's registerAttributes() runs before Mob's setup methods and at the end of constructors; other classes are left alone. */
class Attributes1152PassTest {
    private static ClassNode entity(String name, String superName, boolean declares) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = name;
        c.superName = superName;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(init);
        if (declares) {
            MethodNode reg = new MethodNode(Opcodes.ACC_PROTECTED, "registerAttributes", "()V", null, null);
            reg.instructions.add(new InsnNode(Opcodes.RETURN));
            c.methods.add(reg);
        }
        return c;
    }

    private static long calls(MethodNode m, String name) {
        long n = 0;
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) if (in instanceof MethodInsnNode c && c.name.equals(name)) n++;
        return n;
    }

    private static MethodNode named(ClassNode c, String name) {
        return c.methods.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    private static void add(ClassNode c, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PROTECTED, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
    }

    @Test
    void aLivingEntityRunsItsRegistrationAtTheEndOfItsConstructor() {
        ClassNode mob = entity("mod/Golem", "net/minecraft/world/entity/monster/Monster", true);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(mob);
        assertEquals(2, Attributes1152Pass.apply(mob, h));
        MethodNode init = mob.methods.get(0);
        assertEquals(1, calls(init, "ownAttributes"));
        assertEquals(Opcodes.RETURN, init.instructions.getLast().getOpcode());
        assertTrue(mob.interfaces.contains(Attributes1152Pass.OWN));
        assertEquals(1, calls(named(mob, Attributes1152Pass.ENTRY), "registerAttributes"));
    }

    /** Mob's constructor calls registerGoals: a mod reads there what its registerAttributes() set (a creature's data, goal priority counters). */
    @Test
    void aMobsSetupMethodsRunTheRegistrationFirst() {
        ClassNode base = entity("mod/Base", "net/minecraft/world/entity/PathfinderMob", true);
        ClassNode child = entity("mod/Child", "mod/Base", false);
        add(child, "registerGoals", "()V");
        add(child, "createNavigation", "(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/ai/navigation/PathNavigation;");
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(base).add(child);
        assertEquals(2, Attributes1152Pass.apply(child, h));
        for (String name : new String[] {"registerGoals", "createNavigation"}) {
            AbstractInsnNode first = named(child, name).instructions.getFirst();
            assertEquals(Opcodes.ALOAD, first.getOpcode(), name);
            assertEquals("ownAttributes", ((MethodInsnNode) first.getNext()).name, name);
        }
        assertEquals(0, calls(named(child, "<init>"), "ownAttributes"));
        assertFalse(child.interfaces.contains(Attributes1152Pass.OWN));
    }

    @Test
    void otherClassesStayAsTheyAre() {
        ClassNode plain = entity("mod/Thing", "java/lang/Object", true);
        ClassNode quiet = entity("mod/Quiet", "net/minecraft/world/entity/monster/Monster", false);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(plain).add(quiet);
        assertEquals(0, Attributes1152Pass.apply(plain, h));
        assertEquals(0, Attributes1152Pass.apply(quiet, h));
    }
}

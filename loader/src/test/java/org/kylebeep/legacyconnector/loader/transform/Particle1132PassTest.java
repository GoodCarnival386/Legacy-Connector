package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A 1.13.2 mod's particle class gets the parent that has 1.13's members; uses of the game's class stay. */
class Particle1132PassTest {
    private static ClassNode particle(String superName) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V1_8;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Smoke";
        c.superName = superName;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", "(Lnet/minecraft/world/level/Level;DDD)V", false));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, Particle1132Pass.PARTICLE, "remove", "()V", false));
        c.methods.add(m);
        return c;
    }

    @Test
    void theParentIsTheLayers() {
        ClassNode c = particle(Particle1132Pass.PARTICLE);
        assertEquals(2, Particle1132Pass.apply(c));
        assertEquals(Particle1132Pass.STAND_IN, c.superName);
        assertEquals(Particle1132Pass.STAND_IN, ((MethodInsnNode) c.methods.get(0).instructions.get(0)).owner);
        assertEquals(Particle1132Pass.PARTICLE, ((MethodInsnNode) c.methods.get(0).instructions.get(1)).owner);
        assertEquals(new Mc1201Hierarchy().add(c).isSubclassOf("mod/Smoke", Particle1132Pass.PARTICLE), true);
    }

    @Test
    void aGameParticlesSubclassStays() {
        assertEquals(0, Particle1132Pass.apply(particle("net/minecraft/client/particle/TerrainParticle")));
    }
}

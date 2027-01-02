package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** A 1.18.2 generator that drives the noise chunk itself: the five members 1.19 took away or reshaped reach 1.21.1. */
class NoiseEngine1182RowsTest implements Opcodes {
    private static final String LEVELGEN = "net/minecraft/world/level/levelgen/";
    private static final String HELPER = "org/kylebeep/legacyconnector/v1_18_2/world/NoiseChunks1182";

    private static String of(String name) {
        return "L" + LEVELGEN + name + ";";
    }

    @Test
    void theCallsReachTheHelpers() {
        String df = of("DensityFunction");
        String factory = of("PositionalRandomFactory");
        String router = LEVELGEN + "NoiseRouter";
        String oldRouter = "(" + df.repeat(4) + factory.repeat(2) + df.repeat(11) + "Ljava/util/List;)V";
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/SkyGenerator";
        c.superName = "net/minecraft/world/level/chunk/ChunkGenerator";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "all", "()V", null, null);
        m.instructions.add(new TypeInsnNode(NEW, router));
        m.instructions.add(new InsnNode(DUP));
        for (int i = 0; i < 18; i++) m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, router, "<init>", oldRouter, false));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, router, "aquiferPositionalRandomFactory", "()" + factory, false));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, router, "oreVeinsPositionalRandomFactory", "()" + factory, false));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, LEVELGEN + "NoiseChunk", "forColumn",
                "(IIII" + of("NoiseRouter") + of("NoiseGeneratorSettings") + of("Aquifer$FluidPicker") + ")" + of("NoiseChunk"), false));
        String surface = LEVELGEN + "SurfaceSystem";
        m.instructions.add(new TypeInsnNode(NEW, surface));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, surface, "<init>",
                "(Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/block/state/BlockState;IJ" + of("WorldgenRandom$Algorithm") + ")V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 30;
        c.methods.add(m);

        Mc1201Migration.apply(c, new Mc1201Hierarchy().add(c), Mc1201Tables.forSource("1.18.2"));

        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode call) calls.add(call.owner + "." + call.name + call.desc);
        assertEquals("(" + df.repeat(15) + ")V", calls.stream().filter(s -> s.startsWith(router + ".<init>")).findFirst().orElse("").replace(router + ".<init>", ""));
        for (String helper : new String[] {"aquiferPositionalRandomFactory", "oreVeinsPositionalRandomFactory", "forColumn", "newSurfaceSystem"}) {
            assertTrue(calls.stream().anyMatch(s -> s.startsWith(HELPER + "." + helper + "(")), helper + " in " + calls);
        }
    }
}

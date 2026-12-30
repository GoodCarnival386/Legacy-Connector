package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.audio.SoundManager;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.synth.SynthDemand;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Up to 1.5.2 {@code SoundManager.sndSystem} and {@code loaded} are static, from 1.6.4 on instance fields. A mod's {@code getstatic} of them went to the
 * instance field of the 1.7.10 class and ended in an IncompatibleClassChangeError, in the middle of a machine's tick.
 */
class OldSoundStaticsTest implements Opcodes {
    private static final String MANAGER = "legacyconnector/v1_7_10/net/minecraft/client/audio/SoundManager";
    private static final String FACADE = "legacyconnector/v1_6_4/facade/net/minecraft/client/audio/SoundManager";
    private static final String SYSTEM = "Llegacyconnector/v1_7_10/paulscode/sound/SoundSystem;";

    /** What the linker of this version leaves of one field read. */
    private static List<String> linked(LegacyVersion version, int opcode, String field, String desc) throws IOException {
        ShimIndex index;
        try (var in = OldSoundStaticsTest.class.getClassLoader().getResourceAsStream(ShimIndex.RESOURCE)) {
            assertNotNull(in, "the shim index of this build is on the test class path");
            index = ShimIndex.read(in);
        }
        var hierarchy = new Hierarchy(index, ClassLoader.getPlatformClassLoader(), Map.of(), version);
        var mod = new ClassNode();
        mod.version = V1_6;
        mod.access = ACC_PUBLIC;
        mod.name = "fixture/Machine";
        mod.superName = "java/lang/Object";
        boolean isStatic = opcode == GETSTATIC;
        var read = new MethodNode(ACC_PUBLIC | ACC_STATIC, "read", (isStatic ? "()" : "(L" + MANAGER + ";)") + desc, null, null);
        if (!isStatic) read.visitVarInsn(ALOAD, 0);
        read.visitFieldInsn(opcode, MANAGER, field, desc);
        read.visitInsn(desc.equals("Z") ? IRETURN : ARETURN);
        read.visitMaxs(1, isStatic ? 0 : 1);
        mod.methods.add(read);
        hierarchy.addLocal(ClassInfo.of(mod));
        ShimLinker.apply(mod, hierarchy, new LinkReport(), new SynthDemand());
        var out = new ArrayList<String>();
        for (var insn : read.instructions) {
            if (insn instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.owner + "." + c.name + c.desc);
            if (insn instanceof FieldInsnNode f) out.add(f.getOpcode() + " " + f.owner + "." + f.name + " " + f.desc);
        }
        return out;
    }

    @Test
    void theStaticReadsReachTheRunningManager() throws IOException {
        for (LegacyVersion version : List.of(LegacyVersion.V1_4_7, LegacyVersion.V1_5_2)) {
            assertEquals(List.of(INVOKESTATIC + " " + FACADE + ".mcc$get$sndSystem()" + SYSTEM), linked(version, GETSTATIC, "sndSystem", SYSTEM), version.toString());
            assertEquals(List.of(INVOKESTATIC + " " + FACADE + ".mcc$get$loaded()Z"), linked(version, GETSTATIC, "loaded", "Z"), version.toString());
        }
    }

    @Test
    void the164ReadStillAsksItsManager() throws IOException {
        assertEquals(List.of(INVOKESTATIC + " " + FACADE + ".mcc$get$sndSystem(L" + MANAGER + ";)" + SYSTEM),
                linked(LegacyVersion.V1_6_4, GETFIELD, "sndSystem", SYSTEM));
    }

    @Test
    void theyAnswerTheManagersOwnValues() {
        SoundManager manager = SoundManager.INSTANCE;
        assertSame(manager.mcc$sndSystem(), legacyconnector.v1_6_4.facade.net.minecraft.client.audio.SoundManager.mcc$get$sndSystem());
        boolean before = manager.mcc$loaded();
        try {
            for (boolean up : new boolean[] {true, false}) {
                manager.mcc$engineLoaded(up);
                assertEquals(up, legacyconnector.v1_6_4.facade.net.minecraft.client.audio.SoundManager.mcc$get$loaded());
            }
        } finally {
            manager.mcc$engineLoaded(before);
        }
    }
}

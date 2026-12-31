package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.stream.StreamSupport;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.kylebeep.legacyconnector.loader.transform.OneCall1201;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Which fake players an old mod's class gets: the ones that may sit down. */
class FakePlayers1201Test implements Opcodes {
    private static final String FAKE = "net/neoforged/neoforge/common/util/FakePlayer", LEVEL = "Lnet/minecraft/server/level/ServerLevel;", PROFILE = "Lcom/mojang/authlib/GameProfile;";

    private static List<String> calls(ClassNode node, String version) {
        OneCall1201.define(version, node);
        return node.methods.stream().filter(m -> m.name.equals("run") || m.name.equals("<init>")).flatMap(m -> StreamSupport.stream(m.instructions.spliterator(), false)).filter(MethodInsnNode.class::isInstance)
                .map(MethodInsnNode.class::cast).map(c -> c.owner.substring(c.owner.lastIndexOf('/') + 1) + "." + c.name).toList();
    }

    private static ClassNode type(String parent) {
        ClassNode node = new ClassNode();
        node.visit(V17, ACC_PUBLIC, "testmod/Uses", null, parent, null);
        return node;
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.16.5", "1.18.2", "1.20.1"})
    void theOnesAModAsksForAreMarked(String version) {
        ClassNode node = type("java/lang/Object");
        var m = node.visitMethod(ACC_STATIC, "run", "(" + LEVEL + PROFILE + ")V", null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKESTATIC, FAKE + "Factory", "get", "(" + LEVEL + PROFILE + ")L" + FAKE + ";", false);
        m.visitInsn(POP);
        m.visitVarInsn(ALOAD, 0);
        m.visitMethodInsn(INVOKESTATIC, FAKE + "Factory", "getMinecraft", "(" + LEVEL + ")L" + FAKE + ";", false);
        m.visitInsn(POP);
        m.visitTypeInsn(NEW, FAKE);
        m.visitInsn(DUP);
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitMethodInsn(INVOKESPECIAL, FAKE, "<init>", "(" + LEVEL + PROFILE + ")V", false);
        m.visitInsn(POP);
        m.visitInsn(RETURN);
        m.visitMaxs(4, 2);
        assertEquals(List.of("FakePlayers1201.get", "FakePlayers1201.getMinecraft", "FakePlayers1201.made"), calls(node, version));
    }

    /** Its class tells whose it is; the constructor of the parent stays. */
    @Test
    void aClassOfItsOwnKeepsItsConstructor() {
        ClassNode node = type(FAKE);
        var m = node.visitMethod(ACC_PUBLIC, "<init>", "(" + LEVEL + PROFILE + ")V", null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        m.visitVarInsn(ALOAD, 1);
        m.visitVarInsn(ALOAD, 2);
        m.visitMethodInsn(INVOKESPECIAL, FAKE, "<init>", "(" + LEVEL + PROFILE + ")V", false);
        m.visitInsn(RETURN);
        m.visitMaxs(3, 3);
        assertEquals(List.of("FakePlayer.<init>"), calls(node, "1.20.1"));
        assertFalse(FakePlayers1201.oldClass(FakePlayer.class));
    }

    /** What the mixin replaces is there: NeoForge's refusal. */
    @Test
    void theRefusalIsNeoForges() throws ReflectiveOperationException {
        assertEquals(boolean.class, FakePlayer.class.getDeclaredMethod("startRiding", Entity.class, boolean.class).getReturnType());
    }
}

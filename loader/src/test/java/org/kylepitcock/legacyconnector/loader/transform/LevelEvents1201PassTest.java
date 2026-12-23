package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** Level events of a mod: its calls, its {@code super} calls and its overrides (a wrapping level) go through the runtime's translation. */
class LevelEvents1201PassTest {
    private static final String LEVEL = "net/minecraft/world/level/Level";
    private static final String DESC = "(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V";

    private static ClassNode node(String name, String superName) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = name;
        node.superName = superName;
        return node;
    }

    /** {@code void name(Player, int, BlockPos, int)} that hands its arguments to {@code owner.levelEvent}. */
    private static MethodNode handOn(String name, int opcode, String owner) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, DESC, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        m.instructions.add(new VarInsnNode(Opcodes.ILOAD, 4));
        m.instructions.add(new MethodInsnNode(opcode, owner, "levelEvent", DESC, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 5;
        m.maxLocals = 5;
        return m;
    }

    private static int apply(ClassNode node, boolean before120) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        return LevelEvents1201Pass.apply(node, h, before120);
    }

    private static List<String> calls(MethodNode m) {
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).name).toList();
    }

    private static void verify(ClassNode node, MethodNode m) throws Exception {
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
    }

    @Test
    void aCallOnAnyLevelGoesThroughTheRuntime() throws Exception {
        for (boolean before120 : new boolean[] {true, false}) {
            ClassNode node = node("mod/Eye", "java/lang/Object");
            MethodNode m = handOn("send", Opcodes.INVOKEVIRTUAL, LEVEL);
            node.methods.add(m);
            assertEquals(1, apply(node, before120));
            MethodInsnNode call = (MethodInsnNode) Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).findFirst().orElseThrow();
            assertEquals(Opcodes.INVOKESTATIC, call.getOpcode());
            assertEquals("(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;IZ)V", call.desc);
            assertEquals(before120 ? Opcodes.ICONST_1 : Opcodes.ICONST_0, call.getPrevious().getOpcode());
            verify(node, m);
        }
    }

    @Test
    void anOverrideSeesTheModsNumbersAndHandsThemOnTranslated() throws Exception {
        ClassNode node = node("mod/WrappedLevel", LEVEL);
        MethodNode m = handOn("levelEvent", Opcodes.INVOKEVIRTUAL, LEVEL);
        node.methods.add(m);
        assertEquals(2, apply(node, false));
        assertEquals(List.of("modData", "modType", "levelEvent"), calls(m));
        verify(node, m);
    }

    @Test
    void aSuperCallStaysASuperCall() throws Exception {
        ClassNode node = node("mod/WrappedLevel", LEVEL);
        MethodNode m = handOn("levelEvent", Opcodes.INVOKESPECIAL, LEVEL);
        node.methods.add(m);
        assertEquals(2, apply(node, true));
        assertEquals(List.of("modData", "modType", "gameType", "gameData", "levelEvent"), calls(m));
        AbstractInsnNode last = m.instructions.getLast().getPrevious();
        assertEquals(Opcodes.INVOKESPECIAL, last.getOpcode());
        verify(node, m);
    }

    @Test
    void aMethodOfThatNameOutsideLevelsStays() {
        ClassNode node = node("mod/Listener", "java/lang/Object");
        MethodNode m = handOn("levelEvent", Opcodes.INVOKEVIRTUAL, "net/minecraft/client/renderer/LevelRenderer");
        node.methods.add(m);
        assertEquals(0, apply(node, true));
        assertTrue(calls(m).equals(List.of("levelEvent")));
    }

    /** The jukebox's own methods of 1.20.1 and the growth particles over any block: table rows, for a mod's plain calls. */
    @Test
    void theJukeboxAndGrowthRowsReachTheHelpers() {
        String jukebox = "net/minecraft/world/level/block/entity/JukeboxBlockEntity";
        ClassNode node = node("mod/ArmPoint", "java/lang/Object");
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "(L" + jukebox + ";)V", null, null);
        for (String name : new String[] {"startPlaying", "stopPlaying", "popOutRecord"}) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, jukebox, name, "()V", false));
        }
        String growth = "(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;I)V";
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ICONST_0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/world/item/BoneMealItem", "addGrowthParticles", growth, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(m);
        Mc1201Migration.apply(node, new Mc1201Hierarchy().add(node));
        String helper = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LevelEvents1201";
        assertEquals(List.of(helper + ".startPlaying(L" + jukebox + ";)V", helper + ".stopPlaying(L" + jukebox + ";)V", jukebox + ".popOutTheItem()V",
                helper + ".addGrowthParticles" + growth),
                Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> (MethodInsnNode) i).map(i -> i.owner + "." + i.name + i.desc).toList());
    }
}

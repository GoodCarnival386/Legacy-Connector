package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Level events of a mod go to the helper of its version: up to 1.19.2 doors sounded through them, in 1.20.1 the same numbers did nothing. */
class LevelEventRows1201Test implements Opcodes {
    private static final String TAIL = "ILnet/minecraft/core/BlockPos;I)V", PLAYER = "Lnet/minecraft/world/entity/player/Player;";

    private static String sent(String source, String args) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/Door";
        n.superName = "java/lang/Object";
        String desc = "(" + args + TAIL;
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "sound", "(Lnet/minecraft/world/level/Level;" + args + TAIL, null, null);
        int slot = 0;
        m.instructions.add(new VarInsnNode(ALOAD, slot++));
        if (!args.isEmpty()) m.instructions.add(new VarInsnNode(ALOAD, slot++));
        m.instructions.add(new VarInsnNode(ILOAD, slot++));
        m.instructions.add(new VarInsnNode(ALOAD, slot++));
        m.instructions.add(new VarInsnNode(ILOAD, slot));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "net/minecraft/world/level/Level", "levelEvent", desc, false));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        MethodInsnNode call = (MethodInsnNode) m.instructions.getLast().getPrevious();
        assertEquals(INVOKESTATIC, call.getOpcode());
        return call.owner + "." + call.name + call.desc;
    }

    /** A level of a mod: its own override handing the event to the wrapped level, or to its super class. */
    private static MethodInsnNode handedOn(int opcode) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/WrappedLevel";
        n.superName = "net/minecraft/world/level/Level";
        String desc = "(" + PLAYER + TAIL;
        MethodNode m = new MethodNode(ACC_PUBLIC, "levelEvent", desc, null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        for (int i = 1; i <= 4; i++) m.instructions.add(new VarInsnNode(i == 1 || i == 3 ? ALOAD : ILOAD, i));
        m.instructions.add(new MethodInsnNode(opcode, "net/minecraft/world/level/Level", "levelEvent", desc, false));
        m.instructions.add(new InsnNode(RETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource("1.19.2"));
        MethodInsnNode call = null;
        for (var i : m.instructions) if (i instanceof MethodInsnNode c && c.name.equals("levelEvent")) call = c;
        return call;
    }

    @Test
    void aLevelThatHandsAnEventOnDoesNotTranslateItAgain() {
        // twice translated, "stop the record" (1010 without a disc, 1011 now) would be 1.19.2's closing iron door; through super it would never end
        for (int opcode : new int[] {INVOKEVIRTUAL, INVOKESPECIAL}) {
            MethodInsnNode call = handedOn(opcode);
            assertEquals(opcode, call.getOpcode());
            assertEquals("net/minecraft/world/level/Level", call.owner);
        }
    }

    @Test
    void everyVersionHasItsOwnMeaningOfAnEvent() {
        String old = "org/kylepitcock/legacyconnector/v1_19_2/migrate/LevelEvents1192.levelEvent(Lnet/minecraft/world/level/LevelAccessor;";
        String last = "org/kylepitcock/legacyconnector/v1_20_1/migrate/LevelEvents1201.levelEvent(Lnet/minecraft/world/level/LevelAccessor;";
        for (String args : new String[] {"", PLAYER}) {
            assertEquals(old + args + TAIL, sent("1.18.2", args));
            assertEquals(old + args + TAIL, sent("1.19.2", args));
            assertEquals(last + args + TAIL, sent("1.20.1", args));
        }
    }
}

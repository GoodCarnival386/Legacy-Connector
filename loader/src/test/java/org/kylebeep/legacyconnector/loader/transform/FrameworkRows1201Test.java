package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Calls into the network API of MrCrayfish's Framework 0.8 (1.20.1), which 0.13 (1.21.1) reshaped ({@code lib-*.tsv}, #795). */
class FrameworkRows1201Test implements Opcodes {
    private static final String NET = "com/mrcrayfish/framework/api/network/", COMPAT = "org/kylebeep/legacyconnector/v1_20_1/compat/framework/";
    private static final String BUILDER = "L" + NET + "FrameworkNetworkBuilder;";

    /** The call as it stands after the class renames, migrated; what the method calls then. */
    private static List<String> migrated(int opcode, String owner, String name, String desc, boolean itf) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Packets";
        n.superName = "java/lang/Object";
        var args = org.objectweb.asm.Type.getArgumentTypes(desc);
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "send", (opcode == INVOKESTATIC ? "(" : "(L" + owner + ";") + desc.substring(1, desc.indexOf(')')) + ")V", null, null);
        int slot = 0;
        if (opcode != INVOKESTATIC) m.instructions.add(new VarInsnNode(ALOAD, slot++));
        for (var a : args) {
            m.instructions.add(new VarInsnNode(a.getOpcode(ILOAD), slot));
            slot += a.getSize();
        }
        m.instructions.add(new MethodInsnNode(opcode, owner, name, desc, itf));
        if (!desc.endsWith(")V")) m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = slot;
        m.maxStack = slot + 1;
        n.methods.add(m);
        Mc1201Migration.apply(n, new Mc1201Hierarchy().add(n));
        return StreamSupport.stream(n.methods.get(0).instructions.spliterator(), false).filter(i -> i instanceof MethodInsnNode)
                .map((AbstractInsnNode i) -> (MethodInsnNode) i).map(c -> c.owner + "." + c.name + c.desc).toList();
    }

    @Test
    void theMessageClassesAreTheLayersOwn() {
        assertEquals(COMPAT + "PlayMessage", Mc1201Tables.classOf(NET + "message/PlayMessage"), "not 0.13's class of the same simple name");
        assertEquals(COMPAT + "IMessage", Mc1201Tables.classOf("com/mrcrayfish/framework/network/message/IMessage"));
        assertEquals(COMPAT + "MessageDirection", Mc1201Tables.classOf(NET + "MessageDirection"));
        assertEquals("com/mrcrayfish/framework/api/sync/DataSerializer", Mc1201Tables.classOf("com/mrcrayfish/framework/api/sync/IDataSerializer"));
    }

    @Test
    void messagesAreRegisteredSentAndHandledThroughTheNewShapes() {
        assertEquals(List.of(COMPAT + "FrameworkCompat.registerPlayMessage(Ljava/lang/Object;Ljava/lang/Class;L" + COMPAT + "MessageDirection;)Ljava/lang/Object;"),
                migrated(INVOKEINTERFACE, NET + "FrameworkNetworkBuilder", "registerPlayMessage", "(Ljava/lang/Class;L" + COMPAT + "MessageDirection;)" + BUILDER, true));
        assertEquals(List.of(NET + "FrameworkNetwork.sendToServer(Ljava/lang/Object;)V"),
                migrated(INVOKEINTERFACE, NET + "FrameworkNetwork", "sendToServer", "(L" + COMPAT + "IMessage;)V", true));
        assertEquals(List.of(NET + "FrameworkNetwork.sendToTrackingEntity(Ljava/util/function/Supplier;Ljava/lang/Object;)V"),
                migrated(INVOKEINTERFACE, NET + "FrameworkNetwork", "sendToTracking", "(Ljava/util/function/Supplier;L" + COMPAT + "IMessage;)V", true));
        assertEquals(List.of(COMPAT + "FrameworkCompat.getPlayer(Ljava/lang/Object;)Lnet/minecraft/server/level/ServerPlayer;"),
                migrated(INVOKEVIRTUAL, NET + "MessageContext", "getPlayer", "()Lnet/minecraft/server/level/ServerPlayer;", false));
    }

    @Test
    void aLocationTakesTheServersLevel() {
        assertEquals(List.of(COMPAT + "FrameworkCompat.serverLevel(Lnet/minecraft/world/level/Level;)Lnet/minecraft/server/level/ServerLevel;",
                NET + "LevelLocation.create(Lnet/minecraft/server/level/ServerLevel;DDDD)L" + NET + "LevelLocation;"),
                migrated(INVOKESTATIC, NET + "LevelLocation", "create", "(Lnet/minecraft/world/level/Level;DDDD)L" + NET + "LevelLocation;", false));
    }
}

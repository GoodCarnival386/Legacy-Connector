package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Overrides legacy mods have that 1.21.1 never calls, found by counting overrides in real jars against 1.21.1's members and the bridge rows: each gets the
 * 1.21.1-shaped method, which calls the mod's.
 */
class DeadOverrides1201Test implements Opcodes {
    private static final String STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String LEVEL = "Lnet/minecraft/world/level/Level;";
    private static final String LIST = "Lnet/minecraft/nbt/ListTag;";
    private static final String PROVIDER = "Lnet/minecraft/core/HolderLookup$Provider;";
    private static final String BLOCK = "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;";

    private static void bridged(String owner, String name, String desc, String newName, String newDesc) {
        bridged(Mc1201Tables.get(), owner, name, desc, newName, newDesc);
    }

    private static void bridged(Mc1201Tables tables, String owner, String name, String desc, String newName, String newDesc) {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "test/Mod_" + name;
        node.superName = owner;
        MethodNode old = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        Type ret = Type.getReturnType(desc);
        if (ret.getSort() == Type.VOID) old.instructions.add(new InsnNode(RETURN));
        else {
            old.instructions.add(new InsnNode(ret.getSort() == Type.BOOLEAN ? ICONST_0 : ACONST_NULL));
            old.instructions.add(new InsnNode(ret.getOpcode(IRETURN)));
        }
        node.methods.add(old);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, tables);
        MethodNode bridge = node.methods.stream().filter(m -> m.name.equals(newName) && m.desc.equals(newDesc)).findFirst().orElse(null);
        assertNotNull(bridge, newName + newDesc + " must be bridged");
        MethodInsnNode called = null;
        for (AbstractInsnNode in : bridge.instructions) {
            if (in instanceof MethodInsnNode c && c.owner.equals(node.name)) called = c;
        }
        assertNotNull(called, "the bridge must call the mod's " + name);
        assertEquals(name + desc, called.name + called.desc);
    }

    @Test
    void aContainersOwnSaveAndLoad() {
        bridged("net/minecraft/world/SimpleContainer", "createTag", "()" + LIST, "createTag", "(" + PROVIDER + ")" + LIST);
        bridged("net/minecraft/world/SimpleContainer", "fromTag", "(" + LIST + ")V", "fromTag", "(" + LIST + PROVIDER + ")V");
    }

    @Test
    void forgesIsBedWithAnyEntity() {
        bridged("net/minecraft/world/level/block/Block", "isBed", "(" + BLOCK + "Lnet/minecraft/world/entity/Entity;)Z", "isBed",
                "(" + BLOCK + "Lnet/minecraft/world/entity/LivingEntity;)Z");
    }

    @Test
    void reassessTameGoals() {
        bridged("net/minecraft/world/entity/TamableAnimal", "reassessTameGoals", "()V", "applyTamingSideEffects", "()V");
    }

    @Test
    void forgesInventoryTickOfAPlayersSlot() {
        bridged("net/minecraft/world/item/Item", "onInventoryTick", "(" + STACK + LEVEL + "Lnet/minecraft/world/entity/player/Player;II)V", "inventoryTick",
                "(" + STACK + LEVEL + "Lnet/minecraft/world/entity/Entity;IZ)V");
    }

    @Test
    void aBrainsOwnAddActivity() {
        String desc = "(Lnet/minecraft/world/entity/schedule/Activity;Lcom/google/common/collect/ImmutableList;Ljava/util/Set;)V";
        bridged("net/minecraft/world/entity/ai/Brain", "addActivity", desc, "addActivityWithConditions", desc);
    }

    @Test
    void aFakePlayersSendWithNettysListener() {
        String packet = "(Lnet/minecraft/network/protocol/Packet;";
        for (String owner : new String[] {"net/minecraft/server/network/ServerGamePacketListenerImpl", "net/minecraft/network/Connection"}) {
            bridged(Mc1201Tables.forSource("1.18.2"), owner, "send", packet + "Lio/netty/util/concurrent/GenericFutureListener;)V", "send",
                    packet + "Lnet/minecraft/network/PacketSendListener;)V");
        }
    }
}

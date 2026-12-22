package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The hooks older mods override in a shape 1.12 no longer calls: without a block state, with a Block, with a narrower type, without a slot. */
class BridgeMethodsStatelessTest implements Opcodes {
    private static final String P = "legacyconnector/v1_12_2/net/minecraft/";
    private static final String BLOCK = P + "block/Block", ITEM = P + "item/Item", STACK = P + "item/ItemStack";
    private static final String STATE = P + "block/state/IBlockState", WORLD = P + "world/World", ACCESS = P + "world/IBlockAccess";
    private static final String POS = P + "util/math/BlockPos", PLAYER = P + "entity/player/EntityPlayer", LIVING = P + "entity/EntityLivingBase";
    private static final String SLOT = P + "inventory/EntityEquipmentSlot", MAP = "com/google/common/collect/Multimap";

    private static String l(String c) {
        return "L" + c + ";";
    }

    private static Hierarchy hierarchy() {
        Map<String, ClassInfo> shim = new HashMap<>();
        for (String c : List.of(BLOCK, ITEM, STACK, STATE, WORLD, ACCESS, POS, PLAYER, LIVING, SLOT)) shim.put(c, new ClassInfo(c, "java/lang/Object", List.of(), ACC_PUBLIC));
        shim.put("java/lang/Object", new ClassInfo("java/lang/Object", null, List.of(), ACC_PUBLIC));
        return new Hierarchy(new ShimIndex(shim), null, Map.of(), LegacyVersion.V1_8_9);
    }

    private static ClassNode mod(Hierarchy h, String sup, String name, String desc, AbstractInsnNode... body) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = ACC_PUBLIC;
        n.name = "mod/Thing";
        n.superName = sup;
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        for (AbstractInsnNode i : body) m.instructions.add(i);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 8;
        m.maxStack = 8;
        n.methods.add(m);
        h.addLocal(ClassInfo.of(n));
        return n;
    }

    private static MethodNode find(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    private static List<String> ops(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode c) out.add(c.getOpcode() + " " + c.name + c.desc);
            else if (i instanceof FieldInsnNode f) out.add(f.getOpcode() + " " + f.name);
            else if (i instanceof TypeInsnNode t && t.getOpcode() == INSTANCEOF) out.add("instanceof " + t.desc);
        }
        return out;
    }

    @Test
    void aStatelessHookGetsTheShapeWithAStateAndItsSuperCallPassesTheDefaultState() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, BLOCK, "canProvidePower", "()Z", new VarInsnNode(ALOAD, 0),
                new MethodInsnNode(INVOKESPECIAL, BLOCK, "canProvidePower", "()Z", false), new InsnNode(POP));
        assertEquals(2, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        String now = "(" + l(STATE) + ")Z";
        assertEquals(List.of(INVOKEVIRTUAL + " canProvidePower()Z"), ops(find(n, "canProvidePower", now)));
        assertEquals(List.of(INVOKEVIRTUAL + " getDefaultState()" + l(STATE), INVOKESPECIAL + " canProvidePower" + now), ops(find(n, "canProvidePower", "()Z")));
    }

    @Test
    void anItemHookThatTookTheBlockReadsItFromTheState() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "getDestroySpeed", "(" + l(STACK) + l(BLOCK) + ")F");
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        MethodNode b = find(n, "getDestroySpeed", "(" + l(STACK) + l(STATE) + ")F");
        assertNotNull(b);
        assertEquals(List.of(INVOKEINTERFACE + " getBlock()" + l(BLOCK), INVOKEVIRTUAL + " getDestroySpeed(" + l(STACK) + l(BLOCK) + ")F"), ops(b));
    }

    @Test
    void aHookThatTookThePlayerLeavesOtherEntitiesToTheShim() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "onUsingTick", "(" + l(STACK) + l(PLAYER) + "I)V");
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        String now = "(" + l(STACK) + l(LIVING) + "I)V";
        assertEquals(List.of("instanceof " + PLAYER, INVOKESPECIAL + " onUsingTick" + now, INVOKEVIRTUAL + " onUsingTick(" + l(STACK) + l(PLAYER) + "I)V"),
                ops(find(n, "onUsingTick", now)));
    }

    @Test
    void modifiersWithoutASlotCountInOneSlotOnly() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, ITEM, "getItemAttributeModifiers", "()" + l(MAP));
        assertEquals(1, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        String now = "(" + l(SLOT) + ")" + l(MAP);
        assertEquals(List.of(INVOKESTATIC + " modifiersApply(Ljava/lang/Object;Ljava/lang/Object;)Z", INVOKESPECIAL + " getItemAttributeModifiers" + now,
                INVOKEVIRTUAL + " getItemAttributeModifiers()" + l(MAP)), ops(find(n, "getItemAttributeModifiers", now)));
    }

    @Test
    void aClassThatDoesNotOverrideGetsNothing() {
        Hierarchy h = hierarchy();
        ClassNode n = mod(h, BLOCK, "helper", "()V");
        assertEquals(0, BridgeMethods.apply(n, h, LegacyVersion.V1_8_9));
        assertEquals(1, n.methods.size());
    }
}

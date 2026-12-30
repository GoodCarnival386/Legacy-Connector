package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

class CoremodClassSwapsTest {
    private static final String CTOR = "(Lnet/minecraft/server/MinecraftServer;)V";

    private static ClassNode list(String constructed) {
        ClassNode c = new ClassNode();
        c.name = "net/minecraft/server/management/PlayerList";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "createPlayerForUser", "()Lnet/minecraft/entity/player/EntityPlayerMP;", null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, constructed));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, constructed, "<init>", CTOR, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(m);
        return c;
    }

    @Test
    void aConstructedMinecraftClassReplacedByAModClassIsASwap() {
        var swaps = CoremodClassSwaps.find(list("net/minecraft/entity/player/EntityPlayerMP"), list("mod/GCEntityPlayerMP"));
        assertEquals(1, swaps.size());
        var swap = swaps.get(0);
        assertEquals("new", swap.kind());
        assertEquals("net/minecraft/entity/player/EntityPlayerMP", swap.vanilla());
        assertEquals("mod/GCEntityPlayerMP", swap.mod());
        assertEquals(CTOR, swap.ctorDesc());
        assertTrue(swap.site().startsWith("net/minecraft/server/management/PlayerList.createPlayerForUser"));
    }

    @Test
    void anUnchangedMethodAndAnAddedConstructionAreNoSwap() {
        assertEquals(List.of(), CoremodClassSwaps.find(list("net/minecraft/entity/player/EntityPlayerMP"), list("net/minecraft/entity/player/EntityPlayerMP")));
        ClassNode after = list("net/minecraft/entity/player/EntityPlayerMP");
        MethodNode m = after.methods.get(0);
        m.instructions.insert(new TypeInsnNode(Opcodes.NEW, "mod/Extra"));
        m.instructions.insert(new MethodInsnNode(Opcodes.INVOKESPECIAL, "mod/Extra", "<init>", CTOR, false));
        assertEquals(List.of(), CoremodClassSwaps.find(list("net/minecraft/entity/player/EntityPlayerMP"), after));
    }

    /** {@code registerItems}: addObject(349, "fish", new raw(false).setUnlocalizedName("fish")), then "cooked_fished" with true. */
    private static ClassNode registry(String raw) {
        ClassNode c = new ClassNode();
        c.name = "net/minecraft/item/Item";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "func_150900_l", "()V", null, null);
        for (String[] item : new String[][] {{"fish", raw}, {"cooked_fished", "net/minecraft/item/ItemFishFood"}}) {
            m.instructions.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.SIPUSH, 349));
            m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(item[0]));
            m.instructions.add(new TypeInsnNode(Opcodes.NEW, item[1]));
            m.instructions.add(new InsnNode(Opcodes.DUP));
            m.instructions.add(new InsnNode(item[0].equals("fish") ? Opcodes.ICONST_0 : Opcodes.ICONST_1));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, item[1], "<init>", "(Z)V", false));
            m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode("a name"));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/item/Item", "func_77655_b", "(Ljava/lang/String;)Lnet/minecraft/item/Item;", false));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/item/Item", "add", "(ILjava/lang/String;Lnet/minecraft/item/Item;)V", false));
        }
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
        return c;
    }

    @Test
    void anItemOfTheGameMadeAsAModsClassIsListedByItsNameWithItsArguments() {
        String shim = "net/minecraft/item/ItemFishFood";
        assertEquals(List.of(new CoremodClassSwaps.Swap("item", shim, "mod/Fish", "fish", "(Z)V 0")), CoremodClassSwaps.items(registry(shim), registry("mod/Fish")));
        assertEquals(List.of(), CoremodClassSwaps.items(registry(shim), registry(shim)));
    }

    @Test
    void aSuperclassOutsideMinecraftIsASwap() {
        ClassNode before = new ClassNode();
        before.name = "net/minecraft/client/entity/EntityPlayerSP";
        before.superName = "net/minecraft/client/entity/AbstractClientPlayer";
        ClassNode after = new ClassNode();
        after.name = before.name;
        after.superName = "mod/MiddlePlayer";
        var swaps = CoremodClassSwaps.find(before, after);
        assertEquals(1, swaps.size());
        assertEquals("super", swaps.get(0).kind());
    }
}

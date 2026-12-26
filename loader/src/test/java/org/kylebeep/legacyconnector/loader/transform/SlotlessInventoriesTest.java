package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** {@link SlotlessInventories}: a tile entity that can hold nothing has no slots, so an insertion loop around it ends. */
class SlotlessInventoriesTest implements Opcodes {
    private static ClassNode tile(LegacyVersion v, String name, String parent, int slots, int limit, boolean stores) {
        String mc = v.linkPrefix() + "net/minecraft/", stack = "L" + mc + "item/ItemStack;";
        ClassNode c = new ClassNode();
        c.version = V1_6;
        c.access = ACC_PUBLIC;
        c.name = name;
        c.superName = parent != null ? parent : mc + "tileentity/TileEntity";
        c.interfaces.add(mc + "inventory/IInventory");
        number(c, "getSizeInventory", "()I", slots);
        number(c, "getInventoryStackLimit", "()I", limit);
        MethodNode get = new MethodNode(ACC_PUBLIC, "getStackInSlot", "(I)" + stack, null, null);
        if (v == LegacyVersion.V1_12_2) get.visitFieldInsn(GETSTATIC, mc + "item/ItemStack", "EMPTY", stack);
        else get.visitInsn(ACONST_NULL);
        get.visitInsn(ARETURN);
        c.methods.add(get);
        MethodNode set = new MethodNode(ACC_PUBLIC, "setInventorySlotContents", "(I" + stack + ")V", null, null);
        if (stores) {
            set.visitVarInsn(ALOAD, 2);
            set.visitInsn(POP);
        }
        set.visitInsn(RETURN);
        c.methods.add(set);
        return c;
    }

    private static void number(ClassNode c, String name, String desc, int n) {
        MethodNode m = new MethodNode(ACC_PUBLIC, name, desc, null, null);
        m.visitIntInsn(BIPUSH, n);
        m.visitInsn(IRETURN);
        m.visitMaxs(1, 2);
        c.methods.add(m);
    }

    private static int size(ClassNode c, String name) {
        for (MethodNode m : c.methods) {
            if (m.name.equals(name)) return m.instructions.getFirst().getOpcode() == ICONST_0 ? 0 : ((org.objectweb.asm.tree.IntInsnNode) m.instructions.getFirst()).operand;
        }
        return -1;
    }

    private static Hierarchy knowing(ClassNode... nodes) {
        Hierarchy h = new Hierarchy(ShimIndex.empty(), SlotlessInventoriesTest.class.getClassLoader());
        for (ClassNode n : nodes) h.addLocal(ClassInfo.of(n));
        return h;
    }

    @Test
    void aTileThatHoldsNothingHasNoSlots() {
        for (LegacyVersion v : new LegacyVersion[] {LegacyVersion.V1_4_7, LegacyVersion.V1_5_2, LegacyVersion.V1_6_4, LegacyVersion.V1_7_10, LegacyVersion.V1_12_2}) {
            ClassNode c = tile(v, "mod/TileGenerator", null, 4, 0, false);
            number(c, "getSizeInventorySide", "(L" + v.linkPrefix() + "net/minecraftforge/common/util/ForgeDirection;)I", 4);
            assertEquals(1, SlotlessInventories.apply(c, knowing(c), v), v.id());
            assertEquals(0, size(c, "getSizeInventory"), v.id());
            assertEquals(0, size(c, "getSizeInventorySide"), v.id());
            c.accept(new ClassWriter(0));
        }
    }

    @Test
    void anInventoryThatMayHoldSomethingKeepsItsSlots() {
        LegacyVersion v = LegacyVersion.V1_4_7;
        ClassNode takes = tile(v, "mod/TileVoid", null, 1, 64, false);
        assertEquals(0, SlotlessInventories.apply(takes, knowing(takes), v), "a slot that takes items and destroys them is a trash can");
        ClassNode stores = tile(v, "mod/TileSpecial", null, 1, 0, true);
        assertEquals(0, SlotlessInventories.apply(stores, knowing(stores), v), "the mod does something with what is put in");
        ClassNode none = tile(v, "mod/TileNone", null, 0, 0, false);
        assertEquals(0, SlotlessInventories.apply(none, knowing(none), v), "says it already");
        ClassNode base = tile(v, "mod/TileBase", null, 4, 0, false), chest = tile(v, "mod/TileChest", "mod/TileBase", 4, 64, false);
        assertEquals(0, SlotlessInventories.apply(base, knowing(base, chest), v), "a class below it has real slots");
        assertEquals(4, size(base, "getSizeInventory"));
    }

    /** 1.13.2 to 1.20.1: the game's own names. */
    @Test
    void inPlace() {
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "mod/GeneratorBlockEntity";
        c.superName = "net/minecraft/world/level/block/entity/BlockEntity";
        c.interfaces.add("net/minecraft/world/Container");
        number(c, "getContainerSize", "()I", 4);
        number(c, "getMaxStackSize", "()I", 0);
        MethodNode get = new MethodNode(ACC_PUBLIC, "getItem", "(I)" + stack, null, null);
        get.visitFieldInsn(GETSTATIC, "net/minecraft/world/item/ItemStack", "EMPTY", stack);
        get.visitInsn(ARETURN);
        c.methods.add(get);
        MethodNode set = new MethodNode(ACC_PUBLIC, "setItem", "(I" + stack + ")V", null, null);
        set.visitInsn(RETURN);
        c.methods.add(set);
        java.util.function.BiPredicate<String, String> above = (name, up) -> up.equals(c.superName) || c.interfaces.contains(up);
        assertEquals(0, SlotlessInventories.applyInPlace(c, above, name -> true), "a class below it may have real slots");
        assertEquals(0, SlotlessInventories.applyInPlace(c, (name, up) -> false, name -> false), "not a block entity");
        assertEquals(4, size(c, "getContainerSize"));
        assertEquals(1, SlotlessInventories.applyInPlace(c, above, name -> false));
        assertEquals(0, size(c, "getContainerSize"));
        assertEquals(0, SlotlessInventories.applyInPlace(c, above, name -> false), "once");
    }

    @Test
    void onlyTileEntities() {
        ClassNode c = tile(LegacyVersion.V1_7_10, "mod/Fake", "java/lang/Object", 9, 0, false);
        assertEquals(0, SlotlessInventories.apply(c, knowing(c), LegacyVersion.V1_7_10), "a stand-in inventory of a screen");
    }
}

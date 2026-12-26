package org.kylebeep.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A mod of 1.8.9 to 1.10.2 keeps a stack of size 0 as the kind of thing it stores (Storage Drawers' drawers). */
class KeptZeroSizeStacks1102Test {
    @BeforeAll static void start() throws ReflectiveOperationException {
        ZeroSizeStacks1102Test.start();
    }

    private static ItemStack stack(Item item, int size) {
        ItemStack stack = new ItemStack(item, size, 3);
        stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setString("k", "v");
        return stack;
    }

    @Test void theKindOfAStoreIsFilledAndEmptied() {
        Item item = new Item();
        ItemStack held = stack(item, 5);
        ItemStack proto = Redirects1102.copy(held);
        Redirects1102.setStackSize(proto, 0);
        assertSame(proto, Redirects1102.own(proto));
        assertSame(item, Redirects1102.getItem(proto));
        assertTrue(Redirects1102.isItemEqual(proto, held));
        assertTrue(Redirects1102.isItemEqual(held, proto));
        assertTrue(Redirects1102.areItemStackTagsEqual(proto, held));
        assertFalse(Redirects1102.areItemStacksEqual(proto, held), "another size");
        assertFalse(Redirects1102.isItemEqual(proto, new ItemStack(item, 5, 4)));
        Redirects1102.setStackSize(proto, 5);
        assertEquals(5, proto.getCount());
        Redirects1102.setStackSize(proto, 0);
        ItemStack again = Redirects1102.copy(proto);
        assertSame(item, Redirects1102.getItem(again));
        assertEquals(3, again.getMetadata());
        assertEquals("v", again.getTagCompound().getString("k"));
        assertTrue(Redirects1102.areItemStacksEqual(proto, again));
        assertEquals(1, Redirects1102.drawn(proto).getCount());
        assertEquals(0, proto.getCount());
        assertTrue(proto.copy().isEmpty(), "nothing for the newer versions, until its count is set");
    }

    @Test void aSplitLeavesTheItem() {
        ItemStack stack = stack(new Item(), 3);
        ItemStack all = Redirects1102.splitStack(stack, 8);
        assertEquals(3, all.getCount());
        assertEquals(0, stack.getCount());
        ItemStack none = Redirects1102.splitStack(stack, 1);
        assertSame(Redirects1102.getItem(stack), Redirects1102.getItem(none));
        assertEquals(0, none.getCount());
        assertEquals(0, ItemStack.EMPTY.getCount());
    }

    @Test void aStackWithoutAnItemHasNone() {
        ItemStack nothing = new ItemStack((Item) null);
        assertSame(nothing, Redirects1102.own(nothing));
        assertNull(Redirects1102.getItem(nothing));
        assertNull(Redirects1102.noAir(Items.AIR));
        assertNull(Redirects1102.own(ItemStack.EMPTY));
        assertNull(Redirects1102.asked(nothing));
        assertSame(ItemStack.EMPTY, Redirects1102.drawn(null));
        assertFalse(Redirects1102.isItemEqual(nothing, null));
        assertTrue(Redirects1102.areItemStacksEqual(null, null));
        assertNull(Redirects1102.copyItemStack(null));
        assertEquals(0, Item.getIdFromItem(null));
    }
}

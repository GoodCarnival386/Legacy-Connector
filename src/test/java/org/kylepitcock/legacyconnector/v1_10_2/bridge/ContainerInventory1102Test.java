package org.kylepitcock.legacyconnector.v1_10_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.CountingInventory;
import testmod1122.SlotsContainer;

/** {@code Container.getInventory()} up to 1.10.2: a new list of the slots' stacks, null for an empty slot. */
class ContainerInventory1102Test {
    @BeforeAll
    static void boot() {
        org.kylepitcock.legacyconnector.GameForTests.boot();
    }

    @Test
    void theListIsTheMods() {
        SlotsContainer container = new SlotsContainer();
        assertEquals(0, Redirects1102.containerInventory(container).size(), "no slot yet: the index of the next one");
        CountingInventory chest = new CountingInventory(3);
        ItemStack stick = new ItemStack(Item.getByNameOrId("minecraft:stick"));
        chest.setInventorySlotContents(1, stick);
        container.show(chest);
        List<ItemStack> list = Redirects1102.containerInventory(container);
        assertEquals(3, list.size());
        assertNull(list.get(0));
        assertSame(stick, list.get(1));
        assertNull(list.get(2));
        list.set(1, null);
        assertSame(stick, chest.getStackInSlot(1));
        assertNotSame(list, Redirects1102.containerInventory(container));
    }
}

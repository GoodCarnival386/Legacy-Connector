package org.kylebeep.legacyconnector.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class OldBookEditsTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void editsAndSignsTheExactHeldBookEvenWhenBothHandsHoldOne() {
        var inventory = new Inventory(null);
        inventory.selected = 4;
        var main = new ItemStack(Items.WRITABLE_BOOK);
        var offhand = main.copy();
        inventory.setItem(inventory.selected, main);
        inventory.setItem(Inventory.SLOT_OFFHAND, offhand);
        var pages = List.of("page one");

        assertEquals(InteractionHand.OFF_HAND, OldBookEdits.handOf(inventory, offhand));
        var edit = OldBookEdits.heldPacket(inventory, offhand, pages, null);
        assertEquals(Inventory.SLOT_OFFHAND, edit.slot());
        assertEquals(pages, edit.pages());
        assertEquals(Inventory.SLOT_OFFHAND, OldBookEdits.heldPacket(inventory, offhand, pages, "title").slot());
        assertEquals(4, OldBookEdits.heldPacket(inventory, main, pages, null).slot());

        inventory.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
        assertNull(OldBookEdits.heldPacket(inventory, offhand, pages, null));
    }
}
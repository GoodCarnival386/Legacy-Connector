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
        var edit = OldBookEdits.heldPacket(inventory, offhand, null, pages, null);
        assertEquals(Inventory.SLOT_OFFHAND, edit.slot());
        assertEquals(pages, edit.pages());
        assertEquals(Inventory.SLOT_OFFHAND, OldBookEdits.heldPacket(inventory, offhand, null, pages, "title").slot());
        assertEquals(4, OldBookEdits.heldPacket(inventory, main, null, pages, null).slot());

        inventory.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
        assertNull(OldBookEdits.heldPacket(inventory, offhand, InteractionHand.OFF_HAND, pages, null), "the book was put away: the other one is not written over");
    }

    @Test
    void aSlotSentAgainWhileTheScreenIsOpenKeepsTheEdit() {
        var inventory = new Inventory(null);
        inventory.selected = 4;
        var opened = new ItemStack(Items.WRITABLE_BOOK);
        for (var hand : InteractionHand.values()) {
            int slot = hand == InteractionHand.OFF_HAND ? Inventory.SLOT_OFFHAND : 4;
            inventory.setItem(4, new ItemStack(Items.WRITABLE_BOOK));
            inventory.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.WRITABLE_BOOK));
            inventory.setItem(slot, opened);
            assertEquals(hand, OldBookEdits.handOf(inventory, opened));
            inventory.setItem(slot, opened.copy()); // what the client does with the server's update of the slot
            assertNull(OldBookEdits.handOf(inventory, opened));
            assertEquals(slot, OldBookEdits.heldPacket(inventory, opened, hand, List.of("kept"), null).slot());
            inventory.setItem(slot, new ItemStack(Items.STICK));
            assertNull(OldBookEdits.heldPacket(inventory, opened, hand, List.of("kept"), null));
        }
    }

    @Test
    void aCopyIsWrittenToTheHeldBookAndAnotherItemNowhere() {
        var inventory = new Inventory(null);
        inventory.selected = 4;
        var copy = new ItemStack(Items.WRITABLE_BOOK);
        assertNull(OldBookEdits.heldPacket(inventory, copy, null, List.of("text"), null));
        inventory.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.WRITABLE_BOOK));
        assertEquals(Inventory.SLOT_OFFHAND, OldBookEdits.heldPacket(inventory, copy, null, List.of("text"), null).slot());
        inventory.setItem(4, new ItemStack(Items.WRITABLE_BOOK));
        assertEquals(4, OldBookEdits.heldPacket(inventory, copy, null, List.of("text"), null).slot());
        assertNull(OldBookEdits.heldPacket(inventory, new ItemStack(Items.STICK), null, List.of("text"), null));
    }
}
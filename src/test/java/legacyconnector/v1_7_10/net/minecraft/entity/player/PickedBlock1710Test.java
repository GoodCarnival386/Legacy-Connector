package legacyconnector.v1_7_10.net.minecraft.entity.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.7.10's creative pick with a full hotbar: a plain tool in the hand stays, anything else gives way. */
class PickedBlock1710Test {
    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static ItemStack stack(net.minecraft.world.item.Item item, int count) {
        return ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(item, count));
    }

    /** Slot 0 is selected and holds the stack, the rest of the hotbar holds sticks. */
    private static InventoryPlayer holding(ItemStack held) {
        InventoryPlayer inventory = new InventoryPlayer(null);
        for (int i = 1; i < 9; i++) inventory.setInventorySlotContents(i, stack(Items.STICK, 1));
        inventory.setInventorySlotContents(0, held);
        return inventory;
    }

    @Test
    void aPlainToolInTheHandStays() {
        var inventory = holding(stack(Items.DIAMOND_PICKAXE, 1));
        Item pick = inventory.getStackInSlot(0).getItem();
        inventory.setCurrentItem(stack(Items.APPLE, 1).getItem(), 0, true, true);
        assertSame(pick, inventory.getStackInSlot(0).getItem());
    }

    @Test
    void anythingElseIsTradedWithTheSlotThatHasTheItem() {
        var inventory = holding(stack(Items.BREAD, 3));
        inventory.setInventorySlotContents(20, stack(Items.APPLE, 7));
        Item apple = inventory.getStackInSlot(20).getItem(), bread = inventory.getStackInSlot(0).getItem();
        inventory.setCurrentItem(apple, 0, true, true);
        assertSame(apple, inventory.getStackInSlot(0).getItem());
        assertEquals(7, ItemStack.mcc$get$stackSize(inventory.getStackInSlot(0)));
        assertSame(bread, inventory.getStackInSlot(20).getItem());
    }

    /** The selected slot has the item already: a new stack of the same size takes its place, without the old one's data. */
    @Test
    void theSelectedStackIsMadeAnew() {
        var held = stack(Items.APPLE, 5);
        held.setStackDisplayName("mine");
        var inventory = holding(held);
        inventory.func_70439_a(held.getItem(), 0);
        assertEquals(5, ItemStack.mcc$get$stackSize(inventory.getStackInSlot(0)));
        assertEquals(false, inventory.getStackInSlot(0).hasDisplayName());
    }
}

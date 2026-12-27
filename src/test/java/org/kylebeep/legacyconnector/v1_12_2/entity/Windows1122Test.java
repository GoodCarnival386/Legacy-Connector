package org.kylebeep.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BrewingStandMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.gui.LegacyInventory1122;

/** Which window a mod's inventory opens: by its GUI id as {@code EntityPlayerSP.displayGUIChest} chose it, with as many slots as {@code ContainerChest} made. */
class Windows1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.living();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final class Box extends InventoryBasic {
        private Box(int slots) {
            super("box", false, slots);
        }

        @Override
        public int getField(int id) {
            return 10 + id;
        }
    }

    private static AbstractContainerMenu open(String id, int slots) throws ReflectiveOperationException {
        var player = Allocated.of(ServerPlayer.class);
        Allocated.set(player, Entity.class, "level", BlocksLevel.of(Map.of()).withWorldData().withServer());
        var box = new Box(slots);
        return Windows1122.window(id, box, LegacyInventory1122.of(box), null).createMenu(1, new Inventory(player), player);
    }

    /** Scape and Run Parasites' cyst: 40 slots under an id of its own. */
    @Test
    void anIdOfItsOwnIsAChestOfItsFullRows() throws ReflectiveOperationException {
        assertEquals(4, assertInstanceOf(ChestMenu.class, open("mod:box", 40)).getRowCount());
        assertEquals(3, assertInstanceOf(ChestMenu.class, open("minecraft:chest", 27)).getRowCount());
        assertEquals(6, assertInstanceOf(ChestMenu.class, open("mod:box", 80)).getRowCount());
        assertEquals(1, assertInstanceOf(ChestMenu.class, open("mod:box", 3)).getRowCount());
    }

    private static legacyconnector.v1_12_2.net.minecraft.item.ItemStack stone(int count) {
        return org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE, count));
    }

    /** Thaumcraft's hungry chest: 40 shift-clicked onto 40 that lie there fill that stack and the next place; 1.12.2 changed the count of the stack in the slot. */
    @Test
    void whatIsMergedIntoAStackThatLiesThereStays() throws ReflectiveOperationException {
        var player = Allocated.of(ServerPlayer.class);
        Allocated.set(player, Entity.class, "level", BlocksLevel.of(Map.of()).withWorldData().withServer());
        var box = new Box(27);
        var lying = stone(40);
        box.setInventorySlotContents(0, lying);
        var inventory = new Inventory(player);
        inventory.items.set(9, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE, 40)); // the first place under the chest's
        var menu = Windows1122.window("mod:box", box, LegacyInventory1122.of(box), null).createMenu(1, inventory, player);
        menu.quickMoveStack(player, 27);
        assertTrue(inventory.items.get(9).isEmpty());
        assertSame(lying, box.getStackInSlot(0));
        assertEquals(64, box.getStackInSlot(0).getCount());
        assertEquals(16, box.getStackInSlot(1).getCount());
        assertEquals(64, menu.slots.get(0).getItem().getCount());
        menu.quickMoveStack(player, 0);
        assertTrue(box.getStackInSlot(0).isEmpty());
        assertEquals(16, box.getStackInSlot(1).getCount());
        assertEquals(64, inventory.items.stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum());
    }

    /** A count goes back once, and never over what the mod did to the slot meanwhile. */
    @Test
    void theModsOwnChangesStand() {
        var box = new Box(3);
        box.setInventorySlotContents(0, stone(10));
        box.setInventorySlotContents(1, stone(10));
        var view = LegacyInventory1122.of(box);
        view.getItem(0).grow(5);
        assertEquals(15, view.getItem(0).getCount(), "read again before anything was said");
        view.getItem(0).shrink(15);
        view.setChanged();
        assertTrue(box.getStackInSlot(0).isEmpty());
        var counted = view.getItem(1);
        box.getStackInSlot(1).setCount(3);
        counted.grow(1);
        view.setChanged();
        assertEquals(3, box.getStackInSlot(1).getCount(), "the mod counted itself");
        var gone = view.getItem(1);
        box.setInventorySlotContents(1, stone(7));
        gone.grow(1);
        view.setChanged();
        assertEquals(7, box.getStackInSlot(1).getCount(), "another stack lies there");
        var taken = view.getItem(1);
        assertEquals(7, view.removeItem(1, 7).getCount());
        taken.grow(1);
        view.setChanged();
        assertTrue(box.getStackInSlot(1).isEmpty());
    }

    @Test
    void theGamesIdsHaveTheirOwnWindows() throws ReflectiveOperationException {
        assertInstanceOf(DispenserMenu.class, open("minecraft:dispenser", 9));
        assertInstanceOf(DispenserMenu.class, open("minecraft:dropper", 9));
        assertInstanceOf(HopperMenu.class, open("minecraft:hopper", 5));
        assertInstanceOf(ShulkerBoxMenu.class, open("minecraft:shulker_box", 27));
        assertEquals(10, assertInstanceOf(BrewingStandMenu.class, open("minecraft:brewing_stand", 5)).getBrewingTicks());
        assertEquals(11, ((BrewingStandMenu) open("minecraft:brewing_stand", 5)).getFuel());
    }

    @Test
    void aFurnaceShowsItsFireAndNothingGoesIntoItsOutput() throws ReflectiveOperationException {
        var menu = assertInstanceOf(FurnaceMenu.class, open("minecraft:furnace", 3));
        assertTrue(menu.isLit());
        assertEquals(12.0F / 13.0F, menu.getBurnProgress(), 1.0E-6F);
        assertEquals(2, menu.slots.get(2).index);
        assertEquals(2, menu.slots.get(2).getContainerSlot());
        assertFalse(menu.slots.get(2).mayPlace(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT)));
        assertEquals(39, menu.slots.size());
    }
}

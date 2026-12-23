package org.kylebeep.legacyconnector.v1_12_2.gui;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBrewingStand;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * The game's open brewing stand as 1.12.2's {@link ContainerBrewingStand} (mods look for that class in {@code openContainer} and read its inventory): the
 * game's slots, clicks and rules, the 1.12.2 type.
 */
public class ModernBrewingContainer1122 extends ContainerBrewingStand implements ModernMenuView1122 {
    private final AbstractContainerMenu modern;

    ModernBrewingContainer1122(AbstractContainerMenu modern) {
        super(ModernInventory1122.of(modern.slots.get(0).container));
        this.modern = modern;
        this.windowId = modern.containerId;
        mcc$sync();
    }

    @Override
    public AbstractContainerMenu mcc$modern() {
        return modern;
    }

    @Override
    public void mcc$sync() {
        while (inventorySlots.size() < modern.slots.size()) {
            addSlotToContainer(new ModernContainer1122.ViewSlot(modern.slots.get(inventorySlots.size())));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return ModernMenuView1122.canInteract(modern, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        return ModernMenuView1122.transfer(modern, player, index);
    }

    @Override
    public ItemStack slotClick(int slotId, int dragType, ClickType clickType, EntityPlayer player) {
        return ModernMenuView1122.click(this, modern, slotId, dragType, clickType, player);
    }

    @Override
    public void detectAndSendChanges() {
        modern.broadcastChanges();
        if (!listeners.isEmpty()) {
            mcc$sync();
            super.detectAndSendChanges();
        }
    }

    @Override
    public void mcc$tickListeners() {
        if (!listeners.isEmpty()) detectAndSendChanges();
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
    }
}

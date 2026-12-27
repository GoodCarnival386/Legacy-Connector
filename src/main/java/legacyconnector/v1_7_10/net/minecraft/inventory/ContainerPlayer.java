package legacyconnector.v1_7_10.net.minecraft.inventory;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/**
 * The container of a player's own inventory screen ({@code player.inventoryContainer}). Legacy code uses it to
 * force a resync after changing the inventory ({@code detectAndSendChanges}); that maps to the modern menu.
 */
public class ContainerPlayer extends Container {
    public InventoryCrafting craftMatrix = new InventoryCrafting(this, 2, 2);
    public IInventory craftResult = new InventoryCraftResult();
    public boolean isLocalWorld;
    private final EntityPlayer thePlayer;

    /** The layer's view of the player's 1.21 menu, which adds views of that menu's slots. */
    private final boolean mcc$view;

    protected ContainerPlayer(EntityPlayer player, boolean local) {
        this.mcc$view = true;
        this.isLocalWorld = local;
        this.thePlayer = player;
    }

    public ContainerPlayer(InventoryPlayer inventory, boolean local, EntityPlayer player) {
        this.mcc$view = false;
        this.isLocalWorld = local;
        this.thePlayer = player;
        addSlotToContainer(new SlotCrafting(inventory.player, craftMatrix, craftResult, 0, 144, 36));
        for (int row = 0; row < 2; ++row) {
            for (int col = 0; col < 2; ++col) addSlotToContainer(new Slot(craftMatrix, col + row * 2, 88 + col * 18, 26 + row * 18));
        }
        for (int i = 0; i < 4; ++i) {
            final int armor = i;
            addSlotToContainer(new Slot(inventory, inventory.getSizeInventory() - 1 - i, 8, 8 + i * 18) {
                @Override
                public int getSlotStackLimit() {
                    return 1;
                }

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return stack != null && stack.getItem().isValidArmor(stack, armor, thePlayer);
                }

                @Override
                public legacyconnector.v1_7_10.net.minecraft.util.IIcon getBackgroundIconIndex() {
                    return legacyconnector.v1_7_10.net.minecraft.item.ItemArmor.getBackgroundIcon(armor);
                }
            });
        }
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) addSlotToContainer(new Slot(inventory, col + (row + 1) * 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; ++col) addSlotToContainer(new Slot(inventory, col, 8 + col * 18, 142));
        onCraftMatrixChanged(craftMatrix);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }

    @Override
    public void detectAndSendChanges() {
        if (thePlayer != null && thePlayer.mcc$player() != null) thePlayer.mcc$player().inventoryMenu.broadcastChanges();
    }

    @Override
    public void onCraftMatrixChanged(IInventory inventory) {
        if (mcc$view || thePlayer == null) return;
        craftResult.setInventorySlotContents(0, legacyconnector.v1_7_10.net.minecraft.item.crafting.CraftingManager.getInstance().findMatchingRecipe(craftMatrix,
                EntityPlayer.mcc$get$worldObj(thePlayer)));
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (mcc$view) return;
        for (int i = 0; i < 4; ++i) {
            ItemStack stack = craftMatrix.getStackInSlotOnClosing(i);
            if (stack != null) player.dropPlayerItemWithRandomChoice(stack, false);
        }
        craftResult.setInventorySlotContents(0, null);
    }

    /** Shift-click: the result, the grid and worn armour to the inventory, armour to its empty slot, else between inventory and hotbar. */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (mcc$view) return super.transferStackInSlot(player, index);
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!mergeItemStack(stack, 9, 45, true)) return null;
            slot.onSlotChange(stack, copy);
        } else if (index >= 1 && index < 9) {
            if (!mergeItemStack(stack, 9, 45, false)) return null;
        } else if (copy.getItem() instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemArmor armor && !((Slot) inventorySlots.get(5 + armor.armorType)).getHasStack()) {
            if (!mergeItemStack(stack, 5 + armor.armorType, 6 + armor.armorType, false)) return null;
        } else if (index >= 9 && index < 36) {
            if (!mergeItemStack(stack, 36, 45, false)) return null;
        } else if (index >= 36 && index < 45) {
            if (!mergeItemStack(stack, 9, 36, false)) return null;
        } else if (!mergeItemStack(stack, 9, 45, false)) {
            return null;
        }
        if (stack.mcc$count() == 0) slot.putStack(null);
        else slot.onSlotChanged();
        if (stack.mcc$count() == copy.mcc$count()) return null;
        slot.onPickupFromSlot(player, stack);
        return copy;
    }

    @Override
    public boolean func_94530_a(ItemStack stack, Slot slot) {
        return slot.inventory != craftResult && super.func_94530_a(stack, slot);
    }
}

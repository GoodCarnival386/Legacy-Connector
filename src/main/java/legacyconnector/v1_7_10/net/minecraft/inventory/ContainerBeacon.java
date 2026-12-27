package legacyconnector.v1_7_10.net.minecraft.inventory;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBeacon;

/** The beacon container: one payment slot (0), then the player's inventory (1-27) and hotbar (28-36). */
public class ContainerBeacon extends Container {
    private final TileEntityBeacon tileBeacon;
    /** Level, first and second power as they were when the window opened. */
    private int field_82865_g;
    private int field_82867_h;
    private int field_82868_i;

    public ContainerBeacon(InventoryPlayer inventory, TileEntityBeacon beacon) {
        this.tileBeacon = beacon;
        addSlotToContainer(new Slot(beacon, 0, 136, 110) {
            @Override
            public boolean isItemValid(ItemStack stack) {
                return stack != null && stack.getItem() != null && stack.getItem().isBeaconPayment(stack);
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        });
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) addSlotToContainer(new Slot(inventory, col + row * 9 + 9, 36 + col * 18, 137 + row * 18));
        }
        for (int col = 0; col < 9; ++col) addSlotToContainer(new Slot(inventory, col, 36 + col * 18, 195));
        this.field_82865_g = beacon.getLevels();
        this.field_82867_h = beacon.getPrimaryEffect();
        this.field_82868_i = beacon.getSecondaryEffect();
    }

    /** For a view of a modern menu ({@code ModernContainers1710}): no slots of its own. After the public one: a mixin that names only {@code <init>} means the first. */
    protected ContainerBeacon(TileEntityBeacon view) {
        this.tileBeacon = view;
    }

    public TileEntityBeacon func_148327_e() {
        return tileBeacon;
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        crafter.sendProgressBarUpdate(this, 0, field_82865_g);
        crafter.sendProgressBarUpdate(this, 1, field_82867_h);
        crafter.sendProgressBarUpdate(this, 2, field_82868_i);
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id == 0) tileBeacon.func_146005_c(value);
        if (id == 1) tileBeacon.setPrimaryEffect(value);
        if (id == 2) tileBeacon.setSecondaryEffect(value);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tileBeacon.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack copy = null;
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            Slot payment = (Slot) inventorySlots.get(0);
            ItemStack stack = slot.getStack();
            copy = stack.copy();
            if (index == 0) {
                if (!mergeItemStack(stack, 1, 37, true)) return null;
                slot.onSlotChange(stack, copy);
            } else if (!payment.getHasStack() && payment.isItemValid(stack) && stack.mcc$count() == 1) {
                if (!mergeItemStack(stack, 0, 1, false)) return null;
            } else if (index < 28) {
                if (!mergeItemStack(stack, 28, 37, false)) return null;
            } else if (index < 37) {
                if (!mergeItemStack(stack, 1, 28, false)) return null;
            } else if (!mergeItemStack(stack, 1, 37, false)) {
                return null;
            }
            if (stack.mcc$count() == 0) slot.putStack(null);
            else slot.onSlotChanged();
            if (stack.mcc$count() == copy.mcc$count()) return null;
            slot.onPickupFromSlot(player, stack);
        }
        return copy;
    }
}

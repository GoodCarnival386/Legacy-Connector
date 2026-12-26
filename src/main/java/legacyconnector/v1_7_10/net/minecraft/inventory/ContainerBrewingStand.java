package legacyconnector.v1_7_10.net.minecraft.inventory;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemPotion;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.stats.AchievementList;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityBrewingStand;

/**
 * The 1.7.10 brewing stand container: potion slots 0-2, ingredient slot 3, then the player's inventory (4-30) and hotbar (31-39). Mods with
 * their own stands subclass it or replace it after calling the screen's constructor.
 */
public class ContainerBrewingStand extends Container {
    private final TileEntityBrewingStand tileBrewingStand;
    /** The ingredient's slot. */
    private final Slot theSlot;
    private int brewTime;

    public ContainerBrewingStand(InventoryPlayer inventory, TileEntityBrewingStand stand) {
        this.tileBrewingStand = stand;
        addSlotToContainer(new Potion(inventory.player, stand, 0, 56, 46));
        addSlotToContainer(new Potion(inventory.player, stand, 1, 79, 53));
        addSlotToContainer(new Potion(inventory.player, stand, 2, 102, 46));
        this.theSlot = addSlotToContainer(new Ingredient(stand, 3, 79, 17));
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) addSlotToContainer(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; ++col) addSlotToContainer(new Slot(inventory, col, 8 + col * 18, 142));
    }

    /** For a view of a modern menu ({@code ModernContainers1710}): no slots of its own. After the public one: a mixin that names only {@code <init>} means the first. */
    protected ContainerBrewingStand(TileEntityBrewingStand view) {
        this.tileBrewingStand = view;
        this.theSlot = null;
    }

    protected TileEntityBrewingStand mcc$tile() {
        return tileBrewingStand;
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        super.addCraftingToCrafters(crafter);
        crafter.sendProgressBarUpdate(this, 0, tileBrewingStand.getBrewTime());
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int now = tileBrewingStand.getBrewTime();
        if (brewTime != now) for (Object c : crafters) ((ICrafting) c).sendProgressBarUpdate(this, 0, now);
        brewTime = now;
    }

    @Override
    public void updateProgressBar(int id, int value) {
        if (id == 0) tileBrewingStand.func_145938_d(value);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tileBrewingStand.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        ItemStack copy = null;
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot != null && slot.getHasStack()) {
            ItemStack stack = slot.getStack();
            copy = stack.copy();
            if (index < 4) {
                if (!mergeItemStack(stack, 4, 40, true)) return null;
                slot.onSlotChange(stack, copy);
            } else if (!theSlot.getHasStack() && theSlot.isItemValid(stack)) {
                if (!mergeItemStack(stack, 3, 4, false)) return null;
            } else if (Potion.canHoldPotion(copy)) {
                if (!mergeItemStack(stack, 0, 3, false)) return null;
            } else if (index < 31) {
                if (!mergeItemStack(stack, 31, 40, false)) return null;
            } else if (index < 40) {
                if (!mergeItemStack(stack, 4, 31, false)) return null;
            } else if (!mergeItemStack(stack, 4, 40, false)) { // a slot a mod added behind the player's
                return null;
            }
            if (stack.mcc$count() == 0) slot.putStack(null);
            else slot.onSlotChanged();
            if (stack.mcc$count() == copy.mcc$count()) return null;
            slot.onPickupFromSlot(player, stack);
        }
        return copy;
    }

    /** Takes what the ingredient's item says is one. */
    static class Ingredient extends Slot {
        public Ingredient(IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return stack != null && stack.getItem().isPotionIngredient(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 64;
        }
    }

    /** Holds one potion or glass bottle. */
    static class Potion extends Slot {
        private final EntityPlayer player;

        public Potion(EntityPlayer player, IInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
            this.player = player;
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return canHoldPotion(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }

        @Override
        public void onPickupFromSlot(EntityPlayer taker, ItemStack stack) {
            if (stack.getItem() instanceof ItemPotion && stack.getItemDamage() > 0) player.addStat(AchievementList.potion, 1);
            super.onPickupFromSlot(taker, stack);
        }

        public static boolean canHoldPotion(ItemStack stack) {
            return stack != null && (stack.getItem() instanceof ItemPotion || stack.getItem() == Items.glass_bottle);
        }
    }
}

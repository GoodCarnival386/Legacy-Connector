package legacyconnector.v1_12_2.net.minecraft.inventory;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.common.brewing.BrewingRecipeRegistry;

/** The brewing stand's container (1.12.2 {@code ContainerBrewingStand}): three bottles, the ingredient, the fuel, then the player's inventory. */
public class ContainerBrewingStand extends Container {
    private final IInventory tileBrewingStand;
    private final Slot slot;
    private int prevBrewTime;
    private int prevFuel;

    public ContainerBrewingStand(InventoryPlayer playerInventory, IInventory tileBrewingStandIn) {
        this.tileBrewingStand = tileBrewingStandIn;
        addSlotToContainer(new Potion(tileBrewingStandIn, 0, 56, 51));
        addSlotToContainer(new Potion(tileBrewingStandIn, 1, 79, 58));
        addSlotToContainer(new Potion(tileBrewingStandIn, 2, 102, 51));
        this.slot = addSlotToContainer(new Ingredient(tileBrewingStandIn, 3, 79, 17));
        addSlotToContainer(new Fuel(tileBrewingStandIn, 4, 17, 17));
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) addSlotToContainer(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
        }
        for (int k = 0; k < 9; ++k) addSlotToContainer(new Slot(playerInventory, k, 8 + k * 18, 142));
    }

    /** For a view of a modern menu ({@code ModernBrewingContainer1122}): no slots of its own. */
    protected ContainerBrewingStand(IInventory view) {
        this.tileBrewingStand = view;
        this.slot = null;
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendAllWindowProperties(this, tileBrewingStand);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int brewTime = tileBrewingStand.getField(0);
        int fuel = tileBrewingStand.getField(1);
        for (IContainerListener listener : listeners) {
            if (prevBrewTime != brewTime) listener.sendWindowProperty(this, 0, brewTime);
            if (prevFuel != fuel) listener.sendWindowProperty(this, 1, fuel);
        }
        prevBrewTime = brewTime;
        prevFuel = fuel;
    }

    @Override
    public void updateProgressBar(int id, int data) {
        tileBrewingStand.setField(id, data);
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return tileBrewingStand.isUsableByPlayer(playerIn);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer playerIn, int index) {
        Slot from = inventorySlots.get(index);
        if (from == null || !from.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = from.getStack();
        ItemStack before = stack.copy();
        if (index <= 4) {
            if (!mergeItemStack(stack, 5, 41, true)) return ItemStack.EMPTY;
            from.onSlotChange(stack, before);
        } else {
            boolean moved = slot.isItemValid(stack) && mergeItemStack(stack, 3, 4, false)
                    || Potion.canHoldPotion(before) && before.getCount() == 1 && mergeItemStack(stack, 0, 3, false)
                    || Fuel.isValidBrewingFuel(before) && mergeItemStack(stack, 4, 5, false)
                    || (index < 32 ? mergeItemStack(stack, 32, 41, false) : mergeItemStack(stack, 5, 32, false));
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) from.putStack(ItemStack.EMPTY);
        else from.onSlotChanged();
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        from.onTake(playerIn, stack);
        return before;
    }

    static class Fuel extends Slot {
        public Fuel(IInventory inventory, int index, int xPosition, int yPosition) {
            super(inventory, index, xPosition, yPosition);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return isValidBrewingFuel(stack);
        }

        public static boolean isValidBrewingFuel(ItemStack stack) {
            return stack.getItem() == Items.BLAZE_POWDER;
        }

        @Override
        public int getSlotStackLimit() {
            return 64;
        }
    }

    static class Ingredient extends Slot {
        public Ingredient(IInventory inventory, int index, int xPosition, int yPosition) {
            super(inventory, index, xPosition, yPosition);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return BrewingRecipeRegistry.isValidIngredient(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 64;
        }
    }

    static class Potion extends Slot {
        public Potion(IInventory inventory, int index, int xPosition, int yPosition) {
            super(inventory, index, xPosition, yPosition);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return canHoldPotion(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return 1;
        }

        public static boolean canHoldPotion(ItemStack stack) {
            return BrewingRecipeRegistry.isValidInput(stack);
        }
    }
}

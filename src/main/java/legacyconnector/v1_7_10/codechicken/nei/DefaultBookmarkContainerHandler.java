package legacyconnector.v1_7_10.codechicken.nei;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.api.IBookmarkContainerHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** GTNH NEI: takes the wanted items out of the GUI's own slots (all but the player's 36, which come last). */
public class DefaultBookmarkContainerHandler implements IBookmarkContainerHandler {
    @Override
    public void pullBookmarkItemsFromContainer(GuiContainer guiContainer, ArrayList<ItemStack> realItems) {
        List<?> slots = guiContainer.inventorySlots.inventorySlots;
        FastTransferManager manager = new FastTransferManager();
        for (ItemStack wanted : realItems) {
            for (int i = 0; i < slots.size() - 36 && ItemStack.mcc$get$stackSize(wanted) > 0; i++) {
                Slot slot = (Slot) slots.get(i);
                if (!slot.getHasStack() || !NEIServerUtils.areStacksSameTypeCraftingWithNBT(wanted, slot.getStack())) continue;
                int count = Math.min(ItemStack.mcc$get$stackSize(wanted), ItemStack.mcc$get$stackSize(slot.getStack()));
                manager.transferItems(guiContainer, i, count);
                ItemStack.mcc$set$stackSize(wanted, ItemStack.mcc$get$stackSize(wanted) - count);
            }
        }
    }
}

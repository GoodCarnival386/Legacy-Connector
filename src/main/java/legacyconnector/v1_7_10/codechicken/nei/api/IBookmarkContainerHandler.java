package legacyconnector.v1_7_10.codechicken.nei.api;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** GTNH NEI: takes the bookmarked items out of a GUI's storage. The recipe viewer's bookmarks have no such button, so nothing asks it. */
public interface IBookmarkContainerHandler {
    /** Copies of what the GUI's own slots hold (all but the player's 36, which come last). */
    default List<ItemStack> getStorageStacks(GuiContainer guiContainer) {
        List<?> slots = guiContainer.inventorySlots.inventorySlots;
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < slots.size() - 36; i++) {
            Slot slot = (Slot) slots.get(i);
            if (slot.getHasStack()) stacks.add(slot.getStack().copy());
        }
        return stacks;
    }

    void pullBookmarkItemsFromContainer(GuiContainer guiContainer, ArrayList<ItemStack> realItems);
}

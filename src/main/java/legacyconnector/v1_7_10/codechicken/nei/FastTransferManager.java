package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** NEI's slot clicks: what overlay handlers move a recipe's ingredients with. Each click is the player's own, done here and sent to the server. */
public class FastTransferManager {
    public static void clickSlot(GuiContainer window, int slotIndex) {
        clickSlot(window, slotIndex, 0);
    }

    public static void clickSlot(GuiContainer window, int slotIndex, int button) {
        clickSlot(window, slotIndex, button, 0);
    }

    public static void clickSlot(GuiContainer window, int slotIndex, int button, int modifier) {
        if (window == null || window.inventorySlots == null || slotIndex < 0 || slotIndex >= window.inventorySlots.inventorySlots.size()) return;
        Minecraft mc = Minecraft.getMinecraft();
        mc.playerController.windowClick(window.inventorySlots.windowId, slotIndex, button, modifier, Minecraft.mcc$get$thePlayer(mc));
    }

    /** Moves so many items of the slot to the other side: from the GUI's own slots to the player's 36, which come last, or back. */
    public void transferItems(GuiContainer window, int fromIndex, int count) {
        for (int i = 0; i < count; i++) transferItem(window, fromIndex);
    }

    /**
     * Moves one item of the slot to the other side: picked up, one put down, the rest put back. A slot that takes nothing back (a result) gives its
     * whole stack.
     */
    public void transferItem(GuiContainer window, int fromIndex) {
        java.util.List<?> slots = window.inventorySlots.inventorySlots;
        Slot from = (Slot) slots.get(fromIndex);
        ItemStack stack = from.getStack();
        if (stack == null || NEIClientUtils.getHeldItem() != null) return;
        int player = Math.max(0, slots.size() - 36);
        boolean toPlayer = fromIndex < player;
        int to = -1;
        for (int i = toPlayer ? player : 0; i < (toPlayer ? slots.size() : player); i++) {
            Slot slot = (Slot) slots.get(i);
            ItemStack there = slot.getStack();
            if (!slot.isItemValid(stack)) continue;
            if (there == null) {
                if (to < 0) to = i;
            } else if (NEIServerUtils.areStacksSameTypeWithNBT(there, stack) && ItemStack.mcc$get$stackSize(there) < Math.min(slot.getSlotStackLimit(), there.getMaxStackSize())) {
                to = i; // a stack to add to comes before an empty slot
                break;
            }
        }
        if (to < 0) return;
        boolean takesBack = from.isItemValid(stack);
        clickSlot(window, fromIndex);
        if (NEIClientUtils.getHeldItem() == null) return;
        if (!takesBack) {
            clickSlot(window, to);
            return;
        }
        clickSlot(window, to, 1);
        if (NEIClientUtils.getHeldItem() != null) clickSlot(window, fromIndex);
    }
}

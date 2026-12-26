package org.kylebeep.legacyconnector.core.inventory;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A shift-click in a hosted container. {@code AbstractContainerMenu.doClick} repeats it while the answer is the item still in the slot; an old container may answer that
 * with nothing moved (a merge into slots that take 0 items, a stack handed back unchanged), and the server never came back.
 */
public final class QuickMoves {
    private QuickMoves() {}

    /**
     * What {@code transfer} answers, or empty when it changed no slot of the menu. All slots are compared, not only the clicked one: a crafting result is there again
     * after each round, and only the grid and the player's slots show that the round did something.
     */
    public static ItemStack moved(List<Slot> slots, int index, Supplier<ItemStack> transfer) {
        ItemStack[] before = new ItemStack[slots.size()];
        for (int i = 0; i < before.length; i++) before[i] = slots.get(i).getItem().copy();
        ItemStack answer = transfer.get();
        if (answer.isEmpty() || index < 0 || index >= slots.size() || !ItemStack.isSameItem(slots.get(index).getItem(), answer)) return answer; // the game stops by itself
        if (slots.size() != before.length) return answer;
        for (int i = 0; i < before.length; i++) if (!ItemStack.matches(before[i], slots.get(i).getItem())) return answer;
        return ItemStack.EMPTY;
    }
}

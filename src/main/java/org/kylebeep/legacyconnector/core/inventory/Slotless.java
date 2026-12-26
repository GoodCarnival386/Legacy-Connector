package org.kylebeep.legacyconnector.core.inventory;

import net.minecraft.world.Container;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * How many slots a modern inventory shows to old code. Old machines insert with "while something is left: find an empty slot, put in {@code min(limit, stack)}": an
 * inventory whose slots are empty and take 0 items kept them there for ever (#766), so it shows none. One that holds something keeps its slots, to be emptied.
 */
public final class Slotless {
    private Slotless() {}

    public static int slots(Container inventory) {
        int n = inventory.getContainerSize();
        return n > 0 && inventory.getMaxStackSize() <= 0 && inventory.isEmpty() ? 0 : n;
    }

    /** As a rule the first slot answers; all are asked only of a handler without room. */
    public static int slots(IItemHandler handler) {
        int n = handler.getSlots();
        for (int i = 0; i < n; i++) if (handler.getSlotLimit(i) > 0 || !handler.getStackInSlot(i).isEmpty()) return n;
        return 0;
    }
}

package legacyconnector.v1_7_10.codechicken.nei.guihook;

import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** A screen that draws the items of its slots itself. */
public interface IGuiSlotDraw {
    void drawSlotItem(Slot slot, ItemStack stack, int x, int y, String quantity);
}

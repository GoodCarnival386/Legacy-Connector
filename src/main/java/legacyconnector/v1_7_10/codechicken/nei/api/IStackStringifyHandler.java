package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;

/** GTNH NEI: how a kind of stack is written down, read back and which fluid it stands for; null: not one of this handler's stacks. */
public interface IStackStringifyHandler {
    default NBTTagCompound convertItemStackToNBT(ItemStack stack, boolean saveStackSize) {
        return null;
    }

    default ItemStack convertNBTToItemStack(NBTTagCompound tag) {
        return null;
    }

    default FluidStack getFluid(ItemStack stack) {
        return null;
    }

    default ItemStack normalizeRecipeQueryStack(ItemStack stack) {
        return null;
    }

    default void pauseItemDamageSound(boolean pause) {
    }

    default boolean isFluidDisplayItem(ItemStack stack) {
        return false;
    }
}

package legacyconnector.v1_7_10.codechicken.nei.recipe.stackinfo;

import legacyconnector.v1_7_10.codechicken.nei.api.IStackStringifyHandler;
import legacyconnector.v1_7_10.codechicken.nei.item.ItemFluidDisplay;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;

/** NEI's own {@link ItemFluidDisplay}, by the name of its fluid. */
public class FluidDisplayStackStringifyHandler implements IStackStringifyHandler {
    public static final String NBT_FLUID_NAME = "neiFluidName";

    @Override
    public boolean isFluidDisplayItem(ItemStack stack) {
        return stack.getItem() instanceof ItemFluidDisplay;
    }

    @Override
    public NBTTagCompound convertItemStackToNBT(ItemStack stack, boolean saveStackSize) {
        if (!(stack.getItem() instanceof ItemFluidDisplay display)) return null;
        FluidStack fluid = display.getFluid(stack);
        if (fluid == null) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(NBT_FLUID_NAME, fluid.getFluid().getName());
        tag.setLong("Count", saveStackSize ? display.getAmountLong(stack) : 1);
        return tag;
    }

    @Override
    public ItemStack convertNBTToItemStack(NBTTagCompound tag) {
        if (!tag.hasKey(NBT_FLUID_NAME)) return null;
        Fluid fluid = FluidRegistry.getFluid(tag.getString(NBT_FLUID_NAME));
        return fluid == null ? null : ItemFluidDisplay.createStack(fluid, tag.getLong("Count"));
    }

    @Override
    public FluidStack getFluid(ItemStack stack) {
        return stack.getItem() instanceof ItemFluidDisplay display ? display.getFluid(stack) : null;
    }
}

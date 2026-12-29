package legacyconnector.v1_7_10.codechicken.nei.item;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.IFluidContainerItem;

/**
 * GTNH NEI's item that stands for a fluid on recipe pages: the damage is the fluid's id, the amount is in the tag. The game has no such item; a page
 * shows the fluid itself in its place ({@code NeiBridge.slots}).
 */
public class ItemFluidDisplay extends Item implements IFluidContainerItem {
    private static final String AMOUNT = "neiFluidDisplayAmount";
    public static ItemFluidDisplay INSTANCE = new ItemFluidDisplay();

    public static ItemStack createStack(FluidStack fluid) {
        return fluid == null ? null : createStack(fluid.getFluid(), fluid.amount);
    }

    public static ItemStack createStack(Fluid fluid, long amount) {
        if (fluid == null) return null;
        ItemStack stack = new ItemStack(INSTANCE, 1, FluidRegistry.getFluidID(fluid));
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong(AMOUNT, amount);
        stack.setTagCompound(tag);
        return stack;
    }

    @Override
    public FluidStack getFluid(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemFluidDisplay)) return null;
        Fluid fluid = FluidRegistry.getFluid(stack.getItemDamage());
        return fluid == null ? null : new FluidStack(fluid, (int) Math.min(getAmountLong(stack), Integer.MAX_VALUE));
    }

    public long getAmountLong(ItemStack stack) {
        return stack == null || !(stack.getItem() instanceof ItemFluidDisplay) || !stack.hasTagCompound() ? 0 : stack.getTagCompound().getLong(AMOUNT);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return (int) Math.min(getAmountLong(stack), Integer.MAX_VALUE);
    }

    @Override
    public int fill(ItemStack stack, FluidStack resource, boolean doFill) {
        return 0;
    }

    @Override
    public FluidStack drain(ItemStack stack, int maxDrain, boolean doDrain) {
        return null;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        Fluid fluid = stack == null ? null : FluidRegistry.getFluid(stack.getItemDamage());
        return fluid == null ? super.getItemStackDisplayName(stack) : fluid.getLocalizedName();
    }
}

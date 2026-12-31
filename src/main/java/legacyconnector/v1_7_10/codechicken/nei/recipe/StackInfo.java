package legacyconnector.v1_7_10.codechicken.nei.recipe;

import legacyconnector.v1_7_10.codechicken.nei.api.IStackStringifyHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.stackinfo.DefaultStackStringifyHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.stackinfo.FluidDisplayStackStringifyHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.stackinfo.GTFluidStackStringifyHandler;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidContainerRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.IFluidContainerItem;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** GTNH NEI's view of a stack: its tag form, its fluid. The handler registered last is asked first. */
public class StackInfo {
    public static final List<IStackStringifyHandler> stackStringifyHandlers = new CopyOnWriteArrayList<>(
            List.of(new DefaultStackStringifyHandler(), new FluidDisplayStackStringifyHandler(), new GTFluidStackStringifyHandler()));

    private static int soundPauses;

    private static <T> T first(Function<IStackStringifyHandler, T> ask) {
        for (int i = stackStringifyHandlers.size() - 1; i >= 0; i--) {
            T answer = ask.apply(stackStringifyHandlers.get(i));
            if (answer != null) return answer;
        }
        return null;
    }

    public static NBTTagCompound itemStackToNBT(ItemStack stack) {
        return itemStackToNBT(stack, true);
    }

    public static NBTTagCompound itemStackToNBT(ItemStack stack, boolean saveStackSize) {
        return first(h -> h.convertItemStackToNBT(stack, saveStackSize));
    }

    public static ItemStack loadFromNBT(NBTTagCompound tag) {
        return tag == null ? null : first(h -> h.convertNBTToItemStack(tag));
    }

    public static ItemStack loadFromNBT(NBTTagCompound tag, long amount) {
        if (tag == null) return null;
        NBTTagCompound copy = (NBTTagCompound) tag.copy();
        copy.setLong("Count", Math.max(amount, 0));
        return loadFromNBT(copy);
    }

    /** What a lookup of the stack asks the handlers for, the stack itself when no handler has another for it. */
    public static ItemStack normalizeRecipeQueryStack(ItemStack stack) {
        ItemStack other = first(h -> h.normalizeRecipeQueryStack(stack));
        return other == null ? stack : other;
    }

    /** An item that only stands for a fluid on a page. */
    public static boolean isFluidDisplayItem(ItemStack stack) {
        return stack != null && first(h -> h.isFluidDisplayItem(stack) ? Boolean.TRUE : null) != null;
    }

    /** Pauses count; the handlers are told of the first one and of the end of the last. */
    public static synchronized void pauseItemDamageSound(boolean pause) {
        soundPauses += pause ? 1 : -1;
        if (soundPauses == (pause ? 1 : 0)) for (IStackStringifyHandler h : stackStringifyHandlers) h.pauseItemDamageSound(pause);
    }

    public static ItemStack withAmount(ItemStack stack, long amount) {
        return stack == null ? null : loadFromNBT(itemStackToNBT(stack), amount);
    }

    public static int getAmount(ItemStack stack) {
        NBTTagCompound tag = stack == null ? null : itemStackToNBT(stack);
        return tag == null ? 0 : tag.getInteger("Count");
    }

    /** Fluid display items by their fluid, other stacks by item and, asked to, by everything but their size. */
    public static boolean equalItemAndNBT(ItemStack a, ItemStack b, boolean useNBT) {
        if (a == null || b == null) return false;
        if (isFluidDisplayItem(a)) {
            if (!isFluidDisplayItem(b)) return false;
            FluidStack one = getFluid(a), other = getFluid(b);
            return one != null && one.isFluidEqual(other);
        }
        if (a.getItem() != b.getItem()) return false;
        if (!useNBT || a == b) return true;
        NBTTagCompound one = itemStackToNBT(a, false), other = itemStackToNBT(b, false);
        return one == null ? other == null : one.equals(other);
    }

    public static FluidStack getFluid(ItemStack stack) {
        return stack == null ? null : first(h -> h.getFluid(stack));
    }

    public static boolean isFluidContainer(ItemStack stack) {
        return stack.getItem() instanceof IFluidContainerItem && !isFluidDisplayItem(stack) || FluidContainerRegistry.isContainer(stack);
    }
}

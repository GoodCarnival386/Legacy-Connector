package legacyconnector.v1_7_10.codechicken.nei.recipe.stackinfo;

import legacyconnector.v1_7_10.codechicken.nei.api.IStackStringifyHandler;
import legacyconnector.v1_7_10.codechicken.nei.item.ItemFluidDisplay;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameRegistry;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import java.lang.reflect.Method;

/** The items with which GregTech and AE2 Fluid Crafting show a fluid, as GTNH NEI knows them. */
public class GTFluidStackStringifyHandler implements IStackStringifyHandler {
    private static boolean lookedUp;
    private static Class<?> display;
    private static Method fluidOfDisplay;
    private static Item packet, drop;

    private static synchronized void lookUp() {
        if (lookedUp) return;
        lookedUp = true;
        display = find("gregtech.common.items.ItemFluidDisplay", "gregtech.common.items.GT_FluidDisplayItem");
        Class<?> utility = display == null ? null : find("gregtech.api.util.GTUtility", "gregtech.api.util.GT_Utility");
        try {
            if (utility != null) fluidOfDisplay = utility.getMethod("getFluidFromDisplayStack", ItemStack.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            // the damage of the item tells the fluid then, without its amount
        }
        packet = GameRegistry.findItem("ae2fc", "fluid_packet");
        drop = GameRegistry.findItem("ae2fc", "fluid_drop");
    }

    private static Class<?> find(String... names) {
        for (String name : names) {
            try {
                return Class.forName(name, false, Thread.currentThread().getContextClassLoader());
            } catch (ClassNotFoundException | LinkageError e) {
                // the next name
            }
        }
        return null;
    }

    @Override
    public boolean isFluidDisplayItem(ItemStack stack) {
        lookUp();
        Item item = stack.getItem();
        return item != null && (display != null && display.isInstance(item) || item == packet);
    }

    @Override
    public NBTTagCompound convertItemStackToNBT(ItemStack stack, boolean saveStackSize) {
        FluidStack fluid = stack != null && isFluidDisplayItem(stack) ? getFluid(stack) : null;
        if (fluid == null) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(FluidDisplayStackStringifyHandler.NBT_FLUID_NAME, fluid.getFluid().getName());
        tag.setLong("Count", saveStackSize ? fluid.amount : 1);
        return tag;
    }

    @Override
    public ItemStack convertNBTToItemStack(NBTTagCompound tag) {
        Fluid fluid = tag.hasKey("gtFluidName") ? FluidRegistry.getFluid(tag.getString("gtFluidName")) : null;
        return fluid == null ? null : ItemFluidDisplay.createStack(fluid, tag.getLong("Count"));
    }

    @Override
    public FluidStack getFluid(ItemStack stack) {
        lookUp();
        Item item = stack.getItem();
        if (item == null) return null;
        if (display != null && display.isInstance(item)) {
            try {
                if (fluidOfDisplay != null && fluidOfDisplay.invoke(null, stack) instanceof FluidStack fluid) return fluid;
            } catch (ReflectiveOperationException e) {
                // by the damage below
            }
            Fluid fluid = FluidRegistry.getFluid(stack.getItemDamage());
            return fluid == null ? null : new FluidStack(fluid, 0);
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) return null;
        if (item == packet) return FluidStack.loadFluidStackFromNBT(tag.getCompoundTag("FluidStack"));
        if (item != drop) return null;
        Fluid fluid = FluidRegistry.getFluid(tag.getString("Fluid").toLowerCase(java.util.Locale.ROOT));
        return fluid == null ? null : new FluidStack(fluid, ItemStack.mcc$get$stackSize(stack));
    }

    @Override
    public ItemStack normalizeRecipeQueryStack(ItemStack stack) {
        lookUp();
        Item item = stack.getItem();
        return item != null && (item == packet || item == drop) ? ItemFluidDisplay.createStack(getFluid(stack)) : null;
    }
}

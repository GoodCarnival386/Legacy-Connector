package legacyconnector.v1_7_10.codechicken.nei.recipe.stackinfo;

import legacyconnector.v1_7_10.codechicken.nei.api.IStackStringifyHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameData;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockLiquid;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidContainerRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.IFluidContainerItem;

/** Every stack by the name of its item ({@code strId}), and the fluid a filled container or a liquid block holds. */
public class DefaultStackStringifyHandler implements IStackStringifyHandler {
    @Override
    public NBTTagCompound convertItemStackToNBT(ItemStack stack, boolean saveStackSize) {
        String name = Item.itemRegistry.getNameForObject(stack.getItem());
        if (name == null) return null;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("strId", name);
        tag.setInteger("Count", saveStackSize ? ItemStack.mcc$get$stackSize(stack) : 1);
        tag.setInteger("Damage", stack.getItemDamage());
        if (stack.hasTagCompound() && !stack.getTagCompound().hasNoTags()) tag.setTag("tag", stack.getTagCompound().copy());
        return tag;
    }

    @Override
    public ItemStack convertNBTToItemStack(NBTTagCompound tag) {
        NBTTagCompound read = (NBTTagCompound) tag.copy();
        read.setInteger("id", GameData.getItemRegistry().getId(tag.getString("strId")));
        ItemStack stack = ItemStack.loadItemStackFromNBT(read);
        if (stack != null) ItemStack.mcc$set$stackSize(stack, (int) Math.min(tag.getLong("Count"), Integer.MAX_VALUE));
        return stack;
    }

    @Override
    public FluidStack getFluid(ItemStack stack) {
        FluidStack held = FluidContainerRegistry.getFluidForFilledItem(stack);
        if (held == null && stack.getItem() instanceof IFluidContainerItem container) held = container.getFluid(stack);
        if (held != null || !(Block.getBlockFromItem(stack.getItem()) instanceof BlockLiquid liquid)) return held;
        Fluid fluid = FluidRegistry.lookupFluidForBlock(liquid);
        if (fluid == null && liquid.getMaterial() == Material.water) fluid = FluidRegistry.WATER;
        else if (fluid == null && liquid.getMaterial() == Material.lava) fluid = FluidRegistry.LAVA;
        return fluid == null ? null : new FluidStack(fluid, 1000);
    }
}

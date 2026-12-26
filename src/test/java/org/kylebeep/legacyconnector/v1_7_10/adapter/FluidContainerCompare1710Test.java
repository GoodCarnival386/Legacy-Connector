package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Constructor;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack;
import legacyconnector.v1_7_10.net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10 compares a fluid with an item by asking an {@link IFluidContainerItem} what it holds. */
class FluidContainerCompare1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static final Fluid OIL = new Fluid("compare_oil");

    static class Canister extends Item implements IFluidContainerItem {
        @Override
        public FluidStack getFluid(ItemStack container) {
            return new FluidStack(OIL, 1000);
        }

        @Override
        public int getCapacity(ItemStack container) {
            return 1000;
        }

        @Override
        public int fill(ItemStack container, FluidStack resource, boolean doFill) {
            return 0;
        }

        @Override
        public FluidStack drain(ItemStack container, int maxDrain, boolean doDrain) {
            return null;
        }
    }

    @Test
    void aContainerItemSaysWhatItHolds() throws Exception {
        Constructor<ItemStack> constructor = ItemStack.class.getDeclaredConstructor(net.minecraft.world.item.ItemStack.class, Item.class);
        constructor.setAccessible(true);
        ItemStack canister = constructor.newInstance(new net.minecraft.world.item.ItemStack(Items.BUCKET), new Canister());
        assertTrue(new FluidStack(OIL, 1).isFluidEqual(canister));
        assertFalse(new FluidStack(new Fluid("compare_water"), 1).isFluidEqual(canister));
    }
}

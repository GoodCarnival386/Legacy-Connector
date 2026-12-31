package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 36 gave its own capabilities a storage: a 1.16.5 machine saves its energy, items or tank through {@code Capability.writeNBT}. */
class ForgeStorages1165Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void energyIsSavedAsAnIntAndReadBackUnclamped() {
        Tag saved = ForgeCapabilities.ENERGY.writeNBT(new EnergyStorage(5000, 100, 100, 1234), null);
        assertEquals(IntTag.valueOf(1234), saved);
        EnergyStorage small = new EnergyStorage(1000);
        ForgeCapabilities.ENERGY.getStorage().readNBT(ForgeCapabilities.ENERGY, small, null, saved);
        assertEquals(1234, small.getEnergyStored(), "Forge set the field itself, above the capacity too");
    }

    @Test
    void anotherEnergyStorageIsWrittenButNotRead() {
        IEnergyStorage own = new IEnergyStorage() {
            @Override
            public int receiveEnergy(int toReceive, boolean simulate) {
                return 0;
            }

            @Override
            public int extractEnergy(int toExtract, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return 7;
            }

            @Override
            public int getMaxEnergyStored() {
                return 7;
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return false;
            }
        };
        assertEquals(IntTag.valueOf(7), ForgeCapabilities.ENERGY.writeNBT(own, null));
        assertThrows(IllegalArgumentException.class, () -> ForgeCapabilities.ENERGY.readNBT(own, null, IntTag.valueOf(3)));
    }

    @Test
    void onlyFilledSlotsAreSavedAndAnUnknownSlotIsSkipped() {
        ItemStackHandler three = new ItemStackHandler(3);
        three.setStackInSlot(2, new ItemStack(Items.STICK, 5));
        ListTag saved = assertInstanceOf(ListTag.class, ForgeCapabilities.ITEM_HANDLER.writeNBT(three, null));
        assertEquals(1, saved.size());
        assertEquals(2, saved.getCompound(0).getInt("Slot"));
        assertEquals("minecraft:stick", saved.getCompound(0).getString("id"));
        assertEquals(5, saved.getCompound(0).getByte("Count"));

        ItemStackHandler back = new ItemStackHandler(3);
        back.setStackInSlot(0, new ItemStack(Items.STONE));
        ForgeCapabilities.ITEM_HANDLER.readNBT(back, null, saved);
        assertTrue(ItemStack.matches(new ItemStack(Items.STICK, 5), back.getStackInSlot(2)));
        assertTrue(back.getStackInSlot(0).is(Items.STONE), "a slot the list does not name keeps its stack");

        ItemStackHandler one = new ItemStackHandler(1);
        ForgeCapabilities.ITEM_HANDLER.readNBT(one, null, saved);
        assertTrue(one.getStackInSlot(0).isEmpty());
    }

    @Test
    void aTankIsSavedWithItsCapacity() {
        FluidTank tank = new FluidTank(4000);
        tank.setFluid(new FluidStack(Fluids.LAVA, 1500));
        CompoundTag saved = assertInstanceOf(CompoundTag.class, ForgeCapabilities.FLUID_HANDLER.writeNBT(tank, null));
        assertEquals("minecraft:lava", saved.getString("FluidName"));
        assertEquals(1500, saved.getInt("Amount"));
        assertEquals(4000, saved.getInt("Capacity"));
        FluidTank back = new FluidTank(1);
        ForgeCapabilities.FLUID_HANDLER.readNBT(back, null, saved);
        assertEquals(4000, back.getCapacity());
        assertTrue(FluidStack.matches(new FluidStack(Fluids.LAVA, 1500), back.getFluid()));
    }

    @Test
    void theDefaultInstancesAreForges() {
        assertEquals(1000, ForgeCapabilities.ENERGY.getDefaultInstance().getMaxEnergyStored());
        assertEquals(1, ForgeCapabilities.ITEM_HANDLER.getDefaultInstance().getSlots());
        assertEquals(1000, ForgeCapabilities.FLUID_HANDLER.getDefaultInstance().getTankCapacity(0));
        assertTrue(ForgeCapabilities.FLUID_HANDLER_ITEM.getDefaultInstance().getContainer().is(Items.BUCKET));
    }
}

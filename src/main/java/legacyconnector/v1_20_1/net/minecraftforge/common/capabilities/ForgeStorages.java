package legacyconnector.v1_20_1.net.minecraftforge.common.capabilities;

import legacyconnector.v1_20_1.ForgeApi1201;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ItemStackNbt;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyComponents;

/**
 * The storages Forge 36 (1.16.5) registered for its own capabilities ({@code CapabilityEnergy$1}, {@code CapabilityItemHandler$1},
 * {@code CapabilityFluidHandler$DefaultFluidHandlerStorage}): mods save a tile's energy, items or tank through {@code Capability.writeNBT}. The keys and
 * the refusals are Forge's.
 */
final class ForgeStorages {
    private ForgeStorages() {
    }

    /** The stored energy as an int tag; read back only into Forge's own storage class. */
    static final class Energy implements Capability$IStorage<IEnergyStorage> {
        @Override
        public Tag writeNBT(Capability<IEnergyStorage> capability, IEnergyStorage instance, Direction side) {
            return IntTag.valueOf(instance.getEnergyStored());
        }

        @Override
        public void readNBT(Capability<IEnergyStorage> capability, IEnergyStorage instance, Direction side, Tag nbt) {
            if (!(instance instanceof EnergyStorage storage)) {
                throw new IllegalArgumentException("Can not deserialize to an instance that isn't the default implementation");
            }
            // sets the protected field to the tag's value, neither clamped nor announced, as Forge's storage did
            storage.deserializeNBT(RegistryAccess.EMPTY, (IntTag) nbt);
        }
    }

    /** The filled slots, each the stack's own tag with its "Slot". */
    static final class Items implements Capability$IStorage<IItemHandler> {
        @Override
        public Tag writeNBT(Capability<IItemHandler> capability, IItemHandler instance, Direction side) {
            ListTag list = new ListTag();
            int size = instance.getSlots();
            for (int i = 0; i < size; i++) {
                ItemStack stack = instance.getStackInSlot(i);
                if (stack.isEmpty()) continue;
                CompoundTag tag = new CompoundTag();
                tag.putInt("Slot", i);
                ItemStackNbt.save(stack, tag);
                list.add(tag);
            }
            return list;
        }

        @Override
        public void readNBT(Capability<IItemHandler> capability, IItemHandler instance, Direction side, Tag nbt) {
            if (!(instance instanceof IItemHandlerModifiable handler)) {
                throw new RuntimeException("IItemHandler instance does not implement IItemHandlerModifiable");
            }
            ListTag list = (ListTag) nbt;
            for (int i = 0; i < list.size(); i++) {
                CompoundTag tag = list.getCompound(i);
                int slot = tag.getInt("Slot");
                if (slot >= 0 && slot < instance.getSlots()) handler.setStackInSlot(slot, ItemStackNbt.of(tag));
            }
        }
    }

    /** A tank's fluid and its "Capacity". */
    static final class Fluids<T extends IFluidHandler> implements Capability$IStorage<T> {
        @Override
        public Tag writeNBT(Capability<T> capability, T instance, Direction side) {
            if (!(instance instanceof FluidTank tank)) {
                throw new RuntimeException("Cannot serialize to an instance that isn't the default implementation");
            }
            CompoundTag nbt = new CompoundTag();
            ForgeApi1201.fluidWriteToNBT(tank.getFluid(), nbt);
            nbt.putInt("Capacity", tank.getCapacity());
            return nbt;
        }

        @Override
        public void readNBT(Capability<T> capability, T instance, Direction side, Tag nbt) {
            if (!(instance instanceof FluidTank tank)) {
                throw new RuntimeException("Cannot deserialize to an instance that isn't the default implementation");
            }
            CompoundTag tag = (CompoundTag) nbt;
            tank.setCapacity(tag.getInt("Capacity"));
            ForgeApi1201.tankRead(tank, tag);
        }
    }

    /** The default instance of the item fluid handler: a bucket holding up to 1000. */
    @SuppressWarnings("unchecked")
    static IFluidHandlerItem bucket() {
        ItemStack bucket = new ItemStack(net.minecraft.world.item.Items.BUCKET);
        return new FluidHandlerItemStack(LegacyComponents.fluidContent(bucket), bucket, 1000);
    }
}

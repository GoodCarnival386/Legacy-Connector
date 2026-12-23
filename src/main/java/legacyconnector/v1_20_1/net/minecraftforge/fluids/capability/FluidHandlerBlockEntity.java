package legacyconnector.v1_20_1.net.minecraftforge.fluids.capability;

import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ForgeCapabilities;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_20_1.net.minecraftforge.common.util.LazyOptional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.BlockEntity1165;

/** Forge's {@code FluidHandlerBlockEntity} ({@code TileFluidHandler} until 1.16; NeoForge removed it): a block entity with one tank of a bucket. */
public class FluidHandlerBlockEntity extends BlockEntity implements ICapabilityProvider {
    protected FluidTank tank = new FluidTank(FluidType.BUCKET_VOLUME);

    private final LazyOptional<IFluidHandler> holder = LazyOptional.of(() -> tank);

    public FluidHandlerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** {@code TileFluidHandler(type)} of 1.14 to 1.16: the place comes from the call that makes the block entity. */
    public FluidHandlerBlockEntity(BlockEntityType<?> type) {
        this(type, BlockEntity1165.pos(type), BlockEntity1165.state(type));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tank.writeToNBT(registries, tag);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction facing) {
        if (capability == ForgeCapabilities.FLUID_HANDLER) return holder.cast();
        return legacyconnector.v1_20_1.Caps1201.objectGetCapability(this, capability, facing);
    }
}

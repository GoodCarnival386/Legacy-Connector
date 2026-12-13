package legacyconnector.v1_20_1.net.minecraftforge.fluids.capability;

import legacyconnector.v1_20_1.Caps1201;
import legacyconnector.v1_20_1.net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyComponents;

/**
 * Forge 1.20.1's {@code ItemFluidContainer}: an item whose stacks hold up to {@code capacity} mB of one fluid ({@code FluidHandlerItemStack}). NeoForge
 * 1.21.1 has no such class (the package rename pointed mods at a class that does not exist); the stack's fluid is kept in the layer's fluid component.
 */
public class ItemFluidContainer extends Item implements Caps1201.InitCapabilities1201 {
    protected final int capacity;

    public ItemFluidContainer(Item.Properties properties, int capacity) {
        super(properties);
        this.capacity = capacity;
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
        return Caps1201.asProvider(new FluidHandlerItemStack(LegacyComponents.FLUID_CONTENT, stack, capacity));
    }
}

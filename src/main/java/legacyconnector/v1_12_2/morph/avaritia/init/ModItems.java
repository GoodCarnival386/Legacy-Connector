package legacyconnector.v1_12_2.morph.avaritia.init;

import committee.nova.mods.avaritia.init.registry.ModDataComponents;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

public class ModItems {
    public static final ItemStack redstoneSingularity = redstone();

    // The original's one item with metadata: each field a stack of the native mod's item.
    public static ItemStack diamond_lattice = resource("diamond_lattice");
    public static ItemStack crystal_matrix_ingot = resource("crystal_matrix_ingot");
    public static ItemStack neutron_pile = resource("neutron_pile");
    public static ItemStack neutron_nugget = resource("neutron_nugget");
    public static ItemStack neutronium_ingot = resource("neutron_ingot");
    public static ItemStack infinity_catalyst = resource("infinity_catalyst");
    public static ItemStack infinity_ingot = resource("infinity_ingot");
    public static ItemStack record_fragment = resource("record_fragment");

    /** Empty when the installed native mod has no such item (another release of it). */
    private static ItemStack resource(String name) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("avaritia", name))
                .map(item -> Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(item))).orElse(ItemStack.EMPTY);
    }

    private static ItemStack redstone() {
        var stack = committee.nova.mods.avaritia.init.registry.ModItems.singularity.toStack();
        stack.set(ModDataComponents.SINGULARITY_ID, ResourceLocation.fromNamespaceAndPath("avaritia", "redstone"));
        return Stacks1122.fromModern(stack);
    }
}

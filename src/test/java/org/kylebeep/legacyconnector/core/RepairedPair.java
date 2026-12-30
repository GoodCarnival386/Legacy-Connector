package org.kylebeep.legacyconnector.core;

import java.util.List;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.kylebeep.legacyconnector.Allocated;

/** What the game makes of two tools in the crafting grid and in the grindstone. */
public final class RepairedPair {
    private RepairedPair() {
    }

    public static ItemStack inTheGrid(ItemStack a, ItemStack b) {
        var registries = new RegistryAccess.ImmutableRegistryAccess(List.of(new MappedRegistry<>(Registries.ENCHANTMENT, com.mojang.serialization.Lifecycle.stable())));
        return new RepairItemRecipe(CraftingBookCategory.MISC).assemble(CraftingInput.of(2, 1, List.of(a, b)), registries);
    }

    public static ItemStack inTheGrindstone(ItemStack a, ItemStack b) throws Exception {
        var merge = GrindstoneMenu.class.getDeclaredMethod("mergeItems", ItemStack.class, ItemStack.class);
        merge.setAccessible(true);
        return (ItemStack) merge.invoke(Allocated.of(GrindstoneMenu.class), a, b);
    }
}

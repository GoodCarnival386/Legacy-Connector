package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A mod's inventory built on the vanilla crafting container, used for its own recipe type, reaches its recipe as itself (a drying basin's fluid
 * inventory was handed back as a copy and the recipe's cast failed, pack client run 40).
 */
class CraftingContainerRoundTripTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A machine inventory that extends the vanilla grid and carries more. */
    static final class MachineInventory extends TransientCraftingContainer {
        MachineInventory(ItemStack stack) {
            super(null, 1, 1, NonNullList.of(ItemStack.EMPTY, stack));
        }
    }

    @Test
    void aModsRecipeTypeGetsTheContainerItself() {
        MachineInventory inv = new MachineInventory(new ItemStack(Items.DIRT));
        RecipeType<?> drying = new RecipeType<>() {};
        var input = BridgeHelpers.input(drying, inv);
        assertSame(inv, BridgeHelpers.container(input));
    }

    @Test
    void vanillaCraftingStillGetsACraftingInputAndTheContainerComesBack() {
        MachineInventory inv = new MachineInventory(new ItemStack(Items.DIRT));
        var input = BridgeHelpers.input(RecipeType.CRAFTING, inv);
        assertInstanceOf(CraftingInput.class, input);
        assertSame(inv, BridgeHelpers.container(input));
    }

    @Test
    void theSharedEmptyInputIsNobodysContainer() {
        MachineInventory empty = new MachineInventory(ItemStack.EMPTY);
        var input = BridgeHelpers.input(RecipeType.CRAFTING, empty);
        if (input != CraftingInput.EMPTY) assertSame(empty, BridgeHelpers.container(input), "a fresh empty input still finds its container");
        assertInstanceOf(BridgeHelpers.GridContainer.class, BridgeHelpers.container(CraftingInput.EMPTY), "the shared empty input is never mapped");
        assertNotSame(empty, BridgeHelpers.container(CraftingInput.EMPTY));
    }
}

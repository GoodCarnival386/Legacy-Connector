package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.FurnaceRecipes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a 1.12.2 mod does to the game's own entries of the furnace list, and two recipes for one input. */
class VanillaSmelting1122Test {
    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static FurnaceRecipes fresh() throws ReflectiveOperationException {
        var make = FurnaceRecipes.class.getDeclaredConstructor();
        make.setAccessible(true);
        return make.newInstance();
    }

    @Test
    void anEntryTakenOutOrChanged() throws Exception {
        FurnaceRecipes list = fresh();
        assertTrue(list.mcc$removedVanillaInputs().isEmpty());
        // as a script does it: every entry with that result, by key and value
        for (var e : new java.util.ArrayList<>(list.getSmeltingList().entrySet())) {
            if (e.getValue().getItem() == Item.getItemFromBlock(Blocks.GLASS)) assertTrue(list.getSmeltingList().remove(e.getKey(), e.getValue()));
            if (e.getValue().getItem() == Items.GOLD_INGOT && e.getKey().getItem() == Item.getItemFromBlock(Blocks.GOLD_ORE)) e.setValue(new ItemStack(Items.DIAMOND, 2, 0));
        }
        var removed = list.mcc$removedVanillaInputs();
        assertTrue(removed.containsAll(java.util.List.of("minecraft:sand", "minecraft:gold_ore")), removed.toString());
        assertFalse(removed.contains("minecraft:cobblestone"));
        var changed = list.mcc$changedVanilla();
        assertEquals(1, changed.size());
        assertEquals(java.util.Set.of("minecraft:gold_ore", "minecraft:deepslate_gold_ore"), changed.get(0).inputs());
        assertEquals(net.minecraft.world.item.Items.DIAMOND, changed.get(0).result().getItem());
        assertEquals(2, changed.get(0).result().getCount());
    }

    @Test
    void theFirstRecipeOfAnInputStays() throws Exception {
        FurnaceRecipes list = fresh();
        list.addSmeltingRecipe(new ItemStack(Blocks.SAND, 1, 0), new ItemStack(Items.DIAMOND, 1, 0), 0.0F);
        assertEquals(Item.getItemFromBlock(Blocks.GLASS), list.getSmeltingResult(new ItemStack(Blocks.SAND, 1, 0)).getItem());
        assertTrue(list.mcc$removedVanillaInputs().isEmpty());
        // smooth stone is younger than 1.12.2: a mod's recipe for stone was no second one
        list.addSmeltingRecipe(new ItemStack(Blocks.STONE, 1, 0), new ItemStack(Items.DIAMOND, 1, 0), 0.0F);
        assertEquals(java.util.Set.of("minecraft:stone"), list.mcc$removedVanillaInputs());
        assertTrue(list.getSmeltingList().values().stream().anyMatch(out -> out.getItem() == Items.DIAMOND));
    }
}

package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The list computed for an ingredient whose tags changed is the game's own: every value's stacks in order, each kind once. */
class IngredientGeneration1201Test {
    @BeforeAll
    static void game() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void stacksAreTheGames() {
        Ingredient.Value[] values = {new Ingredient.ItemValue(new ItemStack(Items.STICK)), new Ingredient.ItemValue(new ItemStack(Items.COAL)),
                new Ingredient.ItemValue(new ItemStack(Items.STICK))};
        var items = Arrays.stream(IngredientGeneration.stacks(values)).map(ItemStack::getItem).toList();
        assertEquals(List.of(Items.STICK, Items.COAL), items);
        assertEquals(Arrays.stream(Ingredient.fromValues(Arrays.stream(values)).getItems()).map(ItemStack::getItem).toList(), items);
    }

    @Test
    void aTagUpdateCounts() {
        int before = IngredientGeneration.now();
        MiddleCompat.invalidateAll();
        assertEquals(before + 1, IngredientGeneration.now());
        assertEquals(IngredientGeneration.now(), MiddleCompat.ingredientGeneration());
    }
}

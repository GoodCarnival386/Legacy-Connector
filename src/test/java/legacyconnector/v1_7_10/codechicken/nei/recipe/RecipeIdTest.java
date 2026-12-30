package legacyconnector.v1_7_10.codechicken.nei.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.TestComponents;

class RecipeIdTest {
    private static final String SHAPED = "codechicken.nei.recipe.ShapedRecipeHandler";

    @BeforeAll
    static void game() {
        GameForTests.boot();
        TestComponents.bindLegacyMeta();
    }

    @Test
    void theOrderOfTheIngredientsCountsOnlyForShapedRecipes() {
        ItemStack out = new ItemStack(Items.bread), coal = new ItemStack(Items.coal, 1, 1), stick = new ItemStack(Items.stick);
        assertEquals(Recipe.RecipeId.of(out, "example.Handler", List.of(coal, stick)), Recipe.RecipeId.of(out, "example.Handler", List.of(stick, coal)));
        assertNotEquals(Recipe.RecipeId.of(out, "example.Handler", List.of(coal, stick)), Recipe.RecipeId.of(out, "example.Other", List.of(coal, stick)));
        assertEquals(Recipe.RecipeId.of(out, SHAPED, List.of(coal, stick)), Recipe.RecipeId.of(out, SHAPED, List.of(coal, stick)));
        assertNotEquals(Recipe.RecipeId.of(out, SHAPED, List.of(coal, stick)), Recipe.RecipeId.of(out, SHAPED, List.of(stick, coal)));
    }

    @Test
    void theResultHoldsWhatAllItsSlotsGive() {
        Recipe r = Recipe.of(List.of(new ItemStack(Items.bread, 2), new ItemStack(Items.stick), new ItemStack(Items.bread, 3)), "example.Handler", List.of(new ItemStack(Items.wheat)));
        assertEquals(Items.bread, r.getResult().getItem());
        assertEquals(5, StackInfo.getAmount(r.getResult()));
        assertEquals(1, StackInfo.getAmount(r.getResult(new ItemStack(Items.stick, 7))));
    }
}

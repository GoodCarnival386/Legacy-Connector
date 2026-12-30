package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.recipe.TemplateRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a handler lists among its ingredients right of the result: a second input or a by-product, as its own lookups say. */
class NeiResultSideTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        NeiRecipeIdsTest.bootstrap();
        // the game makes this entry when the fluids are registered
        var modern = org.kylebeep.legacyconnector.v1_7_10.bridge.FluidBridge.class.getDeclaredField("MODERN");
        modern.setAccessible(true);
        @SuppressWarnings("unchecked") var table = (java.util.Map<String, Object>) modern.get(null);
        table.put("water", net.minecraft.world.level.material.Fluids.WATER);
    }

    @Test
    void aSecondInputRightOfTheResultStaysAnInput() {
        var recipe = NeiBridge.recipes(new BetweenInputs()).get(0);
        assertEquals(List.of(10, 110), recipe.inputs().stream().map(NeiBridge.Slot::x).toList());
        assertEquals(List.of(60), recipe.outputs().stream().map(NeiBridge.Slot::x).toList());
    }

    @Test
    void aByProductRightOfTheResultIsAnOutput() {
        var recipe = NeiBridge.recipes(new ByProduct()).get(0);
        assertEquals(List.of(10), recipe.inputs().stream().map(NeiBridge.Slot::x).toList());
        assertEquals(List.of(60, 110), recipe.outputs().stream().map(NeiBridge.Slot::x).toList());
    }

    /** The coal stands for water, as NEI's fluid display items do. */
    private static final legacyconnector.v1_7_10.codechicken.nei.api.IStackStringifyHandler COAL_IS_WATER = new legacyconnector.v1_7_10.codechicken.nei.api.IStackStringifyHandler() {
        @Override public boolean isFluidDisplayItem(ItemStack stack) { return stack.getItem() == Items.coal; }
        @Override public legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack getFluid(ItemStack stack) {
            return stack.getItem() != Items.coal ? null : new legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidStack(legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidRegistry.WATER, 500);
        }
    };

    /** Of their own classes: a handler's answers are kept by its class. */
    public static class FluidInput extends BetweenInputs {}

    public static class FluidByProduct extends ByProduct {}

    /** The coal is one of the page's other stacks. */
    public static class OtherFluid extends BetweenInputs {
        @Override public List<PositionedStack> getIngredientStacks(int recipe) { return List.of(super.getIngredientStacks(recipe).get(0)); }
        @Override public List<PositionedStack> getOtherStacks(int recipe) { return List.of(super.getIngredientStacks(recipe).get(1)); }
    }

    @Test
    void theHandlerIsAskedAboutAFluidToo() {
        var handlers = legacyconnector.v1_7_10.codechicken.nei.recipe.StackInfo.stackStringifyHandlers;
        handlers.add(COAL_IS_WATER);
        try {
            var used = NeiBridge.recipes(new FluidInput()).get(0);
            assertEquals(List.of(10, 110), used.inputs().stream().map(NeiBridge.Slot::x).toList());
            assertEquals(1, used.inputs().get(1).fluids().size());
            assertEquals(List.of(60), used.outputs().stream().map(NeiBridge.Slot::x).toList());
            var made = NeiBridge.recipes(new FluidByProduct()).get(0);
            assertEquals(List.of(60, 110), made.outputs().stream().map(NeiBridge.Slot::x).toList());
            var other = NeiBridge.recipes(new OtherFluid()).get(0);
            assertEquals(List.of(10, 110), other.inputs().stream().map(NeiBridge.Slot::x).toList());
            assertEquals(List.of(), other.others());
        } finally {
            handlers.remove(COAL_IS_WATER);
        }
    }

    @Test
    void anIngredientKeepsItsSizeAndChance() {
        var stack = new PositionedStack(new ItemStack(Items.stick), 3, 4, false);
        stack.width = 18;
        stack.setChance(2500);
        assertEquals(2500, legacyconnector.v1_7_10.codechicken.nei.recipe.Recipe.RecipeIngredient.of(stack).getChance());
    }

    /** Stick and coal make a diamond; the handler answers "uses" of both. */
    public static class BetweenInputs extends TemplateRecipeHandler {
        @Override public String getRecipeName() { return "Example"; }
        @Override public String getGuiTexture() { return null; }
        @Override public String getOverlayIdentifier() { return "side"; }
        @Override public void loadCraftingRecipes(String id, Object... results) { if ("side".equals(id)) add(); else super.loadCraftingRecipes(id, results); }
        @Override public void loadCraftingRecipes(ItemStack result) { if (made(result.getItem())) add(); }
        @Override public void loadUsageRecipes(ItemStack ingredient) { if (used(ingredient.getItem())) add(); }
        @Override public void loadTransferRects() { transferRects.add(new RecipeTransferRect(new java.awt.Rectangle(), "side")); }

        boolean made(Item item) { return item == Items.diamond; }
        boolean used(Item item) { return item == Items.stick || item == Items.coal; }

        private void add() {
            arecipes.add(new CachedRecipe() {
                @Override public List<PositionedStack> getIngredients() { return List.of(at(Items.stick, 10), at(Items.coal, 110)); }
                @Override public PositionedStack getResult() { return at(Items.diamond, 60); }
            });
        }

        private static PositionedStack at(Item item, int x) { return new PositionedStack(new ItemStack(item), x, 20, false); }
    }

    /** The same page, but the coal comes out of the machine. */
    public static class ByProduct extends BetweenInputs {
        @Override boolean made(Item item) { return item == Items.diamond || item == Items.coal; }
        @Override boolean used(Item item) { return item == Items.stick; }
    }
}

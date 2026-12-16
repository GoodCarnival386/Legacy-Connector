package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/**
 * A legacy recipe the layer had to build under a placeholder id (a codec decoding a class whose constructor wants an id) reports the id it was parsed
 * under once that is known, so a mod keying recipes by getId() (KubeJS) does not collapse thousands of them onto the placeholder.
 */
class RecipeIdPlaceholder1201Test {
    /** A 1.20.1 recipe class: it keeps the id its constructor got and answers it from its own getId(). */
    static final class LegacyRecipe implements Recipe<RecipeInput> {
        private final ResourceLocation id;

        LegacyRecipe(ResourceLocation id) {
            this.id = id;
        }

        public ResourceLocation getId() {
            return id;
        }

        @Override
        public boolean matches(RecipeInput input, Level level) {
            return false;
        }

        @Override
        public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return false;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return ItemStack.EMPTY;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return null;
        }

        @Override
        public RecipeType<?> getType() {
            return null;
        }
    }

    @Test
    void aRecipeBuiltUnderAPlaceholderReportsTheIdItWasParsedUnder() {
        assertTrue(RecipeCompat.isPlaceholder(Round16Compat.UNKNOWN_RECIPE_ID));
        assertTrue(RecipeCompat.isPlaceholder(RecipeCompat.UNKNOWN_ID));
        LegacyRecipe recipe = new LegacyRecipe(Round16Compat.UNKNOWN_RECIPE_ID);
        ResourceLocation real = ResourceLocation.fromNamespaceAndPath("legacytest", "machine/plate");
        RecipeCompat.rememberId(recipe, real);
        assertEquals(real, RecipeCompat.getId(recipe));
    }

    @Test
    void aRecipeWithItsOwnRealIdKeepsIt() {
        ResourceLocation own = ResourceLocation.fromNamespaceAndPath("legacytest", "own");
        LegacyRecipe recipe = new LegacyRecipe(own);
        RecipeCompat.rememberId(recipe, ResourceLocation.fromNamespaceAndPath("legacytest", "other"));
        assertEquals(own, RecipeCompat.getId(recipe));
    }

    @Test
    void withNothingBetterThePlaceholderIsStillTheAnswer() {
        LegacyRecipe recipe = new LegacyRecipe(Round16Compat.UNKNOWN_RECIPE_ID);
        assertEquals(Round16Compat.UNKNOWN_RECIPE_ID, RecipeCompat.getId(recipe));
    }
}

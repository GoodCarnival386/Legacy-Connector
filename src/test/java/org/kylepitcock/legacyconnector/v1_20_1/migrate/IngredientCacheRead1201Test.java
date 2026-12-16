package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.Test;

/**
 * A 1.20.1 Ingredient subclass that fills the itemStacks cache in its own getItems() (Draconic Evolution's IngredientStack): its read of the field,
 * translated to {@link ApiCompat#ingredientStacks}, must see the field and not call getItems() again (that recursed until the stack overflowed).
 */
class IngredientCacheRead1201Test {
    static final class LazyIngredient extends Ingredient {
        int computed;

        LazyIngredient() {
            super(java.util.stream.Stream.empty());
        }

        @Override
        public ItemStack[] getItems() {
            // translated 1.20.1 body: "if (this.itemStacks == null) this.itemStacks = compute(); return this.itemStacks;"
            if (ApiCompat.ingredientStacks(this) == null) {
                computed++;
                this.itemStacks = new ItemStack[0];
            }
            return ApiCompat.ingredientStacks(this);
        }
    }

    @Test
    void aSubclassReadingItsOwnCacheInGetItemsDoesNotRecurse() {
        LazyIngredient ingredient = new LazyIngredient();
        ItemStack[] first = ApiCompat.ingredientStacks(ingredient);
        ItemStack[] second = ingredient.getItems();
        assertSame(first, second, "the cache filled by the first call answers later ones");
        assertEquals(1, ingredient.computed);
    }
}

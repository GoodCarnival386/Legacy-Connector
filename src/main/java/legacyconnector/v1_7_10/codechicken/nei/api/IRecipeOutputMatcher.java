package legacyconnector.v1_7_10.codechicken.nei.api;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/**
 * How well a recipe's result fits the stack that was looked up (a tool of the same material before the others). NEI sorted the recipes by it; the recipe
 * viewer keeps its own order and never asks.
 */
@FunctionalInterface
public interface IRecipeOutputMatcher {
    /** For stacks whose recipes keep their order. */
    IRecipeOutputMatcher NONE = stack -> 0;

    /** The higher, the better the result fits. */
    int score(ItemStack result);

    default boolean isFavoriteMismatch(ItemStack result) {
        return false;
    }

    /** Makes the matcher for a stack that is looked up, null when it has nothing to say about it. */
    @FunctionalInterface
    interface Provider {
        IRecipeOutputMatcher create(ItemStack asked);
    }
}

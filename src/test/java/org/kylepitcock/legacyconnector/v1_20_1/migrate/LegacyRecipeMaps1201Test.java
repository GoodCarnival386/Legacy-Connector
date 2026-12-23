package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.junit.jupiter.api.Test;

/** A mod marks the managers it has seen with a type of its own that has no recipes. */
class LegacyRecipeMaps1201Test {
    @Test
    void aTypeWithoutRecipesStaysUntilTheRecipesAreReplaced() {
        RecipeType<?> mark = new RecipeType<>() {};
        RecipeManager manager = new RecipeManager(net.minecraft.core.HolderLookup.Provider.create(java.util.stream.Stream.empty()));
        assertFalse(LegacyRecipeMaps.recipes(manager).containsKey(mark));
        LegacyRecipeMaps.recipes(manager).put(mark, new HashMap<>());
        assertTrue(LegacyRecipeMaps.recipes(manager).containsKey(mark));
        assertTrue(LegacyRecipeMaps.recipes(manager).keySet().contains(mark));
        manager.replaceRecipes(List.of());
        assertFalse(LegacyRecipeMaps.recipes(manager).containsKey(mark));
    }
}
